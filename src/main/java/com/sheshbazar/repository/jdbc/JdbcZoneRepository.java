package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.model.GeoPoint;
import com.sheshbazar.model.Zone;
import com.sheshbazar.model.ZoneType;
import com.sheshbazar.repository.JdbcSupport;
import com.sheshbazar.repository.ZoneRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class JdbcZoneRepository extends JdbcSupport implements ZoneRepository {

    public JdbcZoneRepository(TransactionManager tx) {
        super(tx);
    }

    @Override
    public Optional<Zone> findById(long id) {
        return queryOne("SELECT * FROM zones WHERE id = ?", JdbcZoneRepository::map, id);
    }

    @Override
    public List<Zone> findAll() {
        return query("SELECT * FROM zones ORDER BY popular DESC, FIELD(type, 'CAMPUS', 'MARKET', 'NEIGHBOURHOOD'), name",
                JdbcZoneRepository::map);
    }

    static Zone map(ResultSet rs) throws SQLException {
        return new Zone(rs.getLong("id"), rs.getString("name"), rs.getString("name_bn"),
                enumOf(ZoneType.class, rs, "type"), rs.getString("district"), rs.getString("locality"),
                new GeoPoint(rs.getDouble("lat"), rs.getDouble("lon")), rs.getBoolean("popular"));
    }
}
