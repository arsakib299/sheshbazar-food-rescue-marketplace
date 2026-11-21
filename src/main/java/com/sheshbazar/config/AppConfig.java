package com.sheshbazar.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Reads configuration from environment variables first (Docker), then from the git-ignored
 * classpath file db.properties (local development).
 */
public final class AppConfig {
    private final Properties file = new Properties();

    public AppConfig() {
        try (InputStream in = AppConfig.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) {
                file.load(in);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read db.properties", e);
        }
    }

    private String get(String envName, String propName, String fallback) {
        String env = System.getenv(envName);
        if (env != null && !env.isBlank()) {
            return env.trim();
        }
        String prop = file.getProperty(propName);
        return prop != null && !prop.isBlank() ? prop.trim() : fallback;
    }

    public String dbUrl() {
        return get("DB_URL", "db.url",
                "jdbc:mysql://localhost:3306/sheshbazar?useSSL=false&allowPublicKeyRetrieval=true"
                        + "&connectionTimeZone=UTC&characterEncoding=UTF-8");
    }

    public String dbUser() {
        return get("DB_USER", "db.user", "sheshbazar");
    }

    public String dbPassword() {
        return get("DB_PASSWORD", "db.password", "");
    }

    public int dbPoolSize() {
        return Integer.parseInt(get("DB_POOL_SIZE", "db.poolSize", "10"));
    }

    /** Dev mode shows OTP codes on screen instead of sending SMS. */
    public boolean devMode() {
        return Boolean.parseBoolean(get("APP_DEV_MODE", "app.devMode", "false"));
    }

    /** Set to true when served over HTTPS so the session cookie gets the Secure flag. */
    public boolean secureCookies() {
        return Boolean.parseBoolean(get("APP_SECURE_COOKIES", "app.secureCookies", "false"));
    }

    /** Base URL of the Nominatim-compatible geocoder used by the location map (place search, reverse lookup). */
    public String geocoderUrl() {
        return get("GEOCODER_URL", "geocoder.url", "https://nominatim.openstreetmap.org");
    }

    /** Identifies the app to the geocoder, as its usage policy requires. Contains no personal data. */
    public String geocoderUserAgent() {
        return get("GEOCODER_USER_AGENT", "geocoder.userAgent", "SheshBazar/1.0 (university food-rescue demo)");
    }

    public int scannerIntervalSeconds() {
        return Integer.parseInt(get("APP_SCANNER_SECONDS", "app.scannerSeconds", "30"));
    }
}
