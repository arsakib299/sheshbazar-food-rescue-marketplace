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
import com.sheshbazar.model.Zone;
import com.sheshbazar.repository.ShopRepository;
import com.sheshbazar.repository.UserRepository;
import com.sheshbazar.repository.ZoneRepository;
import com.sheshbazar.service.notification.Notifier;
import com.sheshbazar.util.FormValidator;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Seller-side shop profile, alert preferences and re-submission after rejection. */
public class ShopService {
    private final UserRepository users;
    private final ShopRepository shops;
    private final ZoneRepository zones;
    private final Notifier notifier;
    private final TransactionManager tx;
    private final Clock clock;

    public ShopService(UserRepository users, ShopRepository shops, ZoneRepository zones, Notifier notifier,
                       TransactionManager tx, Clock clock) {
        this.users = users;
        this.shops = shops;
        this.zones = zones;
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

    public void updateShop(long sellerId, Map<String, String> form) {
        FormValidator v = new FormValidator();
        Shop shop = shopOf(sellerId);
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
        v.throwIfInvalid();
        shop.setZoneId(zone.getId());
        shop.setLocation(lat != null && lon != null ? new GeoPoint(lat, lon) : zone.getCenter());
        shops.update(shop);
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
