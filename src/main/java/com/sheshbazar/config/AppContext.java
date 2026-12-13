package com.sheshbazar.config;

import com.sheshbazar.repository.AlertLogRepository;
import com.sheshbazar.repository.AuditLogRepository;
import com.sheshbazar.repository.BatchRepository;
import com.sheshbazar.repository.DiscountRuleRepository;
import com.sheshbazar.repository.ListingRepository;
import com.sheshbazar.repository.NotificationRepository;
import com.sheshbazar.repository.OrderRepository;
import com.sheshbazar.repository.ProductRepository;
import com.sheshbazar.repository.ReviewRepository;
import com.sheshbazar.repository.jdbc.JdbcCommissionPaymentRepository;
import com.sheshbazar.repository.jdbc.JdbcEarningsRepository;
import com.sheshbazar.repository.jdbc.JdbcFavouriteRepository;
import com.sheshbazar.repository.jdbc.JdbcReviewRepository;
import com.sheshbazar.repository.jdbc.JdbcBoxScheduleRepository;
import com.sheshbazar.repository.jdbc.JdbcReportRepository;
import com.sheshbazar.repository.SavedLocationRepository;
import com.sheshbazar.repository.ShopRepository;
import com.sheshbazar.repository.UserRepository;
import com.sheshbazar.repository.ZoneRepository;
import com.sheshbazar.repository.jdbc.JdbcAlertLogRepository;
import com.sheshbazar.repository.jdbc.JdbcAuditLogRepository;
import com.sheshbazar.repository.jdbc.JdbcBatchRepository;
import com.sheshbazar.repository.jdbc.JdbcDiscountRuleRepository;
import com.sheshbazar.repository.jdbc.JdbcListingRepository;
import com.sheshbazar.repository.jdbc.JdbcNotificationRepository;
import com.sheshbazar.repository.jdbc.JdbcOrderRepository;
import com.sheshbazar.repository.jdbc.JdbcProductRepository;
import com.sheshbazar.repository.jdbc.JdbcSavedLocationRepository;
import com.sheshbazar.repository.jdbc.JdbcSettingsRepository;
import com.sheshbazar.repository.jdbc.JdbcProductImageRepository;
import com.sheshbazar.repository.jdbc.JdbcShopImageRepository;
import com.sheshbazar.repository.jdbc.JdbcShopRepository;
import com.sheshbazar.repository.jdbc.JdbcUserRepository;
import com.sheshbazar.repository.jdbc.JdbcZoneRepository;
import com.sheshbazar.scheduler.BackgroundJobs;
import com.sheshbazar.service.AdminService;
import com.sheshbazar.service.AlertService;
import com.sheshbazar.service.AuthService;
import com.sheshbazar.service.CartService;
import com.sheshbazar.service.CatalogService;
import com.sheshbazar.service.CustomerAccountService;
import com.sheshbazar.service.DemoClockService;
import com.sheshbazar.service.AdminAlertService;
import com.sheshbazar.service.OrderMailer;
import com.sheshbazar.service.FavouriteService;
import com.sheshbazar.service.ReviewService;
import com.sheshbazar.service.BoxScheduleService;
import com.sheshbazar.service.PasswordResetService;
import com.sheshbazar.service.EarningsService;
import com.sheshbazar.service.DemoRestockService;
import com.sheshbazar.service.GeoService;
import com.sheshbazar.service.DiscountService;
import com.sheshbazar.service.ExpiryScanService;
import com.sheshbazar.service.ListingService;
import com.sheshbazar.service.LocationService;
import com.sheshbazar.service.MarketplaceService;
import com.sheshbazar.service.NotificationService;
import com.sheshbazar.service.OrderService;
import com.sheshbazar.service.OtpService;
import com.sheshbazar.service.ReportService;
import com.sheshbazar.service.SellerAdminService;
import com.sheshbazar.service.SellerDashboardService;
import com.sheshbazar.service.SellabilityChecker;
import com.sheshbazar.service.SettingsService;
import com.sheshbazar.service.AccountService;
import com.sheshbazar.service.ShopService;
import com.sheshbazar.service.StockReserver;
import com.sheshbazar.service.event.ExpiryAlertNotifier;
import com.sheshbazar.service.event.ExpiryEventPublisher;
import com.sheshbazar.service.event.ListingHider;
import com.sheshbazar.service.notification.BrevoEmailSender;
import com.sheshbazar.service.notification.EmailSender;
import com.sheshbazar.service.notification.GmailApiEmailSender;
import com.sheshbazar.service.notification.InAppNotifier;
import com.sheshbazar.service.notification.Notifier;
import com.sheshbazar.strategy.DiscountEngine;
import com.sheshbazar.util.ActionTokens;
import com.sheshbazar.util.DemoClock;
import com.sheshbazar.util.ThumbnailCache;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.servlet.ServletContext;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Composition root: builds the object graph once at startup and hands out dependencies
 * (manual dependency injection, no framework).
 */
public final class AppContext implements AutoCloseable {
    /** Signed-link action: a seller turns the weekly report e-mail off (id = shop id). */
    public static final String WEEKLY_REPORT_OFF = "weekly-report-off";
    public static final String ATTRIBUTE = AppContext.class.getName();
    private static final Logger LOG = Logger.getLogger(AppContext.class.getName());

    private final AppConfig config;
    private final HikariDataSource dataSource;
    private final DemoClock clock;
    private final NotificationRepository notifications;
    private final BackgroundJobs jobs;

    private final SettingsService settingsService;
    private final AuthService authService;
    private final OtpService otpService;
    private final AdminAlertService adminAlertService;
    private final com.sheshbazar.service.ProblemAlerts problemAlerts;
    private final JdbcSettingsRepository settingsRepository;
    private final OrderMailer orderMailer;
    private final EmailSender emailSender;
    private final FavouriteService favouriteService;
    private final com.sheshbazar.service.WeeklyReportService weeklyReportService;
    private final com.sheshbazar.service.PushService pushService;
    private final com.sheshbazar.service.ImpactService impactService;
    private final com.sheshbazar.service.ReferralService referralService;
    private final com.sheshbazar.service.DonationMailer donationMailer;
    private final com.sheshbazar.service.ShopMapService shopMapService;
    private final com.sheshbazar.service.DonationService donationService;
    private final com.sheshbazar.service.IssueService issueService;
    private final ReviewService reviewService;
    private final BoxScheduleService boxScheduleService;
    private final PasswordResetService passwordResetService;
    private final EarningsService earningsService;
    private final ThumbnailCache thumbnails = new ThumbnailCache(300);
    private final ActionTokens actionTokens;
    private final LocationService locationService;
    private final SellerAdminService sellerAdminService;
    private final ShopService shopService;
    private final AccountService accountService;
    private final CatalogService catalogService;
    private final com.sheshbazar.service.BarcodeService barcodeService;
    private final com.sheshbazar.service.ChangeRequestService changeRequestService;
    private final com.sheshbazar.service.OnboardingService onboardingService;
    private final com.sheshbazar.service.GrowthService growthService;
    private final ListingService listingService;
    private final DiscountService discountService;
    private final SellerDashboardService sellerDashboardService;
    private final MarketplaceService marketplaceService;
    private final CartService cartService;
    private final OrderService orderService;
    private final CustomerAccountService customerAccountService;
    private final ReportService reportService;
    private final AdminService adminService;
    private final NotificationService notificationService;
    private final DemoClockService demoClockService;
    private final GeoService geoService;

    public AppContext(AppConfig config) {
        this.config = config;
        this.dataSource = createDataSource(config);
        TransactionManager tx = new TransactionManager(dataSource);

        this.settingsRepository = new JdbcSettingsRepository(tx);
        this.settingsService = new SettingsService(settingsRepository);
        this.clock = new DemoClock(Clock.systemUTC(), initialClockOffset(settingsService));

        UserRepository users = new JdbcUserRepository(tx);
        ZoneRepository zones = new JdbcZoneRepository(tx);
        ShopRepository shops = new JdbcShopRepository(tx);
        ProductRepository products = new JdbcProductRepository(tx);
        BatchRepository batches = new JdbcBatchRepository(tx);
        ListingRepository listings = new JdbcListingRepository(tx);
        AuditLogRepository audit = new JdbcAuditLogRepository(tx);
        AlertLogRepository alertLog = new JdbcAlertLogRepository(tx);
        OrderRepository orders = new JdbcOrderRepository(tx);
        DiscountRuleRepository discountRules = new JdbcDiscountRuleRepository(tx);
        SavedLocationRepository savedLocations = new JdbcSavedLocationRepository(tx);
        this.notifications = new JdbcNotificationRepository(tx);

        this.pushService = new com.sheshbazar.service.PushService(
                new com.sheshbazar.repository.jdbc.JdbcPushRepository(tx), config.vapidSubject(), Clock.systemUTC());
        Notifier notifier = new com.sheshbazar.service.notification.PushingNotifier(
                new InAppNotifier(notifications, clock), pushService);

        // Observer pattern: subscribers react to expiry events from the scanner.
        ExpiryEventPublisher expiryEvents = new ExpiryEventPublisher();
        expiryEvents.subscribe(new ListingHider(listings));
        expiryEvents.subscribe(new ExpiryAlertNotifier(notifier));

        this.authService = new AuthService(users, shops, zones, notifier, tx, clock);
        EmailSender email = EmailSender.DISABLED;
        if (!config.gmailRefreshToken().isBlank() && !config.gmailClientId().isBlank()
                && !config.gmailClientSecret().isBlank() && !config.mailFrom().isBlank()) {
            // Real time, not the admin Demo Clock: access tokens expire on Google's clock.
            email = new GmailApiEmailSender(config.gmailClientId(), config.gmailClientSecret(),
                    config.gmailRefreshToken(), config.mailFrom(), config.mailFromName(), Clock.systemUTC());
            LOG.info("E-mail verification codes are sent through the Gmail API");
        } else if (!config.brevoApiKey().isBlank() && !config.mailFrom().isBlank()) {
            email = new BrevoEmailSender(config.brevoApiKey(), config.mailFrom(), config.mailFromName());
            LOG.info("E-mail verification codes are sent through Brevo");
        } else {
            LOG.info("No e-mail provider (GMAIL_* or BREVO_API_KEY, and MAIL_FROM): verification codes go to in-app notifications");
        }
        this.otpService = new OtpService(notifier, email, clock, config.devMode());
        this.adminAlertService = new AdminAlertService(email, config.adminNotifyEmail());
        this.problemAlerts = new com.sheshbazar.service.ProblemAlerts(email, config.adminNotifyEmail(), "SheshBazar", Clock.systemUTC());
        this.orderMailer = new OrderMailer(email);
        this.emailSender = email;
        this.passwordResetService = new PasswordResetService(users, email, notifier, Clock.systemUTC());
        this.actionTokens = new ActionTokens(ActionTokens.keyFrom(config.actionSecret()), Clock.systemUTC());
        this.locationService = new LocationService(zones, savedLocations);
        this.sellerAdminService = new SellerAdminService(users, shops, audit, notifier, tx, clock);
        this.shopService = new ShopService(users, shops, zones, new JdbcShopImageRepository(tx), notifier, tx, clock);
        this.accountService = new AccountService(users, notifier, tx, clock);
        this.catalogService = new CatalogService(products, batches, listings, new JdbcProductImageRepository(tx), shopService, tx, clock);
        this.barcodeService = new com.sheshbazar.service.BarcodeService(products, shopService, config.siteUrl());
        this.changeRequestService = new com.sheshbazar.service.ChangeRequestService(
                new com.sheshbazar.repository.jdbc.JdbcChangeRequestRepository(tx), shopService, accountService, shops, products, listings,
                users, audit, notifier, tx, clock);
        this.onboardingService = new com.sheshbazar.service.OnboardingService(
                new com.sheshbazar.repository.jdbc.JdbcOnboardingRepository(tx), shopService, clock);
        this.growthService = new com.sheshbazar.service.GrowthService(
                new com.sheshbazar.repository.jdbc.JdbcGrowthRepository(tx), clock);
        this.listingService = new ListingService(listings, batches, products, shopService, catalogService, settingsService, tx, clock);

        DiscountEngine engine = new DiscountEngine();
        this.discountService = new DiscountService(engine, listingService, listings, discountRules, tx, clock);
        this.sellerDashboardService = new SellerDashboardService(shopService, listings, batches, orders, discountRules,
                discountService, engine, clock);

        SellabilityChecker sellability = new SellabilityChecker(settingsService);
        ReviewRepository reviewRepository = new JdbcReviewRepository(tx);
        this.marketplaceService = new MarketplaceService(listings, shops, sellability, settingsService, clock, reviewRepository);
        this.cartService = new CartService(listings, sellability, clock);
        this.geoService = new GeoService(zones, marketplaceService, config.geocoderUrl(), config.geocoderUserAgent(),
                Clock.systemUTC());
        StockReserver stockReserver = new StockReserver(batches, listings);
        this.orderService = new OrderService(listings, orders, users, shopService, stockReserver,
                sellability, settingsService, notifier, tx, clock);
        this.referralService = new com.sheshbazar.service.ReferralService(
                new com.sheshbazar.repository.jdbc.JdbcReferralRepository(tx), shopService, audit, notifier, clock);
        orderService.setReferrals(referralService);
        this.customerAccountService = new CustomerAccountService(orderService, locationService);
        this.shopMapService = new com.sheshbazar.service.ShopMapService(config.mapTileUrl(), config.siteUrl());
        com.sheshbazar.repository.DonationRepository donations = new com.sheshbazar.repository.jdbc.JdbcDonationRepository(tx);
        this.donationMailer = new com.sheshbazar.service.DonationMailer(emailSender, (d, o) -> config.siteUrl() + "/donation?t="
                + actionTokens.create(com.sheshbazar.controller.DonationServlet.ACTION, o.id(),
                        com.sheshbazar.controller.DonationServlet.VALID_FOR) + "&lang=" + d.getLang());
        this.donationService = new com.sheshbazar.service.DonationService(donations, listingService, shopService,
                stockReserver, settingsService, audit, notifier, donationMailer, tx, clock);
        this.impactService = new com.sheshbazar.service.ImpactService(orders,
                new com.sheshbazar.service.ImpactService.JdbcShopCounter(tx), () -> donations.totals().items(), clock);
        this.reportService = new ReportService(listings, new JdbcReportRepository(tx), users, audit, settingsService,
                notifier, tx, clock);
        this.adminService = new AdminService(users, listings, orders, audit, notifier, tx, clock, orderService);
        this.boxScheduleService = new BoxScheduleService(new JdbcBoxScheduleRepository(tx), listingService, shopService, clock);
        this.reviewService = new ReviewService(reviewRepository, orderService, shopService, notifier, clock);
        this.issueService = new com.sheshbazar.service.IssueService(new com.sheshbazar.repository.jdbc.JdbcIssueRepository(tx),
                orderService, shopService, audit, notifier, emailSender, config.siteUrl(), clock);
        this.favouriteService = new FavouriteService(new JdbcFavouriteRepository(tx), shopService, notifier, emailSender, clock);
        String siteUrl = config.siteUrl();
        this.weeklyReportService = new com.sheshbazar.service.WeeklyReportService(
                new com.sheshbazar.repository.jdbc.JdbcWeeklyReportRepository(tx), emailSender, siteUrl,
                shopId -> siteUrl + "/unsubscribe?t=" + actionTokens.create(WEEKLY_REPORT_OFF, shopId,
                        java.time.Duration.ofDays(365)), clock);
        this.earningsService = new EarningsService(new JdbcEarningsRepository(tx), new JdbcCommissionPaymentRepository(tx),
                settingsService, shopService, audit, notifier, clock);

        AlertService alertService = new AlertService(alertLog, expiryEvents);
        ExpiryScanService expiryScan = new ExpiryScanService(batches, listings, alertService, expiryEvents, tx, clock);
        List<BackgroundJobs.NamedJob> jobList = new ArrayList<>(List.of(
                new BackgroundJobs.NamedJob("expiry-scan", expiryScan::scan),
                new BackgroundJobs.NamedJob("hold-release", orderService::releaseExpiredHolds),
                new BackgroundJobs.NamedJob("issue-deadlines", issueService::runIfDue),
                new BackgroundJobs.NamedJob("donation-release", donationService::runIfDue),
                new BackgroundJobs.NamedJob("pickup-reminders", orderService::sendPickupReminders),
                new BackgroundJobs.NamedJob("review-prompts", orderService::sendReviewPrompts),
                new BackgroundJobs.NamedJob("weekly-reports", weeklyReportService::runIfDue),
                new BackgroundJobs.NamedJob("daily-boxes", boxScheduleService::runIfDue),
                new BackgroundJobs.NamedJob("backup-watch", new com.sheshbazar.service.BackupWatch(
                        settingsRepository, problemAlerts::backupProblem, Clock.systemUTC())::runIfDue)));
        if (config.demoRestock()) {
            // Runs after the expiry scan, so deals that just ended are already marked EXPIRED.
            DemoRestockService demoRestock = new DemoRestockService(users, listings, products, listingService,
                    discountService, clock, Duration.ofMinutes(10));
            jobList.add(new BackgroundJobs.NamedJob("demo-restock", demoRestock::runIfDue));
            LOG.info("Demo restock is ON (APP_DEMO_RESTOCK=true): ended demo deals are listed again");
        }
        this.jobs = new BackgroundJobs(jobList);
        jobs.onFailure(problemAlerts::jobFailed);
        this.notificationService = new NotificationService(notifications);
        this.demoClockService = new DemoClockService(clock, settingsService, listingService, audit, jobs::runNow);
    }

    private static Duration initialClockOffset(SettingsService settings) {
        try {
            return settings.clockOffset();
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Database not reachable at startup; demo clock offset starts at zero", e);
            return Duration.ZERO;
        }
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
        // Never wait forever on the network: without these a query on a half-dead connection (cloud database or
        // proxy dropped it silently) blocks its thread for good, and once every thread is stuck the site stops
        // answering while the process still looks alive.
        hc.addDataSourceProperty("connectTimeout", "10000");
        hc.addDataSourceProperty("socketTimeout", "60000");
        hc.addDataSourceProperty("tcpKeepAlive", "true");
        hc.setConnectionTimeout(Duration.ofSeconds(15).toMillis());
        // Do not fail fast so the container can start before MySQL is ready (Docker).
        hc.setInitializationFailTimeout(-1);
        // Retire connections well before cloud databases / proxies drop idle ones (e.g. TiDB Cloud, ~30 min)
        // and ping idle connections so a pooled connection is never silently dead after a quiet period.
        hc.setMaxLifetime(Duration.ofMinutes(10).toMillis());
        hc.setKeepaliveTime(Duration.ofMinutes(2).toMillis());
        return new HikariDataSource(hc);
    }

    /** True when the database answers a trivial check within a few seconds (for the /healthz endpoint). */
    public boolean databaseHealthy() {
        try (java.sql.Connection c = dataSource.getConnection()) {
            return c.isValid(5);
        } catch (java.sql.SQLException e) {
            return false;
        }
    }

    public static AppContext get(ServletContext servletContext) {
        return (AppContext) servletContext.getAttribute(ATTRIBUTE);
    }

    /** Starts background work after the context is published. */
    public void start() {
        problemAlerts.started(settingsRepository);
        pushService.init(settingsRepository, config.vapidPublicKey(), config.vapidPrivateKey());
        jobs.start(config.scannerIntervalSeconds());
    }

    public com.sheshbazar.service.ProblemAlerts problemAlerts() {
        return problemAlerts;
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

    public BackgroundJobs jobs() {
        return jobs;
    }

    public NotificationRepository notifications() {
        return notifications;
    }

    public NotificationService notificationService() {
        return notificationService;
    }

    public GeoService geoService() {
        return geoService;
    }

    public DemoClockService demoClockService() {
        return demoClockService;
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

    public AdminAlertService adminAlertService() {
        return adminAlertService;
    }

    /** Where sellers contact the platform (e.g. to settle commission): the admin alert address. */
    public String supportEmail() {
        return config.adminNotifyEmail();
    }

    public BoxScheduleService boxScheduleService() {
        return boxScheduleService;
    }

    public com.sheshbazar.service.DonationService donationService() {
        return donationService;
    }

    public com.sheshbazar.service.ShopMapService shopMapService() {
        return shopMapService;
    }

    public com.sheshbazar.service.DonationMailer donationMailer() {
        return donationMailer;
    }

    public com.sheshbazar.service.IssueService issueService() {
        return issueService;
    }

    public ReviewService reviewService() {
        return reviewService;
    }

    public com.sheshbazar.service.ReferralService referralService() {
        return referralService;
    }

    public com.sheshbazar.service.ImpactService impactService() {
        return impactService;
    }

    public com.sheshbazar.service.PushService pushService() {
        return pushService;
    }

    public FavouriteService favouriteService() {
        return favouriteService;
    }

    public com.sheshbazar.service.WeeklyReportService weeklyReportService() {
        return weeklyReportService;
    }

    public OrderMailer orderMailer() {
        return orderMailer;
    }

    public PasswordResetService passwordResetService() {
        return passwordResetService;
    }

    public EarningsService earningsService() {
        return earningsService;
    }

    public ThumbnailCache thumbnails() {
        return thumbnails;
    }

    public ActionTokens actionTokens() {
        return actionTokens;
    }

    public LocationService locationService() {
        return locationService;
    }

    public SellerAdminService sellerAdminService() {
        return sellerAdminService;
    }

    public AccountService accountService() {
        return accountService;
    }

    public ShopService shopService() {
        return shopService;
    }

    public com.sheshbazar.service.BarcodeService barcodeService() {
        return barcodeService;
    }

    public CatalogService catalogService() {
        return catalogService;
    }

    public com.sheshbazar.service.GrowthService growthService() {
        return growthService;
    }

    public com.sheshbazar.service.OnboardingService onboardingService() {
        return onboardingService;
    }

    public com.sheshbazar.service.ChangeRequestService changeRequestService() {
        return changeRequestService;
    }

    public ListingService listingService() {
        return listingService;
    }

    public DiscountService discountService() {
        return discountService;
    }

    public SellerDashboardService sellerDashboardService() {
        return sellerDashboardService;
    }

    public MarketplaceService marketplaceService() {
        return marketplaceService;
    }

    public CartService cartService() {
        return cartService;
    }

    public OrderService orderService() {
        return orderService;
    }

    public CustomerAccountService customerAccountService() {
        return customerAccountService;
    }

    public ReportService reportService() {
        return reportService;
    }

    public AdminService adminService() {
        return adminService;
    }

    @Override
    public void close() {
        jobs.close();
        problemAlerts.stopped(settingsRepository);
        problemAlerts.close();
        pushService.close();
        dataSource.close();
    }
}
