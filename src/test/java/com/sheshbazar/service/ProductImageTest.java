package com.sheshbazar.service;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.NotFoundException;
import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.Money;
import com.sheshbazar.model.Product;
import com.sheshbazar.model.ProductCategory;
import com.sheshbazar.model.ProductImage;
import com.sheshbazar.model.Shop;
import com.sheshbazar.repository.BatchRepository;
import com.sheshbazar.repository.ProductImageRepository;
import com.sheshbazar.repository.ProductRepository;
import com.sheshbazar.repository.ShopRepository;
import com.sheshbazar.service.CatalogService.ImportResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Product photos: optional on create, owner-only upload/remove, and the safe import of demo photos. */
class ProductImageTest {
    private static final long SELLER = 2;
    private static final long SHOP = 1;
    private static final long OTHER_SHOP = 9;

    private final Map<Long, Product> products = new HashMap<>();
    private final Map<Long, ProductImage> images = new HashMap<>();
    private final List<com.sheshbazar.model.Batch> stock = new ArrayList<>();
    private CatalogService service;

    @SuppressWarnings("unchecked")
    private static <T> T fake(Class<T> type, java.lang.reflect.InvocationHandler h) {
        return (T) Proxy.newProxyInstance(ProductImageTest.class.getClassLoader(), new Class<?>[]{type}, h);
    }

    @BeforeEach
    void setUp() {
        product(1, SHOP, "Chicken Patty");
        product(2, OTHER_SHOP, "Beef Tehari");
        ProductRepository productRepo = fake(ProductRepository.class, (p, m, a) -> switch (m.getName()) {
            case "findById" -> Optional.ofNullable(withVersion(products.get((Long) a[0])));
            case "findByShop" -> {
                List<Product> list = new ArrayList<>();
                products.values().stream().filter(x -> x.getShopId() == (Long) a[0]).forEach(x -> list.add(withVersion(x)));
                yield list;
            }
            case "insert" -> {
                Product x = (Product) a[0];
                x.setId(100 + products.size());
                products.put(x.getId(), x);
                yield x.getId();
            }
            default -> throw new UnsupportedOperationException(m.getName());
        });
        ProductImageRepository imageRepo = fake(ProductImageRepository.class, (p, m, a) -> switch (m.getName()) {
            case "find" -> Optional.ofNullable(images.get((Long) a[0]));
            case "save" -> {
                ProductImage i = (ProductImage) a[0];
                images.put(i.productId(), i);
                yield null;
            }
            case "saveIfAbsent" -> {
                ProductImage i = (ProductImage) a[0];
                yield images.putIfAbsent(i.productId(), i) == null;
            }
            case "delete" -> {
                images.remove((Long) a[0]);
                yield null;
            }
            default -> throw new UnsupportedOperationException(m.getName());
        });
        BatchRepository batches = fake(BatchRepository.class, (p, m, a) -> switch (m.getName()) {
            case "findByShop" -> List.of();
            case "insert" -> {
                stock.add((com.sheshbazar.model.Batch) a[0]);
                yield m.getReturnType() == long.class ? (Object) 1L : null;
            }
            default -> throw new UnsupportedOperationException(m.getName());
        });
        Shop shop = new Shop();
        shop.setId(SHOP);
        shop.setSellerId(SELLER);
        ShopRepository shops = fake(ShopRepository.class, (p, m, a) -> switch (m.getName()) {
            case "findBySellerId" -> (Long) a[0] == SELLER ? Optional.of(shop) : Optional.empty();
            default -> throw new UnsupportedOperationException(m.getName());
        });
        TransactionManager tx = new TransactionManager(null) {
            @Override
            public <T> T inTransaction(Supplier<T> work) {
                return work.get();
            }
        };
        Clock clock = Clock.fixed(Instant.parse("2026-11-21T06:00:00Z"), ZoneOffset.UTC);
        ShopService shopService = new ShopService(null, shops, null, null, null, tx, clock);
        service = new CatalogService(productRepo, batches, null, imageRepo, shopService, tx, clock);
    }

    private void product(long id, long shopId, String name) {
        Product p = new Product();
        p.setId(id);
        p.setShopId(shopId);
        p.setName(name);
        p.setCategory(ProductCategory.BAKERY);
        p.setPricing(Money.of(new BigDecimal("50")), Money.of(new BigDecimal("20")));
        products.put(id, p);
    }

    /** Mirrors the repository: the photo's timestamp becomes the product's image version. */
    private Product withVersion(Product p) {
        if (p != null) {
            ProductImage i = images.get(p.getId());
            p.setImageVersion(i == null ? 0 : i.updatedAt().toEpochMilli());
        }
        return p;
    }

    private static byte[] jpeg(int w, int h) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB), "jpg", out);
        return out.toByteArray();
    }

    private static Map<String, String> form() {
        Map<String, String> f = new HashMap<>();
        f.put("name", "Vegetable Puff");
        f.put("description", "");
        f.put("category", "BAKERY");
        f.put("foodType", "BAKERY");
        f.put("unit", "1 piece");
        f.put("originalPrice", "40");
        f.put("floorPrice", "15");
        f.put("quantity", "12");
        f.put("expiryAt", "2026-11-25T23:59");
        return f;
    }

    @Test
    void productWithoutPhotoIsSavedWithoutImage() {
        Product p = service.addProduct(SELLER, form(), null);
        assertFalse(p.isHasImage());
        assertTrue(images.isEmpty(), "no default or placeholder image is stored");
    }

    @Test
    void productWithPhotoIsSavedResized() throws IOException {
        Product p = service.addProduct(SELLER, form(), jpeg(3000, 2000));
        assertTrue(p.isHasImage());
        ProductImage stored = images.get(p.getId());
        BufferedImage img = ImageIO.read(new java.io.ByteArrayInputStream(stored.data()));
        assertEquals(1200, img.getWidth());
        assertEquals(800, img.getHeight());
        assertNull(stored.credit(), "a seller's own upload has no attribution");
    }

    @Test
    void stockGivenWithTheProductIsSavedAsItsFirstBatch() {
        Product p = service.addProduct(SELLER, form(), null);
        assertEquals(1, p.getBatches().size());
        assertEquals(p.getId(), stock.get(0).getProductId());
        assertEquals(Instant.parse("2026-11-25T17:59:00Z"), stock.get(0).getExpiryAt());
    }

    @Test
    void productWithoutQuantityOrValidExpiryIsRefused() {
        int before = products.size();
        Map<String, String> f = form();
        f.put("expiryAt", "");
        assertTrue(stockErrors(f).containsKey("expiryAt"));
        f.put("expiryAt", "2026-11-20T23:59");
        assertTrue(stockErrors(f).containsKey("expiryAt"));
        f.put("expiryAt", "2026-11-25T23:59");
        f.put("quantity", "");
        assertTrue(stockErrors(f).containsKey("quantity"));
        f.put("category", "MEALS");
        f.put("foodType", "COOKED");
        f.put("quantity", "5");
        f.put("cookedAt", "2026-11-21T11:00");
        assertTrue(stockErrors(f).containsKey("keptAs"));
        assertEquals(before, products.size());
        assertTrue(stock.isEmpty());
    }

    private Map<String, String> stockErrors(Map<String, String> f) {
        return assertThrows(ValidationException.class, () -> service.addProduct(SELLER, f, null)).getFieldErrors();
    }

    @Test
    void invalidPhotoSavesNothing() {
        int before = products.size();
        BusinessException e = assertThrows(BusinessException.class,
                () -> service.addProduct(SELLER, form(), "GIF89a not really".getBytes()));
        assertEquals("error.image.type", e.getMessageKey());
        assertEquals(before, products.size(), "the product is not created when its photo is rejected");
    }

    @Test
    void invalidFormIsReportedBeforeThePhoto() {
        Map<String, String> f = form();
        f.put("name", "");
        assertThrows(ValidationException.class, () -> service.addProduct(SELLER, f, "junk".getBytes()));
    }

    @Test
    void sellerCanReplaceAndRemoveOwnPhoto() throws IOException {
        service.saveImage(SELLER, 1, jpeg(800, 600));
        assertTrue(images.containsKey(1L));
        service.removeImage(SELLER, 1);
        assertFalse(images.containsKey(1L));
    }

    @Test
    void sellerCannotTouchAnotherShopsProduct() throws IOException {
        byte[] photo = jpeg(800, 600);
        assertThrows(NotFoundException.class, () -> service.saveImage(SELLER, 2, photo));
        images.put(2L, ProductImage.upload(2, "image/jpeg", photo, Instant.now()));
        assertThrows(NotFoundException.class, () -> service.removeImage(SELLER, 2));
        assertTrue(images.containsKey(2L));
    }

    @Test
    void importAssignsOnlyMatchingProductsWithoutPhoto() throws IOException {
        byte[] photo = jpeg(1600, 1200);
        assertEquals(ImportResult.NAME_MISMATCH, service.importImage(1, "Beef Tehari", photo, null, null, null, null));
        assertEquals(ImportResult.NO_SUCH_PRODUCT, service.importImage(77, "Chicken Patty", photo, null, null, null, null));
        assertEquals(ImportResult.SAVED, service.importImage(1, "Chicken Patty", photo,
                "https://commons.wikimedia.org/wiki/File:X.jpg", "A. Author", "CC BY-SA 4.0", "https://creativecommons.org/licenses/by-sa/4.0"));
        assertEquals("A. Author", images.get(1L).credit());
        assertEquals(ImportResult.ALREADY_HAS_IMAGE, service.importImage(1, "Chicken Patty", photo, null, null, null, null));
    }

    @Test
    void importNeverReplacesSellersOwnUpload() throws IOException {
        service.saveImage(SELLER, 1, jpeg(900, 700));
        ProductImage own = images.get(1L);
        assertEquals(ImportResult.ALREADY_HAS_IMAGE, service.importImage(1, "Chicken Patty", jpeg(1600, 1200),
                "src", "someone", "CC0", null));
        assertTrue(own == images.get(1L));
    }
}
