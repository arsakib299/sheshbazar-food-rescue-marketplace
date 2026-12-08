package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.repository.JdbcSupport;
import com.sheshbazar.repository.OnboardingRepository;

import java.time.Instant;

public class JdbcOnboardingRepository extends JdbcSupport implements OnboardingRepository {

    public JdbcOnboardingRepository(TransactionManager tx) {
        super(tx);
    }

    @Override
    public Progress progress(long shopId, long sellerId) {
        return queryOne("""
                        SELECT EXISTS (SELECT 1 FROM shop_images WHERE shop_id = sh.id AND kind = 'LOGO') AS logo,
                               (sh.opens_at IS NOT NULL) AS hours,
                               EXISTS (SELECT 1 FROM products WHERE shop_id = sh.id) AS product,
                               EXISTS (SELECT 1 FROM listings WHERE shop_id = sh.id) AS deal,
                               EXISTS (SELECT 1 FROM push_subscriptions WHERE user_id = ?) AS phone,
                               (sh.poster_opened_at IS NOT NULL) AS poster
                        FROM shops sh WHERE sh.id = ?""",
                rs -> new Progress(rs.getBoolean("logo"), rs.getBoolean("hours"), rs.getBoolean("product"),
                        rs.getBoolean("deal"), rs.getBoolean("phone"), rs.getBoolean("poster")),
                sellerId, shopId).orElse(new Progress(false, false, false, false, false, false));
    }

    @Override
    public void markPosterOpened(long shopId, Instant at) {
        update("UPDATE shops SET poster_opened_at = ? WHERE id = ? AND poster_opened_at IS NULL", at, shopId);
    }
}
