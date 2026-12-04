package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.model.Money;
import com.sheshbazar.repository.CommissionPaymentRepository;
import com.sheshbazar.repository.JdbcSupport;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public class JdbcCommissionPaymentRepository extends JdbcSupport implements CommissionPaymentRepository {

    public JdbcCommissionPaymentRepository(TransactionManager tx) {
        super(tx);
    }

    @Override
    public Optional<Payment> find(long shopId, YearMonth period) {
        return queryOne("SELECT * FROM commission_payments WHERE shop_id = ? AND period = ?",
                JdbcCommissionPaymentRepository::map, shopId, period.toString());
    }

    @Override
    public Map<Long, Payment> findByPeriod(YearMonth period) {
        Map<Long, Payment> byShop = new LinkedHashMap<>();
        for (Payment p : query("SELECT * FROM commission_payments WHERE period = ?",
                JdbcCommissionPaymentRepository::map, period.toString())) {
            byShop.put(p.shopId(), p);
        }
        return byShop;
    }

    @Override
    public void save(long shopId, YearMonth period, Money amount, Instant paidAt, long adminId, String note) {
        update("""
                        INSERT INTO commission_payments (shop_id, period, amount, paid_at, recorded_by, note)
                        VALUES (?, ?, ?, ?, ?, ?)
                        ON DUPLICATE KEY UPDATE amount = VALUES(amount), paid_at = VALUES(paid_at),
                                                recorded_by = VALUES(recorded_by), note = VALUES(note)""",
                shopId, period.toString(), amount, paidAt, adminId, note);
    }

    private static Payment map(ResultSet rs) throws SQLException {
        return new Payment(rs.getLong("shop_id"), YearMonth.parse(rs.getString("period")), money(rs, "amount"),
                instant(rs, "paid_at"), rs.getString("note"));
    }
}
