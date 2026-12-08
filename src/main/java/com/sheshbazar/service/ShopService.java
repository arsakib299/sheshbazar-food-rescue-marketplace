package com.sheshbazar.service;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.NotFoundException;
import com.sheshbazar.model.AlertThreshold;
import com.sheshbazar.model.GeoPoint;
import com.sheshbazar.model.Seller;
import com.sheshbazar.model.SellerStatus;
import com.sheshbazar.model.Shop;
import com.sheshbazar.model.ShopCategory;
import com.sheshbazar.model.ShopImage;
import com.sheshbazar.model.ShopImageKind;
import com.sheshbazar.model.Zone;
import com.sheshbazar.repository.ShopImageRepository;
import com.sheshbazar.repository.ShopRepository;
import com.sheshbazar.repository.UserRepository;
import com.sheshbazar.repository.ZoneRepository;
import com.sheshbazar.service.notification.Notifier;
import com.sheshbazar.util.FormValidator;
import com.sheshbazar.util.ImageProcessor;

import java.time.Clock;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Seller-side shop profile, alert preferences and re-submission after rejection. */
public class ShopService {
    private final UserRepository users;
    private final ShopRepository shops;
    private final ZoneRepository zones;
    private final ShopImageRepository images;
    private final Notifier notifier;
    private final TransactionManager tx;
    private final Clock clock;

    public ShopService(UserRepository users, ShopRepository shops, ZoneRepository zones, ShopImageRepository images,
                       Notifier notifier, TransactionManager tx, Clock clock) {
        this.users = users;
        this.shops = shops;
        this.zones = zones;
        this.images = images;
        this.notifier = notifier;
        this.tx = tx;
        this.clock = clock;
    }

    /** The seller with their shop attached. */
    public Seller seller(long sellerId) {
        Seller seller = users.findById(sellerId).filter(Seller.class::isInstance).map(Seller.class::cast)
                .orElseThrow(NotFoundException::new);
        seller.setShop(shops.findBySellerId(sellerId).orElseThrow(NotFoundException::new));
        return seller;
    }

    public Shop shopOf(long sellerId) {
        return shops.findBySellerId(sellerId).orElseThrow(NotFoundException::new);
    }

    public Shop shopById(long shopId) {
        return shops.findById(shopId).orElseThrow(NotFoundException::new);
    }

    public List<Zone> zones() {
        return zones.findAll();
    }

    /** A held change of the shop's name or category: only the changed fields, old and new. */
    public record IdentityChange(Map<String, String> oldValues, Map<String, String> newValues) {
    }

    public void updateShop(long sellerId, Map<String, String> form) {
        updateShop(sellerId, form, false);
    }

    /**
     * Validates and saves the shop details. With {@code holdIdentity} a changed name or category is not saved but
     * returned, so it can wait for an admin; every other field is saved right away.
     */
    public Optional<IdentityChange> updateShop(long sellerId, Map<String, String> form, boolean holdIdentity) {
        FormValidator v = new FormValidator();
        Shop shop = shopOf(sellerId);
        Map<String, String> before = identityValues(shop);
        shop.setName(v.required("shopName", form.get("shopName"), 120));
        shop.setCategory(v.enumValue("shopCategory", ShopCategory.class, form.get("shopCategory")));
        shop.setAddress(v.required("shopAddress", form.get("shopAddress"), 255));
        shop.setDivision(v.required("division", form.get("division"), 60));
        shop.setDistrict(v.required("district", form.get("district"), 60));
        shop.setArea(v.required("area", form.get("area"), 80));
        Double lat = v.optionalCoordinate("lat", form.get("lat"), 20.5, 26.7);
        Double lon = v.optionalCoordinate("lon", form.get("lon"), 88.0, 92.7);
        Zone zone = null;
        try {
            zone = zones.findById(Long.parseLong(form.getOrDefault("zoneId", ""))).orElse(null);
        } catch (NumberFormatException ignored) {
            // reported below
        }
        if (zone == null) {
            v.reject("zoneId", "validation.choice");
        }
        LocalTime opens = time(v, "opensAt", form.get("opensAt"));
        LocalTime closes = time(v, "closesAt", form.get("closesAt"));
        if (!v.hasErrors()) {
            if (opens == null && closes != null) {
                v.reject("opensAt", "validation.hoursBoth");
            } else if (opens != null && closes == null) {
                v.reject("closesAt", "validation.hoursBoth");
            } else if (opens != null && opens.equals(closes)) {
                v.reject("closesAt", "validation.hoursSame");
            }
        }
        v.throwIfInvalid();
        shop.setOpensAt(opens);
        shop.setClosesAt(closes);
        shop.setZoneId(zone.getId());
        shop.setLocation(lat != null && lon != null ? new GeoPoint(lat, lon) : zone.getCenter());
        Optional<IdentityChange> held = Optional.empty();
        if (holdIdentity) {
            Map<String, String> after = identityValues(shop);
            Map<String, String> oldValues = new java.util.LinkedHashMap<>();
            Map<String, String> newValues = new java.util.LinkedHashMap<>();
            for (String key : IDENTITY_FIELDS) {
                if (!before.get(key).equals(after.get(key))) {
                    oldValues.put(key, before.get(key));
                    newValues.put(key, after.get(key));
                }
            }
            if (!newValues.isEmpty()) {
                held = Optional.of(new IdentityChange(oldValues, newValues));
            }
            applyIdentity(shop, before);
        }
        shops.update(shop);
        return held;
    }

    /** Shop details the admin checked when verifying the shop: they change only with the admin's approval. */
    public static final List<String> IDENTITY_FIELDS =
            List.of("shopName", "shopCategory", "shopAddress", "division", "district", "area", "zoneId");

    public static Map<String, String> identityValues(Shop shop) {
        Map<String, String> m = new java.util.LinkedHashMap<>();
        m.put("shopName", shop.getName());
        m.put("shopCategory", shop.getCategory().name());
        m.put("shopAddress", shop.getAddress());
        m.put("division", shop.getDivision());
        m.put("district", shop.getDistrict());
        m.put("area", shop.getArea());
        m.put("zoneId", String.valueOf(shop.getZoneId()));
        return m;
    }

    /** Sets the given identity fields (only those present) on the shop. */
    public static void applyIdentity(Shop shop, Map<String, String> values) {
        values.forEach((key, value) -> {
            switch (key) {
                case "shopName" -> shop.setName(value);
                case "shopCategory" -> shop.setCategory(ShopCategory.valueOf(value));
                case "shopAddress" -> shop.setAddress(value);
                case "division" -> shop.setDivision(value);
                case "district" -> shop.setDistrict(value);
                case "area" -> shop.setArea(value);
                case "zoneId" -> shop.setZoneId(Long.parseLong(value));
                default -> { }
            }
        });
    }

    /** Optional "HH:mm" time; blank means not set. Seconds are dropped. */
    private static LocalTime time(FormValidator v, String field, String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalTime.parse(value.trim()).withSecond(0).withNano(0);
        } catch (DateTimeParseException e) {
            v.reject(field, "validation.time");
            return null;
        }
    }

    /** Validates, resizes and stores the shop's logo or cover photo, replacing the old one. */
    public void saveImage(long sellerId, ShopImageKind kind, byte[] upload) {
        if (kind == null) {
            throw new BusinessException("error.image.missing");
        }
        Shop shop = shopOf(sellerId);
        ImageProcessor.Result result = ImageProcessor.process(upload, kind);
        images.save(new ShopImage(shop.getId(), kind, result.contentType(), result.data(), clock.instant()));
    }

    public void removeImage(long sellerId, ShopImageKind kind) {
        if (kind != null) {
            images.delete(shopOf(sellerId).getId(), kind);
        }
    }

    public Optional<ShopImage> image(long shopId, ShopImageKind kind) {
        return kind == null ? Optional.empty() : images.find(shopId, kind);
    }

    /** A rejected seller who fixed their details asks for another review (State: REJECTED -> PENDING). */
    public void resubmit(long sellerId) {
        tx.run(() -> {
            Seller seller = seller(sellerId);
            if (seller.getStatus() != SellerStatus.REJECTED && seller.getStatus() != SellerStatus.PENDING) {
                throw new BusinessException("error.invalidTransition", seller.getStatus().name(), "PENDING");
            }
            if (seller.getStatus() == SellerStatus.REJECTED) {
                seller.changeStatus(SellerStatus.PENDING, null, clock.instant());
            } else {
                seller.setAdminNote(null);
                seller.setStatusChangedAt(clock.instant());
            }
            users.updateSellerStatus(seller);
            for (Long adminId : users.findAdminIds()) {
                notifier.send(adminId, "notify.sellerResubmitted", "/admin/seller?id=" + sellerId,
                        seller.getShop().getName());
            }
        });
    }

    public void updateAlertThresholds(long sellerId, Set<AlertThreshold> thresholds) {
        users.updateSellerThresholds(sellerId, AlertThreshold.toCsv(thresholds));
    }
}
