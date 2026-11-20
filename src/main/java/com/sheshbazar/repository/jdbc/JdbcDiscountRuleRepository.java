package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.model.DiscountDecision;
import com.sheshbazar.model.DiscountRule;
import com.sheshbazar.model.DiscountType;
import com.sheshbazar.repository.DiscountRuleRepository;
import com.sheshbazar.repository.JdbcSupport;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class JdbcDiscountRuleRepository extends JdbcSupport implements DiscountRuleRepository {

    public JdbcDiscountRuleRepository(TransactionManager tx) {
        super(tx);
    }

    @Override
    public long insert(DiscountRule r) {
        return insert("""
                        INSERT INTO discount_rules (listing_id, decision, suggested_percent, discount_type, discount_value,
                                                    decided_by, decided_at)
                        VALUES (?, ?, ?, ?, ?, ?, ?)""",
                r.listingId(), r.decision(), r.suggestedPercent(), r.type(), r.value(), r.decidedBy(), r.decidedAt());
    }

    @Override
    public List<DiscountRule> findByListing(long listingId) {
        return query("SELECT * FROM discount_rules WHERE listing_id = ? ORDER BY decided_at DESC, id DESC LIMIT 20",
                rs -> new DiscountRule(rs.getLong("id"), rs.getLong("listing_id"),
                        enumOf(DiscountDecision.class, rs, "decision"), nullableInt(rs, "suggested_percent"),
                        enumOf(DiscountType.class, rs, "discount_type"), rs.getBigDecimal("discount_value"),
                        rs.getLong("decided_by"), instant(rs, "decided_at")),
                listingId);
    }

    @Override
    public Map<Long, Integer> answeredSuggestions(long shopId) {
        Map<Long, Integer> map = new HashMap<>();
        query("""
                SELECT d.listing_id, MAX(d.suggested_percent) AS pct
                FROM discount_rules d JOIN listings l ON l.id = d.listing_id
                WHERE l.shop_id = ? AND d.suggested_percent IS NOT NULL
                GROUP BY d.listing_id""",
                rs -> map.put(rs.getLong("listing_id"), rs.getInt("pct")), shopId);
        return map;
    }
}
