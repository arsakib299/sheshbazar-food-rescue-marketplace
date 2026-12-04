package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.model.Admin;
import com.sheshbazar.model.AlertThreshold;
import com.sheshbazar.model.Customer;
import com.sheshbazar.model.GeoPoint;
import com.sheshbazar.model.Role;
import com.sheshbazar.model.Seller;
import com.sheshbazar.model.SellerStatus;
import com.sheshbazar.model.Shop;
import com.sheshbazar.model.ShopCategory;
import com.sheshbazar.model.User;
import com.sheshbazar.repository.JdbcSupport;
import com.sheshbazar.repository.UserRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class JdbcUserRepository extends JdbcSupport implements UserRepository {
    private static final String SELECT = """
            SELECT u.*, c.no_show_count, c.cod_allowed,
                   s.status AS seller_status, s.admin_note, s.status_changed_at, s.alert_thresholds
            FROM users u
            LEFT JOIN customers c ON c.user_id = u.id
            LEFT JOIN sellers s ON s.user_id = u.id
            """;

    public JdbcUserRepository(TransactionManager tx) {
        super(tx);
    }

    @Override
    public Optional<User> findById(long id) {
        return queryOne(SELECT + " WHERE u.id = ?", JdbcUserRepository::mapUser, id);
    }

    @Override
    public Optional<User> findByLogin(String emailOrMobile) {
        return queryOne(SELECT + " WHERE u.email = ? OR u.mobile = ?", JdbcUserRepository::mapUser,
                emailOrMobile, emailOrMobile);
    }

    @Override
    public boolean existsByEmail(String email) {
        return queryLong("SELECT COUNT(*) FROM users WHERE email = ?", email) > 0;
    }

    @Override
    public boolean existsByMobile(String mobile) {
        return queryLong("SELECT COUNT(*) FROM users WHERE mobile = ?", mobile) > 0;
    }

    @Override
    public long insert(User user) {
        long id = insert("""
                        INSERT INTO users (role, full_name, email, mobile, password_hash, mobile_verified, email_verified, active, created_at)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)""",
                user.getRole(), user.getFullName(), user.getEmail(), user.getMobile(), user.getPasswordHash(),
                user.isMobileVerified(), user.isEmailVerified(), user.isActive(), user.getCreatedAt());
        user.setId(id);
        // Polymorphism: the subtype decides which extra row is written.
        if (user instanceof Customer c) {
            update("INSERT INTO customers (user_id, no_show_count, cod_allowed) VALUES (?, ?, ?)",
                    id, c.getNoShowCount(), c.isCodAllowed());
        } else if (user instanceof Seller s) {
            update("INSERT INTO sellers (user_id, status, status_changed_at, alert_thresholds) VALUES (?, ?, ?, ?)",
                    id, s.getStatus(), s.getStatusChangedAt(), AlertThreshold.toCsv(s.getAlertThresholds()));
        }
        return id;
    }

    @Override
    public void updateLoginState(User user) {
        update("UPDATE users SET failed_logins = ?, locked_until = ? WHERE id = ?",
                user.getFailedLogins(), user.getLockedUntil(), user.getId());
    }

    @Override
    public void markEmailVerified(long userId) {
        update("UPDATE users SET email_verified = TRUE WHERE id = ?", userId);
    }

    @Override
    public void markMobileVerified(long userId) {
        update("UPDATE users SET mobile_verified = TRUE WHERE id = ?", userId);
    }

    @Override
    public void updateProfile(long userId, String fullName, String mobile, boolean mobileVerified) {
        update("UPDATE users SET full_name = ?, mobile = ?, mobile_verified = ? WHERE id = ?",
                fullName, mobile, mobileVerified, userId);
    }

    @Override
    public void updatePassword(long userId, String passwordHash) {
        update("UPDATE users SET password_hash = ?, failed_logins = 0, locked_until = NULL WHERE id = ?",
                passwordHash, userId);
    }

    @Override
    public void updateSellerStatus(Seller seller) {
        update("UPDATE sellers SET status = ?, admin_note = ?, status_changed_at = ? WHERE user_id = ?",
                seller.getStatus(), seller.getAdminNote(), seller.getStatusChangedAt(), seller.getId());
    }

    @Override
    public void updateSellerThresholds(long sellerId, String csv) {
        update("UPDATE sellers SET alert_thresholds = ? WHERE user_id = ?", csv, sellerId);
    }

    @Override
    public void updateCustomerNoShow(Customer customer) {
        update("UPDATE customers SET no_show_count = ?, cod_allowed = ? WHERE user_id = ?",
                customer.getNoShowCount(), customer.isCodAllowed(), customer.getId());
    }

    @Override
    public void setActive(long userId, boolean active) {
        update("UPDATE users SET active = ? WHERE id = ?", active, userId);
    }

    @Override
    public List<Seller> findSellers(SellerStatus statusOrNull) {
        String sql = """
                SELECT u.*, NULL AS no_show_count, NULL AS cod_allowed,
                       s.status AS seller_status, s.admin_note, s.status_changed_at, s.alert_thresholds,
                       sh.id AS shop_id, sh.name AS shop_name, sh.category AS shop_category, sh.address AS shop_address,
                       sh.division, sh.district, sh.area, sh.zone_id, sh.lat, sh.lon, z.name AS zone_name
                FROM users u
                JOIN sellers s ON s.user_id = u.id
                LEFT JOIN shops sh ON sh.seller_id = u.id
                LEFT JOIN zones z ON z.id = sh.zone_id
                """;
        RowMapper<Seller> mapper = rs -> {
            Seller seller = (Seller) mapUser(rs);
            long shopId = rs.getLong("shop_id");
            if (!rs.wasNull()) {
                Shop shop = new Shop();
                shop.setId(shopId);
                shop.setSellerId(seller.getId());
                shop.setName(rs.getString("shop_name"));
                shop.setCategory(enumOf(ShopCategory.class, rs, "shop_category"));
                shop.setAddress(rs.getString("shop_address"));
                shop.setDivision(rs.getString("division"));
                shop.setDistrict(rs.getString("district"));
                shop.setArea(rs.getString("area"));
                shop.setZoneId(rs.getLong("zone_id"));
                shop.setZoneName(rs.getString("zone_name"));
                shop.setLocation(new GeoPoint(rs.getDouble("lat"), rs.getDouble("lon")));
                shop.setVerified(seller.getStatus() == SellerStatus.VERIFIED);
                seller.setShop(shop);
            }
            return seller;
        };
        if (statusOrNull == null) {
            return query(sql + " ORDER BY FIELD(s.status, 'PENDING', 'VERIFIED', 'SUSPENDED', 'REJECTED'), u.created_at",
                    mapper);
        }
        return query(sql + " WHERE s.status = ? ORDER BY u.created_at", mapper, statusOrNull);
    }

    @Override
    public List<Customer> findCustomers() {
        return query(SELECT + " WHERE u.role = 'CUSTOMER' ORDER BY c.no_show_count DESC, u.created_at DESC",
                rs -> (Customer) mapUser(rs));
    }

    @Override
    public List<Long> findAdminIds() {
        return query("SELECT id FROM users WHERE role = 'ADMIN' AND active = TRUE", rs -> rs.getLong(1));
    }

    @Override
    public long countByRole(Role role) {
        return queryLong("SELECT COUNT(*) FROM users WHERE role = ?", role);
    }

    @Override
    public long countSellersByStatus(SellerStatus status) {
        return queryLong("SELECT COUNT(*) FROM sellers WHERE status = ?", status);
    }

    /** Factory-style mapping: the role column decides which User subclass is created. */
    private static User mapUser(ResultSet rs) throws SQLException {
        Role role = enumOf(Role.class, rs, "role");
        User user = switch (role) {
            case CUSTOMER -> {
                Customer c = new Customer();
                c.setNoShowCount(rs.getInt("no_show_count"));
                c.setCodAllowed(rs.getBoolean("cod_allowed"));
                yield c;
            }
            case SELLER -> {
                Seller s = new Seller();
                s.setStatus(enumOf(SellerStatus.class, rs, "seller_status"));
                s.setAdminNote(rs.getString("admin_note"));
                s.setStatusChangedAt(instant(rs, "status_changed_at"));
                s.setAlertThresholds(AlertThreshold.parse(rs.getString("alert_thresholds")));
                yield s;
            }
            case ADMIN -> new Admin();
        };
        user.setId(rs.getLong("id"));
        user.setFullName(rs.getString("full_name"));
        user.setEmail(rs.getString("email"));
        user.setMobile(rs.getString("mobile"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setMobileVerified(rs.getBoolean("mobile_verified"));
        user.setEmailVerified(rs.getBoolean("email_verified"));
        user.setActive(rs.getBoolean("active"));
        user.setFailedLogins(rs.getInt("failed_logins"));
        user.setLockedUntil(instant(rs, "locked_until"));
        user.setCreatedAt(instant(rs, "created_at"));
        return user;
    }
}
