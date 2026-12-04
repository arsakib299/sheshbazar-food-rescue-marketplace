package com.sheshbazar.service;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.model.Customer;
import com.sheshbazar.model.GeoPoint;
import com.sheshbazar.model.Role;
import com.sheshbazar.model.Seller;
import com.sheshbazar.model.SellerStatus;
import com.sheshbazar.model.Shop;
import com.sheshbazar.model.ShopCategory;
import com.sheshbazar.model.User;
import com.sheshbazar.model.Zone;
import com.sheshbazar.repository.ShopRepository;
import com.sheshbazar.repository.UserRepository;
import com.sheshbazar.repository.ZoneRepository;
import com.sheshbazar.service.notification.Notifier;
import com.sheshbazar.util.FormValidator;
import com.sheshbazar.util.PasswordHasher;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Registration and login, including failed-login throttling. */
public class AuthService {
    public static final int MAX_FAILED_LOGINS = 5;
    public static final Duration LOCK_DURATION = Duration.ofMinutes(15);
    /** Verified against when the account does not exist, so timing does not reveal which e-mails are registered. */
    private static final String DUMMY_HASH = PasswordHasher.hash("not-a-real-password");

    private final UserRepository users;
    private final ShopRepository shops;
    private final ZoneRepository zones;
    private final Notifier notifier;
    private final TransactionManager tx;
    private final Clock clock;

    public AuthService(UserRepository users, ShopRepository shops, ZoneRepository zones, Notifier notifier,
                       TransactionManager tx, Clock clock) {
        this.users = users;
        this.shops = shops;
        this.zones = zones;
        this.notifier = notifier;
        this.tx = tx;
        this.clock = clock;
    }

    public Customer registerCustomer(Map<String, String> form) {
        FormValidator v = new FormValidator();
        Customer c = new Customer();
        fillAccount(c, form, v);
        v.throwIfInvalid();
        tx.run(() -> users.insert(c));
        return c;
    }

    public Seller registerSeller(Map<String, String> form) {
        FormValidator v = new FormValidator();
        Seller s = new Seller();
        fillAccount(s, form, v);
        Shop shop = new Shop();
        shop.setName(v.required("shopName", form.get("shopName"), 120));
        shop.setCategory(v.enumValue("shopCategory", ShopCategory.class, form.get("shopCategory")));
        shop.setAddress(v.required("shopAddress", form.get("shopAddress"), 255));
        shop.setDivision(v.required("division", form.get("division"), 60));
        shop.setDistrict(v.required("district", form.get("district"), 60));
        shop.setArea(v.required("area", form.get("area"), 80));
        Double lat = v.optionalCoordinate("lat", form.get("lat"), 20.5, 26.7);
        Double lon = v.optionalCoordinate("lon", form.get("lon"), 88.0, 92.7);
        Zone zone = parseZone(form.get("zoneId"), v);
        v.throwIfInvalid();

        Instant now = clock.instant();
        shop.setZoneId(zone.getId());
        shop.setLocation(lat != null && lon != null ? new GeoPoint(lat, lon) : zone.getCenter());
        shop.setCreatedAt(now);
        s.setStatus(SellerStatus.PENDING);
        s.setStatusChangedAt(now);
        tx.run(() -> {
            users.insert(s);
            shop.setSellerId(s.getId());
            shops.insert(shop);
            for (Long adminId : users.findAdminIds()) {
                notifier.send(adminId, "notify.newSeller", "/admin/seller?id=" + s.getId(), shop.getName());
            }
        });
        s.setShop(shop);
        return s;
    }

    private Zone parseZone(String value, FormValidator v) {
        try {
            return zones.findById(Long.parseLong(value == null ? "" : value.trim())).orElseGet(() -> {
                v.reject("zoneId", "validation.choice");
                return null;
            });
        } catch (NumberFormatException e) {
            v.reject("zoneId", "validation.choice");
            return null;
        }
    }

    private void fillAccount(User user, Map<String, String> form, FormValidator v) {
        user.setFullName(v.required("fullName", form.get("fullName"), 100));
        user.setEmail(v.email("email", form.get("email")));
        user.setMobile(v.mobile("mobile", form.get("mobile")));
        String password = v.password("password", form.get("password"), form.get("confirmPassword"));
        if (!v.hasErrors()) {
            if (users.existsByEmail(user.getEmail())) {
                v.reject("email", "validation.emailTaken");
            }
            if (users.existsByMobile(user.getMobile())) {
                v.reject("mobile", "validation.mobileTaken");
            }
        }
        if (!v.hasErrors()) {
            user.setPasswordHash(PasswordHasher.hash(password));
        }
        user.setCreatedAt(clock.instant());
    }

    /**
     * Authenticates by e-mail or mobile. {@code allowedRoles} separates the public login from the admin login.
     * Five wrong passwords lock the account for 15 minutes.
     */
    public User login(String identifier, String password, Set<Role> allowedRoles) {
        String id = identifier == null ? "" : identifier.trim();
        id = id.contains("@") ? id.toLowerCase(Locale.ROOT) : FormValidator.normalizeMobile(id);
        Instant now = clock.instant();
        User user = users.findByLogin(id).orElse(null);
        if (user == null) {
            PasswordHasher.verify(password, DUMMY_HASH);
            throw new BusinessException("error.badCredentials");
        }
        if (user.isLockedAt(now)) {
            long minutes = Math.max(1, Duration.between(now, user.getLockedUntil()).toMinutes());
            throw new BusinessException("error.locked", minutes);
        }
        if (!PasswordHasher.verify(password, user.getPasswordHash())) {
            user.registerFailedLogin(now, MAX_FAILED_LOGINS, LOCK_DURATION);
            users.updateLoginState(user);
            throw new BusinessException("error.badCredentials");
        }
        if (!allowedRoles.contains(user.getRole())) {
            throw new BusinessException("error.badCredentials");
        }
        if (!user.isActive()) {
            throw new BusinessException("error.accountDisabled");
        }
        user.registerSuccessfulLogin();
        users.updateLoginState(user);
        return user;
    }

    public void markEmailVerified(long userId) {
        users.markEmailVerified(userId);
    }

    /** The account's e-mail address, where its verification code is sent. */
    public String emailOf(long userId) {
        return users.findById(userId).map(User::getEmail).orElse(null);
    }
}
