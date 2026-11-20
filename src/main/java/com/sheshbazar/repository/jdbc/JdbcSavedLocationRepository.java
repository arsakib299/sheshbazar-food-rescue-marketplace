package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.model.LocationLabel;
import com.sheshbazar.model.SavedLocation;
import com.sheshbazar.repository.JdbcSupport;
import com.sheshbazar.repository.SavedLocationRepository;

import java.util.List;

public class JdbcSavedLocationRepository extends JdbcSupport implements SavedLocationRepository {

    public JdbcSavedLocationRepository(TransactionManager tx) {
        super(tx);
    }

    @Override
    public List<SavedLocation> findByCustomer(long customerId) {
        return query("""
                SELECT s.id AS saved_id, s.customer_id, s.label, z.*
                FROM saved_locations s JOIN zones z ON z.id = s.zone_id
                WHERE s.customer_id = ? ORDER BY FIELD(s.label, 'HOME', 'UNIVERSITY', 'OFFICE')""",
                rs -> new SavedLocation(rs.getLong("saved_id"), rs.getLong("customer_id"),
                        enumOf(LocationLabel.class, rs, "label"), JdbcZoneRepository.map(rs)),
                customerId);
    }

    @Override
    public void upsert(long customerId, LocationLabel label, long zoneId) {
        update("""
                INSERT INTO saved_locations (customer_id, label, zone_id) VALUES (?, ?, ?)
                ON DUPLICATE KEY UPDATE zone_id = VALUES(zone_id)""", customerId, label, zoneId);
    }

    @Override
    public void delete(long customerId, LocationLabel label) {
        update("DELETE FROM saved_locations WHERE customer_id = ? AND label = ?", customerId, label);
    }
}
