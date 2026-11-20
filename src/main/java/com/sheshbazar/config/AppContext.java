package com.sheshbazar.config;

import com.sheshbazar.repository.NotificationRepository;
import com.sheshbazar.repository.SettingsRepository;
import com.sheshbazar.repository.ShopRepository;
import com.sheshbazar.repository.UserRepository;
import com.sheshbazar.repository.ZoneRepository;
import com.sheshbazar.repository.jdbc.JdbcNotificationRepository;
import com.sheshbazar.repository.jdbc.JdbcSettingsRepository;
import com.sheshbazar.repository.jdbc.JdbcShopRepository;
import com.sheshbazar.repository.jdbc.JdbcUserRepository;
import com.sheshbazar.repository.jdbc.JdbcZoneRepository;
import com.sheshbazar.service.AuthService;
import com.sheshbazar.service.LocationService;
import com.sheshbazar.service.OtpService;
import com.sheshbazar.service.SettingsService;
import com.sheshbazar.service.notification.InAppNotifier;
import com.sheshbazar.service.notification.Notifier;
import com.sheshbazar.util.DemoClock;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.servlet.ServletContext;

import java.time.Clock;

/**
 * Composition root: builds the object graph once at startup and hands out dependencies
 * (manual dependency injection, no framework).
 */
public final class AppContext implements AutoCloseable {
    public static final String ATTRIBUTE = AppContext.class.getName();

    private final AppConfig config;
    private final HikariDataSource dataSource;
    private final DemoClock clock;

    private final UserRepository users;
    private final ZoneRepository zones;
    private final ShopRepository shops;
    private final NotificationRepository notifications;

    private final SettingsService settingsService;
    private final AuthService authService;
    private final OtpService otpService;
    private final LocationService locationService;

    public AppContext(AppConfig config) {
        this.config = config;
        this.dataSource = createDataSource(config);
        TransactionManager tx = new TransactionManager(dataSource);

        SettingsRepository settingsRepo = new JdbcSettingsRepository(tx);
        this.settingsService = new SettingsService(settingsRepo);
        this.clock = new DemoClock(Clock.systemUTC(), settingsService.clockOffset());

        this.users = new JdbcUserRepository(tx);
        this.zones = new JdbcZoneRepository(tx);
        this.shops = new JdbcShopRepository(tx);
        this.notifications = new JdbcNotificationRepository(tx);

        Notifier notifier = new InAppNotifier(notifications, clock);
        this.authService = new AuthService(users, shops, zones, notifier, tx, clock);
        this.otpService = new OtpService(notifier, clock, config.devMode());
        this.locationService = new LocationService(zones);
    }

    private static HikariDataSource createDataSource(AppConfig config) {
        HikariConfig hc = new HikariConfig();
        hc.setJdbcUrl(config.dbUrl());
        hc.setUsername(config.dbUser());
        hc.setPassword(config.dbPassword());
        hc.setMaximumPoolSize(config.dbPoolSize());
        hc.setPoolName("sheshbazar");
        hc.setDriverClassName("com.mysql.cj.jdbc.Driver");
        hc.addDataSourceProperty("cachePrepStmts", "true");
        hc.addDataSourceProperty("useServerPrepStmts", "true");
        // Fail fast is disabled so the container can start before MySQL is ready (Docker).
        hc.setInitializationFailTimeout(-1);
        return new HikariDataSource(hc);
    }

    public static AppContext get(ServletContext servletContext) {
        return (AppContext) servletContext.getAttribute(ATTRIBUTE);
    }

    public AppConfig config() {
        return config;
    }

    public Clock clock() {
        return clock;
    }

    public DemoClock demoClock() {
        return clock;
    }

    public NotificationRepository notifications() {
        return notifications;
    }

    public LocationService locationService() {
        return locationService;
    }

    public SettingsService settingsService() {
        return settingsService;
    }

    public AuthService authService() {
        return authService;
    }

    public OtpService otpService() {
        return otpService;
    }

    /** Starts background work after the context is published. */
    public void start() {
        // Background jobs are registered here (see scheduler package).
    }

    @Override
    public void close() {
        dataSource.close();
    }
}
