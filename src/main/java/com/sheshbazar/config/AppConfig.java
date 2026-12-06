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

    /**
     * Raster map tiles (Leaflet URL template). Default: OpenStreetMap's standard tiles, whose usage policy allows
     * light app use when every request carries a valid Referer and the attribution is shown (both done in
     * map-tiles.js). For heavier or commercial traffic configure a keyed provider (e.g. Stadia Maps, MapTiler).
     */
    public String mapTileUrl() {
        return get("MAP_TILE_URL", "map.tileUrl", "https://tile.openstreetmap.org/{z}/{x}/{y}.png");
    }

    /** Only used when the URL template contains {s}. */
    public String mapTileSubdomains() {
        return get("MAP_TILE_SUBDOMAINS", "map.tileSubdomains", "abc");
    }

    /** HTML attribution shown on the map, as the tile provider and OpenStreetMap's licence require. */
    public String mapTileAttribution() {
        return get("MAP_TILE_ATTRIBUTION", "map.tileAttribution",
                "&copy; <a href=\"https://www.openstreetmap.org/copyright\">OpenStreetMap</a> contributors");
    }

    public int mapTileMaxZoom() {
        return Integer.parseInt(get("MAP_TILE_MAX_ZOOM", "map.tileMaxZoom", "19"));
    }

    /** CSP source for the tile host, e.g. "https://tile.openstreetmap.org" (a {s} subdomain becomes *). */
    public String mapTileCspSource() {
        return cspSourceOf(mapTileUrl());
    }

    static String cspSourceOf(String url) {
        int start = url.indexOf("://") + 3;
        int end = url.indexOf('/', start);
        return url.substring(0, end < 0 ? url.length() : end).replace("{s}", "*");
    }

    /**
     * Public demo sites only: list ended demo deals again so the demo never runs empty (see DemoRestockService).
     * Off by default; never enable it for a real marketplace.
     */
    public boolean demoRestock() {
        return Boolean.parseBoolean(get("APP_DEMO_RESTOCK", "app.demoRestock", "false"));
    }

    /** Brevo API key for e-mail verification codes; empty = no e-mail (codes go to the in-app notifications). */
    public String brevoApiKey() {
        return get("BREVO_API_KEY", "mail.brevoApiKey", "");
    }

    /** Where admin alerts (e.g. a new seller to approve) are e-mailed; defaults to the site's own sender address. */
    /** Web Push: optional fixed VAPID keys (base64url raw P-256); without them the app creates and stores a pair. */
    public String vapidPublicKey() {
        return get("VAPID_PUBLIC_KEY", "push.vapidPublic", "");
    }

    public String vapidPrivateKey() {
        return get("VAPID_PRIVATE_KEY", "push.vapidPrivate", "");
    }

    /** The public address of the site, for links in e-mails sent by background jobs (no request to take it from). */
    public String siteUrl() {
        return get("SITE_URL", "app.siteUrl", "https://sheshbazar.onrender.com");
    }

    /** Contact the push services may use (https URL or mailto:). */
    public String vapidSubject() {
        return get("VAPID_SUBJECT", "push.subject", "https://sheshbazar.onrender.com");
    }

    public String adminNotifyEmail() {
        String explicit = get("ADMIN_NOTIFY_EMAIL", "app.adminNotifyEmail", "");
        return explicit.isEmpty() ? mailFrom() : explicit;
    }

    /** Signs e-mail action links; when APP_SECRET is not set, a key derived from the database password is used. */
    public String actionSecret() {
        String explicit = get("APP_SECRET", "app.secret", "");
        return explicit.isEmpty() ? "db:" + dbPassword() : explicit;
    }

    /** Gmail API (OAuth client of a Google Cloud project, refresh token for the gmail.send scope); all three or none. */
    public String gmailClientId() {
        return get("GMAIL_CLIENT_ID", "mail.gmailClientId", "");
    }

    public String gmailClientSecret() {
        return get("GMAIL_CLIENT_SECRET", "mail.gmailClientSecret", "");
    }

    public String gmailRefreshToken() {
        return get("GMAIL_REFRESH_TOKEN", "mail.gmailRefreshToken", "");
    }

    /** Sender address: the Gmail account (Gmail API) or the address verified in Brevo (Senders). */
    public String mailFrom() {
        return get("MAIL_FROM", "mail.from", "");
    }

    public String mailFromName() {
        return get("MAIL_FROM_NAME", "mail.fromName", "SheshBazar");
    }

    public int scannerIntervalSeconds() {
        return Integer.parseInt(get("APP_SCANNER_SECONDS", "app.scannerSeconds", "30"));
    }
}
