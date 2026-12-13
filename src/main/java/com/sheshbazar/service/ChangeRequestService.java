package com.sheshbazar.service;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.NotFoundException;
import com.sheshbazar.model.ChangeRequest;
import com.sheshbazar.model.FoodType;
import com.sheshbazar.model.Money;
import com.sheshbazar.model.Product;
import com.sheshbazar.model.ProductCategory;
import com.sheshbazar.model.Seller;
import com.sheshbazar.model.SellerStatus;
import com.sheshbazar.model.Shop;
import com.sheshbazar.model.User;
import com.sheshbazar.repository.AuditLogRepository;
import com.sheshbazar.repository.ChangeRequestRepository;
import com.sheshbazar.repository.ListingRepository;
import com.sheshbazar.repository.ProductRepository;
import com.sheshbazar.repository.ShopRepository;
import com.sheshbazar.repository.UserRepository;
import com.sheshbazar.service.notification.Notifier;
import com.sheshbazar.util.FormValidator;

import java.time.Clock;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Seller edits, and the ones that wait for an admin.
 * <p>
 * Everyday details are the seller's own and are saved right away: product name, description, category, food type,
 * unit and prices, opening hours, map pin, photos. Only the details the admin checked when verifying the shop wait
 * for approval once the shop is verified: shop name, shop type, address (division, district, area, zone) and the
 * owner's name. The seller may add a note for the admin; it is optional.
 */
public class ChangeRequestService {
    /** Product fields a seller can change, in display order. */
    public static final List<String> PRODUCT_FIELDS =
            List.of("name", "description", "category", "foodType", "unit", "originalPrice", "floorPrice");
    private static final List<String> OWNER_FIELDS = List.of("fullName");
    private static final int RECENT_DECIDED = 30;

    /** What happened to a seller's edit. */
    public enum Outcome { SAVED, SENT_FOR_APPROVAL }

    private final ChangeRequestRepository requests;
    private final ShopService shopService;
    private final AccountService accountService;
    private final ShopRepository shops;
    private final ProductRepository products;
    private final ListingRepository listings;
    private final UserRepository users;
    private final AuditLogRepository audit;
    private final Notifier notifier;
    private final TransactionManager tx;
    private final Clock clock;

    public ChangeRequestService(ChangeRequestRepository requests, ShopService shopService, AccountService accountService,
                                ShopRepository shops, ProductRepository products, ListingRepository listings,
                                UserRepository users, AuditLogRepository audit, Notifier notifier,
                                TransactionManager tx, Clock clock) {
        this.requests = requests;
        this.shopService = shopService;
        this.accountService = accountService;
        this.shops = shops;
        this.products = products;
        this.listings = listings;
        this.users = users;
        this.audit = audit;
        this.notifier = notifier;
        this.tx = tx;
        this.clock = clock;
    }

    /** Verification details of a verified (or suspended) shop change only with an admin's approval. */
    public boolean needsApproval(long sellerId) {
        SellerStatus status = shopService.seller(sellerId).getStatus();
        return status == SellerStatus.VERIFIED || status == SellerStatus.SUSPENDED;
    }

    // ---- seller side -------------------------------------------------------------------------------------------

    /** Saves the shop form; a changed name, type or address of a verified shop is sent to the admin instead. */
    public Outcome saveShop(long sellerId, Map<String, String> form) {
        String note = validNote(form);
        return tx.inTransaction(() -> {
            Optional<ShopService.IdentityChange> held = shopService.updateShop(sellerId, form, needsApproval(sellerId));
            Shop shop = shopService.shopOf(sellerId);
            Map<String, String> oldValues = held.map(ShopService.IdentityChange::oldValues).orElse(Map.of());
            Map<String, String> newValues = held.map(ShopService.IdentityChange::newValues).orElse(Map.of());
            return submit(shop, sellerId, ShopService.IDENTITY_FIELDS, oldValues, newValues, note);
        });
    }

    /**
     * Saves the owner's name and mobile. For a verified shop a new owner name waits for the admin; a new mobile
     * number is saved and verified by code as before.
     */
    public ProfileResult saveProfile(long sellerId, Map<String, String> form) {
        String note = validNote(form);
        return tx.inTransaction(() -> {
            Seller seller = shopService.seller(sellerId);
            Map<String, String> values = new HashMap<>(form);
            String wanted = form.get("fullName") == null ? "" : form.get("fullName").trim();
            boolean hold = needsApproval(sellerId) && !wanted.isEmpty() && !wanted.equals(seller.getFullName());
            if (hold) {
                // Check the new name like the profile form does, then save everything else with the current name.
                FormValidator v = new FormValidator();
                String name = v.required("fullName", wanted, 100);
                if (!name.isEmpty() && name.length() < 2) {
                    v.reject("fullName", "validation.nameShort");
                }
                v.throwIfInvalid();
                values.put("fullName", seller.getFullName());
            }
            AccountService.ProfileChange change = accountService.updateProfile(sellerId, values);
            Outcome outcome = submit(seller.getShop(), sellerId, OWNER_FIELDS,
                    hold ? Map.of("fullName", seller.getFullName()) : Map.of(),
                    hold ? Map.of("fullName", wanted) : Map.of(), note);
            return new ProfileResult(change, outcome);
        });
    }

    /** Result of saving the owner's details. */
    public record ProfileResult(AccountService.ProfileChange change, Outcome outcome) {
    }

    /** Product details are the seller's own: they are validated and saved right away. */
    public void editProduct(long sellerId, long productId, Map<String, String> form) {
        Shop shop = shopService.shopOf(sellerId);
        Product product = products.findById(productId).filter(p -> p.getShopId() == shop.getId())
                .orElseThrow(NotFoundException::new);
        FormValidator v = new FormValidator();
        Map<String, String> proposed = new LinkedHashMap<>();
        proposed.put("name", v.required("name", form.get("name"), 120));
        proposed.put("description", v.optional("description", form.get("description"), 500));
        ProductCategory category = v.enumValue("category", ProductCategory.class, form.get("category"));
        FoodType foodType = v.enumValue("foodType", FoodType.class, ProductCategory.itemType(category, form.get("foodType")));
        if (category != null && foodType != null && !category.fits(foodType)) {
            v.reject("foodType", "validation.choice");
        }
        proposed.put("unit", v.required("unit", form.get("unit"), 40));
        Money original = v.money("originalPrice", form.get("originalPrice"), false);
        Money floor = v.money("floorPrice", form.get("floorPrice"), true);
        if (original != null && floor != null && original.isLessThan(floor)) {
            v.reject("floorPrice", "validation.floorAbovePrice");
        }
        v.throwIfInvalid();
        proposed.put("category", category.name());
        proposed.put("foodType", foodType.name());
        proposed.put("originalPrice", plain(original));
        proposed.put("floorPrice", plain(floor));

        Map<String, String> current = productValues(product);
        Map<String, String> changed = new LinkedHashMap<>();
        for (String key : PRODUCT_FIELDS) {
            String next = proposed.get(key) == null ? "" : proposed.get(key);
            if (!current.get(key).equals(next)) {
                changed.put(key, next);
            }
        }
        if (changed.isEmpty()) {
            throw new BusinessException("change.nothing");
        }
        tx.run(() -> applyProduct(product, changed));
    }

    public Optional<ChangeRequest> pendingForShop(long sellerId) {
        return requests.findPending(ChangeRequest.Kind.SHOP, shopService.shopOf(sellerId).getId(), null);
    }

    /** The seller withdraws their own open request; nothing changes in the shop. */
    public void cancel(long sellerId, long requestId) {
        ChangeRequest r = requests.findById(requestId).filter(x -> x.getSellerId() == sellerId)
                .orElseThrow(NotFoundException::new);
        if (!requests.decide(r.getId(), ChangeRequest.Status.CANCELLED, null, null, clock.instant())) {
            throw new BusinessException("change.alreadyDecided");
        }
    }

    /**
     * Merges the fields one form held back into the shop's open request. {@code scope} are the fields that form
     * covers: those not changed any more are dropped from the request, the others keep the latest value.
     */
    private Outcome submit(Shop shop, long sellerId, List<String> scope, Map<String, String> oldValues,
                           Map<String, String> newValues, String note) {
        Optional<ChangeRequest> open = requests.findPending(ChangeRequest.Kind.SHOP, shop.getId(), null);
        if (open.isEmpty() && newValues.isEmpty()) {
            return Outcome.SAVED;
        }
        Map<String, String> mergedOld = new LinkedHashMap<>();
        Map<String, String> mergedNew = new LinkedHashMap<>();
        if (open.isPresent()) {
            open.get().getNewValues().forEach((k, v) -> {
                if (!scope.contains(k)) {
                    mergedNew.put(k, v);
                    mergedOld.put(k, open.get().getOldValues().getOrDefault(k, ""));
                }
            });
        }
        mergedOld.putAll(oldValues);
        mergedNew.putAll(newValues);
        if (open.isPresent()) {
            if (mergedNew.isEmpty()) {
                // Everything was changed back: the request is no longer needed.
                requests.decide(open.get().getId(), ChangeRequest.Status.CANCELLED, null, null, clock.instant());
                return Outcome.SAVED;
            }
            String keptNote = note != null ? note : open.get().getNote();
            requests.replacePending(open.get().getId(), ChangeRequest.encode(mergedOld), ChangeRequest.encode(mergedNew),
                    keptNote, clock.instant());
            return newValues.isEmpty() ? Outcome.SAVED : Outcome.SENT_FOR_APPROVAL;
        }
        ChangeRequest r = new ChangeRequest();
        r.setKind(ChangeRequest.Kind.SHOP);
        r.setShopId(shop.getId());
        r.setSellerId(sellerId);
        r.setOldValues(mergedOld);
        r.setNewValues(mergedNew);
        r.setNote(note);
        r.setCreatedAt(clock.instant());
        requests.insert(r);
        for (Long adminId : users.findAdminIds()) {
            notifier.send(adminId, "notify.changeRequestedShop", "/admin/changes", shop.getName());
        }
        return Outcome.SENT_FOR_APPROVAL;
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
                // Older requests only: product details no longer need approval.
                Product p = products.findById(r.getProductId()).orElseThrow(NotFoundException::new);
                applyProduct(p, r.getNewValues());
                label = p.getName();
                link = "/seller/product?id=" + p.getId();
            } else {
                Shop shop = shops.findById(r.getShopId()).orElseThrow(NotFoundException::new);
                Map<String, String> shopValues = new LinkedHashMap<>(r.getNewValues());
                String ownerName = shopValues.remove("fullName");
                if (!shopValues.isEmpty()) {
                    ShopService.applyIdentity(shop, shopValues);
                    shops.update(shop);
                }
                if (ownerName != null) {
                    User owner = users.findById(r.getSellerId()).orElseThrow(NotFoundException::new);
                    users.updateProfile(owner.getId(), ownerName, owner.getMobile(), owner.isMobileVerified());
                }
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
            if (!requests.decide(r.getId(), ChangeRequest.Status.REJECTED, adminId, note, clock.instant())) {
                throw new BusinessException("change.alreadyDecided");
            }
            audit.insert(adminId, "CHANGE_REJECT", r.getKind().name(), targetId(r), note, clock.instant());
            String label = r.isProduct() ? r.getProductName() : r.getShopName();
            String link = r.isProduct() ? "/seller/product?id=" + r.getProductId() : "/seller/shop";
            if (note == null) {
                notifier.send(r.getSellerId(), "notify.changeRejected", link, label);
            } else {
                notifier.send(r.getSellerId(), "notify.changeRejectedReason", link, label, note);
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

    private static long targetId(ChangeRequest r) {
        return r.isProduct() ? r.getProductId() : r.getShopId();
    }

    private static String validNote(Map<String, String> form) {
        FormValidator v = new FormValidator();
        String note = v.optional("changeNote", form.get("changeNote"), 500);
        v.throwIfInvalid();
        return note;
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
