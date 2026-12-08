package com.sheshbazar.service;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.NotFoundException;
import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.ChangeRequest;
import com.sheshbazar.model.FoodType;
import com.sheshbazar.model.GeoPoint;
import com.sheshbazar.model.Money;
import com.sheshbazar.model.Product;
import com.sheshbazar.model.ProductCategory;
import com.sheshbazar.model.Seller;
import com.sheshbazar.model.SellerStatus;
import com.sheshbazar.model.Shop;
import com.sheshbazar.model.ShopCategory;
import com.sheshbazar.model.Zone;
import com.sheshbazar.model.ZoneType;
import com.sheshbazar.repository.AuditLogRepository;
import com.sheshbazar.repository.ChangeRequestRepository;
import com.sheshbazar.repository.ListingRepository;
import com.sheshbazar.repository.ProductRepository;
import com.sheshbazar.repository.ShopRepository;
import com.sheshbazar.repository.UserRepository;
import com.sheshbazar.repository.ZoneRepository;
import com.sheshbazar.service.notification.Notifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Verification details of a verified shop wait for an admin; product details and everyday edits save right away. */
class ChangeRequestServiceTest {
    private static final long SELLER = 2;
    private static final long ADMIN = 1;
    private static final long SHOP = 10;

    private final Seller seller = new Seller();
    private final Shop shop = new Shop();
    private final Product product = new Product();
    private final Map<Long, ChangeRequest> requests = new HashMap<>();
    private final List<String> sent = new ArrayList<>();
    private final List<String> audits = new ArrayList<>();
    private final List<String> listingUpdates = new ArrayList<>();
    private ChangeRequestService service;

    @SuppressWarnings("unchecked")
    private static <T> T fake(Class<T> type, InvocationHandler h) {
        return (T) Proxy.newProxyInstance(ChangeRequestServiceTest.class.getClassLoader(), new Class<?>[]{type}, h);
    }

    @BeforeEach
    void setUp() {
        seller.setId(SELLER);
        seller.setStatus(SellerStatus.VERIFIED);
        seller.setFullName("Rafiq Ahmed");
        seller.setMobile("01711000000");
        shop.setId(SHOP);
        shop.setSellerId(SELLER);
        shop.setName("Old Bakery");
        shop.setCategory(ShopCategory.BAKERY);
        shop.setAddress("Road 1");
        shop.setDivision("Dhaka");
        shop.setDistrict("Dhaka");
        shop.setArea("Ashulia");
        shop.setZoneId(5);
        shop.setLocation(new GeoPoint(23.88, 90.32));

        product.setId(7);
        product.setShopId(SHOP);
        product.setName("Bun");
        product.setCategory(ProductCategory.BAKERY);
        product.setFoodType(FoodType.BAKERY);
        product.setUnit("1 piece");
        product.setPricing(Money.of(20), Money.of(10));

        UserRepository users = fake(UserRepository.class, (p, m, a) -> switch (m.getName()) {
            case "findById" -> (Long) a[0] == SELLER ? Optional.of(seller) : Optional.empty();
            case "findAdminIds" -> List.of(ADMIN);
            case "existsByMobile" -> false;
            case "updateProfile" -> {
                seller.setFullName((String) a[1]);
                seller.setMobile((String) a[2]);
                yield null;
            }
            default -> throw new UnsupportedOperationException(m.getName());
        });
        ShopRepository shops = fake(ShopRepository.class, (p, m, a) -> switch (m.getName()) {
            case "findBySellerId" -> (Long) a[0] == SELLER ? Optional.of(copy(shop)) : Optional.empty();
            case "findById" -> (Long) a[0] == SHOP ? Optional.of(copy(shop)) : Optional.empty();
            case "update" -> {
                Shop s = (Shop) a[0];
                shop.setName(s.getName());
                shop.setCategory(s.getCategory());
                shop.setAddress(s.getAddress());
                shop.setArea(s.getArea());
                shop.setZoneId(s.getZoneId());
                shop.setOpensAt(s.getOpensAt());
                shop.setClosesAt(s.getClosesAt());
                yield null;
            }
            default -> throw new UnsupportedOperationException(m.getName());
        });
        ZoneRepository zones = fake(ZoneRepository.class, (p, m, a) -> switch (m.getName()) {
            case "findById" -> Optional.of(new Zone((Long) a[0], "Ashulia", "আশুলিয়া", ZoneType.NEIGHBOURHOOD, "Dhaka", "Ashulia",
                    new GeoPoint(23.88, 90.32), false));
            default -> throw new UnsupportedOperationException(m.getName());
        });
        ProductRepository products = fake(ProductRepository.class, (p, m, a) -> switch (m.getName()) {
            case "findById" -> (Long) a[0] == product.getId() ? Optional.of(new Product(product) {{
                setId(product.getId());
            }}) : Optional.empty();
            case "updateDetails" -> {
                Product x = (Product) a[0];
                product.setName(x.getName());
                product.setDescription(x.getDescription());
                product.setCategory(x.getCategory());
                product.setFoodType(x.getFoodType());
                product.setUnit(x.getUnit());
                product.setPricing(x.getOriginalPrice(), x.getFloorPrice());
                yield null;
            }
            default -> throw new UnsupportedOperationException(m.getName());
        });
        ListingRepository listings = fake(ListingRepository.class, (p, m, a) -> switch (m.getName()) {
            case "updateDetailsForProduct" -> {
                listingUpdates.add(a[1] + "/" + a[3]);
                yield 1;
            }
            default -> throw new UnsupportedOperationException(m.getName());
        });
        ChangeRequestRepository repo = fake(ChangeRequestRepository.class, (p, m, a) -> switch (m.getName()) {
            case "insert" -> {
                ChangeRequest r = (ChangeRequest) a[0];
                r.setId(100 + requests.size());
                r.setShopName(shop.getName());
                r.setProductName(r.getProductId() == null ? null : product.getName());
                requests.put(r.getId(), r);
                yield r.getId();
            }
            case "findById" -> Optional.ofNullable(requests.get((Long) a[0]));
            case "findPending" -> requests.values().stream()
                    .filter(r -> r.isPending() && r.getKind() == a[0] && r.getShopId() == (Long) a[1]
                            && java.util.Objects.equals(r.getProductId(), a[2])).findFirst();
            case "replacePending" -> {
                ChangeRequest r = requests.get((Long) a[0]);
                r.setOldValues(ChangeRequest.decode((String) a[1]));
                r.setNewValues(ChangeRequest.decode((String) a[2]));
                r.setNote((String) a[3]);
                yield null;
            }
            case "decide" -> {
                ChangeRequest r = requests.get((Long) a[0]);
                if (r == null || !r.isPending()) {
                    yield false;
                }
                r.setStatus((ChangeRequest.Status) a[1]);
                r.setAdminNote((String) a[3]);
                yield true;
            }
            default -> throw new UnsupportedOperationException(m.getName());
        });
        AuditLogRepository audit = fake(AuditLogRepository.class, (p, m, a) -> {
            audits.add(a[1] + " " + a[2] + "#" + a[3]);
            return null;
        });
        Notifier notifier = fake(Notifier.class, (p, m, a) -> {
            if (m.getName().equals("send")) {
                sent.add(a[0] + ":" + a[1]);
            }
            return null;
        });
        TransactionManager tx = new TransactionManager(null) {
            @Override
            public <T> T inTransaction(Supplier<T> work) {
                return work.get();
            }
        };
        Clock clock = Clock.fixed(Instant.parse("2026-12-08T06:00:00Z"), ZoneOffset.UTC);
        ShopService shopService = new ShopService(users, shops, zones, null, notifier, tx, clock);
        AccountService accounts = new AccountService(users, notifier, tx, clock);
        service = new ChangeRequestService(repo, shopService, accounts, shops, products, listings, users, audit, notifier, tx, clock);
    }

    private static Shop copy(Shop s) {
        Shop c = new Shop();
        c.setId(s.getId());
        c.setSellerId(s.getSellerId());
        c.setName(s.getName());
        c.setCategory(s.getCategory());
        c.setAddress(s.getAddress());
        c.setDivision(s.getDivision());
        c.setDistrict(s.getDistrict());
        c.setArea(s.getArea());
        c.setZoneId(s.getZoneId());
        c.setLocation(s.getLocation());
        return c;
    }

    private Map<String, String> shopForm(String name, String category, String address) {
        Map<String, String> f = new HashMap<>();
        f.put("shopName", name);
        f.put("shopCategory", category);
        f.put("shopAddress", address);
        f.put("division", "Dhaka");
        f.put("district", "Dhaka");
        f.put("area", "Ashulia");
        f.put("zoneId", "5");
        return f;
    }

    private Map<String, String> productForm(String name, String category, String price) {
        Map<String, String> f = new HashMap<>(ChangeRequestService.productValues(product));
        f.put("name", name);
        f.put("category", category);
        f.put("originalPrice", price);
        return f;
    }

    @Test
    void verificationDetailsWaitForTheAdminButHoursSaveNow() {
        Map<String, String> form = shopForm("New Bakery", "SWEET_SHOP", "Road 2");
        form.put("opensAt", "08:00");
        form.put("closesAt", "22:00");
        ChangeRequestService.Outcome outcome = service.saveShop(SELLER, form);

        assertEquals(ChangeRequestService.Outcome.SENT_FOR_APPROVAL, outcome);
        assertEquals("Old Bakery", shop.getName(), "customers still see the old name");
        assertEquals(ShopCategory.BAKERY, shop.getCategory());
        assertEquals("Road 1", shop.getAddress(), "the verified address waits too");
        assertEquals(java.time.LocalTime.of(8, 0), shop.getOpensAt(), "opening hours are saved right away");
        ChangeRequest r = service.pendingForShop(SELLER).orElseThrow();
        assertEquals(Map.of("shopName", "New Bakery", "shopCategory", "SWEET_SHOP", "shopAddress", "Road 2"), r.getNewValues());
        assertEquals("Old Bakery", r.getOldValues().get("shopName"));
        assertNull(r.getNote(), "the note is optional");
        assertTrue(sent.contains(ADMIN + ":notify.changeRequestedShop"));

        service.approve(ADMIN, r.getId());
        assertEquals("New Bakery", shop.getName());
        assertEquals(ShopCategory.SWEET_SHOP, shop.getCategory());
        assertEquals("Road 2", shop.getAddress());
        assertTrue(audits.contains("CHANGE_APPROVE SHOP#" + SHOP));
        assertTrue(sent.contains(SELLER + ":notify.changeApproved"));
        assertThrows(BusinessException.class, () -> service.approve(ADMIN, r.getId()), "decided only once");
    }

    @Test
    void unverifiedShopSavesEverythingRightAway() {
        seller.setStatus(SellerStatus.PENDING);
        assertEquals(ChangeRequestService.Outcome.SAVED, service.saveShop(SELLER, shopForm("New Bakery", "BAKERY", "Road 9")));
        assertEquals("New Bakery", shop.getName());
        assertEquals("Road 9", shop.getAddress());
        assertTrue(requests.isEmpty());
    }

    @Test
    void ownerNameWaitsAndJoinsTheShopRequest() {
        service.saveShop(SELLER, shopForm("New Bakery", "BAKERY", "Road 1"));
        Map<String, String> profile = new HashMap<>(Map.of("fullName", "Rafiq Hasan", "mobile", "01711000000",
                "changeNote", "Name on my NID"));
        ChangeRequestService.ProfileResult result = service.saveProfile(SELLER, profile);

        assertEquals(ChangeRequestService.Outcome.SENT_FOR_APPROVAL, result.outcome());
        assertEquals("Rafiq Ahmed", seller.getFullName());
        assertEquals(1, requests.size(), "one open request per shop");
        ChangeRequest r = service.pendingForShop(SELLER).orElseThrow();
        assertEquals(Map.of("shopName", "New Bakery", "fullName", "Rafiq Hasan"), r.getNewValues());
        assertEquals("Name on my NID", r.getNote());

        // Changing the shop name back keeps only the owner name in the request.
        service.saveShop(SELLER, shopForm("Old Bakery", "BAKERY", "Road 1"));
        assertEquals(Map.of("fullName", "Rafiq Hasan"), service.pendingForShop(SELLER).orElseThrow().getNewValues());

        service.approve(ADMIN, r.getId());
        assertEquals("Rafiq Hasan", seller.getFullName());
        assertEquals("Old Bakery", shop.getName());
    }

    @Test
    void changingEverythingBackWithdrawsTheRequest() {
        service.saveShop(SELLER, shopForm("New Bakery", "BAKERY", "Road 1"));
        assertEquals(ChangeRequestService.Outcome.SAVED, service.saveShop(SELLER, shopForm("Old Bakery", "BAKERY", "Road 1")));
        assertTrue(service.pendingForShop(SELLER).isEmpty());
    }

    @Test
    void productDetailsAreTheSellersOwnAndSaveRightAway() {
        service.editProduct(SELLER, 7, productForm("Butter Bun", "SNACKS", "25"));
        assertEquals("Butter Bun", product.getName());
        assertEquals(ProductCategory.SNACKS, product.getCategory());
        assertEquals(Money.of(25), product.getOriginalPrice());
        assertEquals(List.of("Butter Bun/SNACKS"), listingUpdates, "open deals show the new name");
        assertTrue(requests.isEmpty(), "no admin approval");
    }

    @Test
    void rejectKeepsEverythingAndTellsTheSellerWhy() {
        service.saveShop(SELLER, shopForm("New Bakery", "BAKERY", "Road 1"));
        ChangeRequest r = service.pendingForShop(SELLER).orElseThrow();
        service.reject(ADMIN, r.getId(), "Show the trade licence first");
        assertEquals("Old Bakery", shop.getName());
        assertEquals(ChangeRequest.Status.REJECTED, r.getStatus());
        assertTrue(sent.contains(SELLER + ":notify.changeRejectedReason"));
        assertTrue(audits.contains("CHANGE_REJECT SHOP#" + SHOP));
    }

    @Test
    void sellerCanWithdrawOnlyTheirOwnOpenRequest() {
        service.saveShop(SELLER, shopForm("New Bakery", "BAKERY", "Road 1"));
        ChangeRequest r = service.pendingForShop(SELLER).orElseThrow();
        assertThrows(NotFoundException.class, () -> service.cancel(99, r.getId()));
        service.cancel(SELLER, r.getId());
        assertEquals(ChangeRequest.Status.CANCELLED, r.getStatus());
        assertEquals("Old Bakery", shop.getName());
    }

    @Test
    void unchangedOrInvalidProductEditsAreRefused() {
        assertThrows(BusinessException.class, () -> service.editProduct(SELLER, 7, productForm("Bun", "BAKERY", "20")));
        Map<String, String> bad = productForm("Bun", "BAKERY", "5");
        assertThrows(ValidationException.class, () -> service.editProduct(SELLER, 7, bad), "floor above price");
        assertThrows(NotFoundException.class, () -> service.editProduct(SELLER, 8, productForm("X", "BAKERY", "20")));
        assertEquals("Bun", product.getName());
    }

    @Test
    void valuesSurviveTheStoredForm() {
        Map<String, String> values = new java.util.LinkedHashMap<>();
        values.put("name", "চিকেন রোল = 2 pcs\nnew");
        values.put("description", "");
        assertEquals(values, ChangeRequest.decode(ChangeRequest.encode(values)));
    }
}
