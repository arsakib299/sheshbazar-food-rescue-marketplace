package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.repository.JdbcSupport;
import com.sheshbazar.repository.SettingsRepository;

import java.util.Optional;

public class JdbcSettingsRepository extends JdbcSupport implements SettingsRepository {

    public JdbcSettingsRepository(TransactionManager tx) {
        super(tx);
    }

    @Override
    public Optional<String> get(String key) {
        return queryOne("SELECT v FROM settings WHERE k = ?", rs -> rs.getString(1), key);
    }

    @Override
    public void put(String key, String value) {
        update("INSERT INTO settings (k, v) VALUES (?, ?) ON DUPLICATE KEY UPDATE v = VALUES(v)", key, value);
    }
}
