package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.repository.BoxScheduleRepository;
import com.sheshbazar.repository.JdbcSupport;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class JdbcBoxScheduleRepository extends JdbcSupport implements BoxScheduleRepository {

    public JdbcBoxScheduleRepository(TransactionManager tx) {
        super(tx);
    }

    @Override
    public long insert(Schedule s, Instant at) {
        return insert("""
                        INSERT INTO box_schedules (shop_id, title, description, category, food_type, box_price, min_value,
                                                   box_count, pickup_start, pickup_end, active, last_listed_on, created_at,
                                                   dietary_tags)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""",
                s.shopId(), s.title(), s.description(), s.category(), s.foodType(), s.boxPrice(), s.minValue(), s.count(),
                Time.valueOf(s.pickupStart()), Time.valueOf(s.pickupEnd()), s.active(),
                s.lastListedOn() == null ? null : Date.valueOf(s.lastListedOn()), at, s.dietaryTags());
    }

    @Override
    public Optional<Schedule> findById(long id) {
        return queryOne("SELECT * FROM box_schedules WHERE id = ?", JdbcBoxScheduleRepository::map, id);
    }

    @Override
    public List<Schedule> findByShop(long shopId) {
        return query("SELECT * FROM box_schedules WHERE shop_id = ? ORDER BY pickup_start, id", JdbcBoxScheduleRepository::map, shopId);
    }

    @Override
    public List<Schedule> findActive() {
        return query("SELECT * FROM box_schedules WHERE active = TRUE", JdbcBoxScheduleRepository::map);
    }

    @Override
    public void setActive(long id, boolean active) {
        update("UPDATE box_schedules SET active = ? WHERE id = ?", active, id);
    }

    @Override
    public void delete(long id) {
        update("DELETE FROM box_schedules WHERE id = ?", id);
    }

    @Override
    public void markListed(long id, LocalDate on) {
        update("UPDATE box_schedules SET last_listed_on = ? WHERE id = ?", Date.valueOf(on), id);
    }

    private static Schedule map(ResultSet rs) throws SQLException {
        Date last = rs.getDate("last_listed_on");
        return new Schedule(rs.getLong("id"), rs.getLong("shop_id"), rs.getString("title"), rs.getString("description"),
                rs.getString("category"), rs.getString("food_type"), money(rs, "box_price"), money(rs, "min_value"),
                rs.getInt("box_count"), rs.getTime("pickup_start").toLocalTime(), rs.getTime("pickup_end").toLocalTime(),
                rs.getBoolean("active"), last == null ? null : last.toLocalDate(), rs.getString("dietary_tags"));
    }
}
