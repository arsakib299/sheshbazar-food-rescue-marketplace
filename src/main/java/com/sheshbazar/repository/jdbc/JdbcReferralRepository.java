package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.repository.JdbcSupport;
import com.sheshbazar.repository.ReferralRepository;

import java.time.Instant;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

public class JdbcReferralRepository extends JdbcSupport implements ReferralRepository {

    public JdbcReferralRepository(TransactionManager tx) {
        super(tx);
    }

    @Override
    public Optional<String> codeOf(long userId) {
        return queryOne("SELECT referral_code FROM users WHERE id = ? AND referral_code IS NOT NULL",
                rs -> rs.getString(1), userId);
    }

    @Override
    public boolean assignCode(long userId, String code) {
        if (queryLong("SELECT COUNT(*) FROM users WHERE referral_code = ?", code) > 0) {
            return false;
        }
        return update("UPDATE users SET referral_code = ? WHERE id = ? AND referral_code IS NULL", code, userId) == 1;
    }

    @Override
    public Optional<Referrer> referrerByCode(String code) {
        return queryOne("""
                        SELECT u.id, u.role, COALESCE(sh.name, u.full_name) AS display_name
                        FROM users u LEFT JOIN shops sh ON sh.seller_id = u.id
                        WHERE u.referral_code = ? AND u.active = TRUE AND u.role IN ('CUSTOMER', 'SELLER')""",
                rs -> new Referrer(rs.getLong("id"), rs.getString("role"), rs.getString("display_name")), code);
    }

    @Override
    public void setReferredBy(long userId, long referrerId) {
        update("UPDATE users SET referred_by = ? WHERE id = ? AND referred_by IS NULL AND id <> ?", referrerId, userId, referrerId);
    }

    @Override
    public Optional<Long> referredBy(long userId) {
        return queryOne("SELECT referred_by FROM users WHERE id = ? AND referred_by IS NOT NULL", rs -> rs.getLong(1), userId);
    }

    @Override
    public long countInvited(long referrerId) {
        return queryLong("SELECT COUNT(*) FROM users WHERE referred_by = ?", referrerId);
    }

    @Override
    public long countActive(long referrerId) {
        return queryLong("""
                SELECT COUNT(*) FROM users u
                WHERE u.referred_by = ?
                  AND (EXISTS (SELECT 1 FROM orders o WHERE o.customer_id = u.id AND o.status = 'COMPLETED')
                       OR EXISTS (SELECT 1 FROM orders o JOIN shops sh ON sh.id = o.shop_id
                                  WHERE sh.seller_id = u.id AND o.status = 'COMPLETED'))""", referrerId);
    }

    @Override
    public boolean insertReward(long referredUserId, long referrerUserId, Instant at) {
        return update("INSERT IGNORE INTO referral_rewards (referred_user_id, referrer_user_id, rewarded_at) VALUES (?, ?, ?)",
                referredUserId, referrerUserId, at) == 1;
    }

    @Override
    public boolean isWaived(long shopId, YearMonth period) {
        return queryLong("SELECT COUNT(*) FROM commission_waivers WHERE shop_id = ? AND period = ?", shopId, period.toString()) > 0;
    }

    @Override
    public boolean insertWaiver(long shopId, YearMonth period, long referredUserId, Instant at) {
        return update("""
                        INSERT IGNORE INTO commission_waivers (shop_id, period, reason, referred_user_id, created_at)
                        VALUES (?, ?, 'REFERRAL', ?, ?)""", shopId, period.toString(), referredUserId, at) == 1;
    }

    @Override
    public List<YearMonth> waiversFrom(long shopId, YearMonth from) {
        return query("SELECT period FROM commission_waivers WHERE shop_id = ? AND period >= ? ORDER BY period",
                rs -> YearMonth.parse(rs.getString(1)), shopId, from.toString());
    }

    @Override
    public List<Invite> recentInvites(int limit) {
        return query("""
                        SELECT u.id, COALESCE(sh.name, u.full_name) AS name, u.role, u.created_at,
                               COALESCE(rsh.name, r.full_name) AS referrer_name,
                               EXISTS (SELECT 1 FROM referral_rewards rw WHERE rw.referred_user_id = u.id) AS rewarded
                        FROM users u
                        JOIN users r ON r.id = u.referred_by
                        LEFT JOIN shops sh ON sh.seller_id = u.id
                        LEFT JOIN shops rsh ON rsh.seller_id = r.id
                        ORDER BY u.created_at DESC LIMIT ?""",
                rs -> new Invite(rs.getLong("id"), rs.getString("name"), rs.getString("role"), instant(rs, "created_at"),
                        rs.getString("referrer_name"), rs.getBoolean("rewarded")), limit);
    }
}
