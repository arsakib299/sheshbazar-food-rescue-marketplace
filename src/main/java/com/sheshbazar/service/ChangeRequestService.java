package com.sheshbazar.service;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.NotFoundException;
import com.sheshbazar.model.ChangeRequest;
import com.sheshbazar.model.FoodType;
import com.sheshbazar.model.Money;
import com.sheshbazar.model.Product;
import com.sheshbazar.model.ProductCategory;
import com.sheshbazar.model.SellerStatus;
import com.sheshbazar.model.Shop;
import com.sheshbazar.model.ShopCategory;
import com.sheshbazar.repository.AuditLogRepository;
import com.sheshbazar.repository.ChangeRequestRepository;
import com.sheshbazar.repository.ListingRepository;
import com.sheshbazar.repository.ProductRepository;
import com.sheshbazar.repository.ShopRepository;
import com.sheshbazar.repository.UserRepository;
import com.sheshbazar.service.notification.Notifier;
import com.sheshbazar.util.FormValidator;

import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Edits that wait for an admin. Once a shop is verified, a new shop name or category and new product details
 * (name, description, category, food type, unit, prices) are only shown to customers after an admin approves
 * them. Before verification the seller's edits are saved straight away, because the admin reviews the whole
 * shop anyway. The seller may add a note for the admin; it is optional.
 */
public class ChangeRequestService {
    /** Product fields a seller can change, in display order. */
    public static final List<String> PRODUCT_FIELDS =
            List.of("name", "description", "category", "foodType", "unit", "originalPrice", "floorPrice");
    private static final int RECENT_DECIDED = 30;

    /** What happened to a seller's edit. */
    public enum Outcome { SAVED, SENT_FOR_APPROVAL }

    private final ChangeRequestRepository requests;
    private final ShopService shopService;
    private final ShopRepository shops;
    private final ProductRepository products;
    private final ListingRepository listings;
    private final UserRepository users;
    private final AuditLogRepository audit;
    private final Notifier notifier;
    private final TransactionManager tx;
    private final Clock clock;

    public ChangeRequestService(ChangeRequestRepository requests, ShopService shopService, ShopRepository shops,
                                ProductRepository products, ListingRepository listings, UserRepository users,
                                AuditLogRepository audit, Notifier notifier, TransactionManager tx, Clock clock) {
        this.requests = requests;
        this.shopService = shopService;
        this.shops = shops;
        this.products = products;
        this.listings = listings;
        this.users = users;
        this.audit = audit;
        this.notifier = notifier;
        this.tx = tx;
        this.clock = clock;
    }

    /** Edits of a verified (or suspended) shop are public-facing, so they wait for an admin. */
    public boolean needsApproval(long sellerId) {
        SellerStatus status = shopService.seller(sellerId).getStatus();
        return status == SellerStatus.VERIFIED || status == SellerStatus.SUSPENDED;
    }

    // ---- seller side -------------------------------------------------------------------------------------------

    /** Saves the shop form; a changed name or category of a verified shop is sent to the admin instead. */
    public Outcome saveShop(long sellerId, Map<String, String> form) {
        String note = validNote(form);
        return tx.inTransaction(() -> {
            Optional<ShopService.IdentityChange> held = shopService.updateShop(sellerId, form, needsApproval(sellerId));
            if (held.isEmpty()) {
                return Outcome.SAVED;
            }
            Shop shop = shopService.shopOf(sellerId);
            submit(ChangeRequest.Kind.SHOP, shop, null, sellerId, held.get().oldValues(), held.get().newValues(), note);
            return Outcome.SENT_FOR_APPROVAL;
        });
    }

    /** Validates new product details; saves them right away before verification, otherwise asks the admin. */
    public Outcome editProduct(long sellerId, long productId, Map<String, String> form) {
        Shop shop = shopService.shopOf(sellerId);
        Product product = products.findById(productId).filter(p -> p.getShopId() == shop.getId())
                .orElseThrow(NotFoundException::new);
        FormValidator v = new FormValidator();
        Map<String, String> proposed = new LinkedHashMap<>();
        proposed.put("name", v.required("name", form.get("name"), 120));
        proposed.put("description", v.optional("description", form.get("description"), 500));
        ProductCategory category = v.enumValue("category", ProductCategory.class, form.get("category"));
        FoodType foodType = v.enumValue("foodType", FoodType.class, form.get("foodType"));
        proposed.put("unit", v.required("unit", form.get("unit"), 40));
        Money original = v.money("originalPrice", form.get("originalPrice"), false);
        Money floor = v.money("floorPrice", form.get("floorPrice"), true);
        if (original != null && floor != null && original.isLessThan(floor)) {
            v.reject("floorPrice", "validation.floorAbovePrice");
        }
        String note = v.optional("changeNote", form.get("changeNote"), 500);
        v.throwIfInvalid();
        proposed.put("category", category.name());
        proposed.put("foodType", foodType.name());
        proposed.put("originalPrice", plain(original));
        proposed.put("floorPrice", plain(floor));

        Map<String, String> current = productValues(product);
        Map<String, String> oldValues = new LinkedHashMap<>();
        Map<String, String> newValues = new LinkedHashMap<>();
        for (String key : PRODUCT_FIELDS) {
            String now = current.get(key);
            String next = proposed.get(key) == null ? "" : proposed.get(key);
            if (!now.equals(next)) {
                oldValues.put(key, now);
                newValues.put(key, next);
            }
        }
        if (newValues.isEmpty()) {
            throw new BusinessException("change.nothing");
        }
        return tx.inTransaction(() -> {
            if (!needsApproval(sellerId)) {
                applyProduct(product, newValues);
                return Outcome.SAVED;
            }
            submit(ChangeRequest.Kind.PRODUCT, shop, product, sellerId, oldValues, newValues, note);
            return Outcome.SENT_FOR_APPROVAL;
        });
    }

    public Optional<ChangeRequest> pendingForShop(long sellerId) {
        return requests.findPending(ChangeRequest.Kind.SHOP, shopService.shopOf(sellerId).getId(), null);
    }

    public Optional<ChangeRequest> pendingForProduct(long sellerId, long productId) {
        return requests.findPending(ChangeRequest.Kind.PRODUCT, shopService.shopOf(sellerId).getId(), productId);
    }

    /** The seller withdraws their own open request; nothing changes in the shop. */
    public void cancel(long sellerId, long requestId) {
        ChangeRequest r = requests.findById(requestId).filter(x -> x.getSellerId() == sellerId)
                .orElseThrow(NotFoundException::new);
        if (!requests.decide(r.getId(), ChangeRequest.Status.CANCELLED, null, null, clock.instant())) {
            throw new BusinessException("change.alreadyDecided");
        }
    }

    private void submit(ChangeRequest.Kind kind, Shop shop, Product product, long sellerId,
                        Map<String, String> oldValues, Map<String, String> newValues, String note) {
        Long productId = product == null ? null : product.getId();
        Optional<ChangeRequest> open = requests.findPending(kind, shop.getId(), productId);
        if (open.isPresent()) {
            // Edited again before the admin decided: the request now shows the latest values.
            requests.replacePending(open.get().getId(), ChangeRequest.encode(oldValues), ChangeRequest.encode(newValues),
                    note, clock.instant());
            return;
        }
        ChangeRequest r = new ChangeRequest();
        r.setKind(kind);
        r.setShopId(shop.getId());
        r.setProductId(productId);
        r.setSellerId(sellerId);
        r.setOldValues(oldValues);
        r.setNewValues(newValues);
        r.setNote(note);
        r.setCreatedAt(clock.instant());
        requests.insert(r);
        for (Long adminId : users.findAdminIds()) {
            if (product == null) {
                notifier.send(adminId, "notify.changeRequestedShop", "/admin/changes", shop.getName());
            } else {
                notifier.send(adminId, "notify.changeRequestedProduct", "/admin/changes", shop.getName(), product.getName());
            }
        }
    }

    // ---- admin side --------------------------------------------------------------------------------------------

    public List<ChangeRequest> pending() {
        return requests.findPendingAll();
    }

    public List<ChangeRequest> recentDecided() {
        return requests.findDecided(RECENT_DECIDED);
    }

    public long pendingCount() {
        return requests.countPending();
    }

    /** Applies the change so every customer sees it, records the decision and tells the seller. */
    public void approve(long adminId, long requestId) {
        tx.run(() -> {
            ChangeRequest r = requests.findById(requestId).orElseThrow(NotFoundException::new);
            if (!r.isPending()) {
                throw new BusinessException("change.alreadyDecided");
            }
            String label;
            String link;
            if (r.isProduct()) {
                Product p = products.findById(r.getProductId()).orElseThrow(NotFoundException::new);
                applyProduct(p, r.getNewValues());
                label = p.getName();
                link = "/seller/product?id=" + p.getId();
            } else {
                Shop shop = shops.findById(r.getShopId()).orElseThrow(NotFoundException::new);
                applyShop(shop, r.getNewValues());
                label = shop.getName();
                link = "/seller/shop";
            }
            if (!requests.decide(r.getId(), ChangeRequest.Status.APPROVED, adminId, null, clock.instant())) {
                throw new BusinessException("change.alreadyDecided");
            }
            audit.insert(adminId, "CHANGE_APPROVE", r.getKind().name(), targetId(r), null, clock.instant());
            notifier.send(r.getSellerId(), "notify.changeApproved", link, label);
        });
    }

    /** Keeps everything as it was; the reason is optional and shown to the seller. */
    public void reject(long adminId, long requestId, String reason) {
        FormValidator v = new FormValidator();
        String note = v.optional("reason", reason, 300);
        v.throwIfInvalid();
        tx.run(() -> {
            ChangeRequest r = requests.findById(requestId).orElseThrow(NotFoundException::new);
            String adminNote = note == null || note.isBlank() ? null : note;
            if (!requests.decide(r.getId(), ChangeRequest.Status.REJECTED, adminId, adminNote, clock.instant())) {
                throw new BusinessException("change.alreadyDecided");
            }
            audit.insert(adminId, "CHANGE_REJECT", r.getKind().name(), targetId(r), adminNote, clock.instant());
            String label = r.isProduct() ? r.getProductName() : r.getShopName();
            String link = r.isProduct() ? "/seller/product?id=" + r.getProductId() : "/seller/shop";
            if (adminNote == null) {
                notifier.send(r.getSellerId(), "notify.changeRejected", link, label);
            } else {
                notifier.send(r.getSellerId(), "notify.changeRejectedReason", link, label, adminNote);
            }
        });
    }

    // ---- applying ----------------------------------------------------------------------------------------------

    private void applyProduct(Product p, Map<String, String> values) {
        if (values.containsKey("name")) {
            p.setName(values.get("name"));
        }
        if (values.containsKey("description")) {
            String d = values.get("description");
            p.setDescription(d == null || d.isBlank() ? null : d);
        }
        if (values.containsKey("category")) {
            p.setCategory(ProductCategory.valueOf(values.get("category")));
        }
        if (values.containsKey("foodType")) {
            p.setFoodType(FoodType.valueOf(values.get("foodType")));
        }
        if (values.containsKey("unit")) {
            p.setUnit(values.get("unit"));
        }
        Money original = values.containsKey("originalPrice") ? Money.of(values.get("originalPrice")) : p.getOriginalPrice();
        Money floor = values.containsKey("floorPrice") ? Money.of(values.get("floorPrice")) : p.getFloorPrice();
        try {
            p.setPricing(original, floor);
        } catch (IllegalArgumentException e) {
            throw new BusinessException("change.priceConflict");
        }
        products.updateDetails(p);
        // Open deals show the new name, description and category now; new prices apply to the next deals.
        listings.updateDetailsForProduct(p.getId(), p.getName(), p.getDescription(), p.getCategory());
    }

    private void applyShop(Shop shop, Map<String, String> values) {
        if (values.containsKey("shopName")) {
            shop.setName(values.get("shopName"));
        }
        if (values.containsKey("shopCategory")) {
            shop.setCategory(ShopCategory.valueOf(values.get("shopCategory")));
        }
        shops.update(shop);
    }

    private static long targetId(ChangeRequest r) {
        return r.isProduct() ? r.getProductId() : r.getShopId();
    }

    private static String validNote(Map<String, String> form) {
        FormValidator v = new FormValidator();
        String note = v.optional("changeNote", form.get("changeNote"), 500);
        v.throwIfInvalid();
        return note == null || note.isBlank() ? null : note;
    }

    /** The product's current values in the same text form as a request. */
    public static Map<String, String> productValues(Product p) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("name", p.getName());
        m.put("description", p.getDescription() == null ? "" : p.getDescription());
        m.put("category", p.getCategory().name());
        m.put("foodType", p.getFoodType().name());
        m.put("unit", p.getUnit());
        m.put("originalPrice", plain(p.getOriginalPrice()));
        m.put("floorPrice", plain(p.getFloorPrice()));
        return m;
    }

    private static String plain(Money m) {
        return m.getAmount().stripTrailingZeros().toPlainString();
    }
}
