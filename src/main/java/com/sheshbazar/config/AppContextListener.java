package com.sheshbazar.config;

import com.mysql.cj.jdbc.AbandonedConnectionCleanupThread;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.SessionCookieConfig;
import jakarta.servlet.annotation.WebListener;

import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Collections;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Starts and stops the application: object graph, session cookie hardening and background jobs. */
@WebListener
public class AppContextListener implements ServletContextListener {
    private static final Logger LOG = Logger.getLogger(AppContextListener.class.getName());

    @Override
    public void contextInitialized(ServletContextEvent event) {
        ServletContext sc = event.getServletContext();
        AppConfig config = new AppConfig();
        SessionCookieConfig cookie = sc.getSessionCookieConfig();
        cookie.setHttpOnly(true);
        cookie.setSecure(config.secureCookies());
        cookie.setName("SBSESSION");

        AppContext ctx = new AppContext(config);
        sc.setAttribute(AppContext.ATTRIBUTE, ctx);
        // Cache-busting token for CSS/JS links: changes on every deployment.
        sc.setAttribute("assetVersion", Long.toString(System.currentTimeMillis(), 36));
        // Map tile provider for the Leaflet maps (read by page.tag, used by assets/js/map-tiles.js).
        sc.setAttribute("mapTileUrl", config.mapTileUrl());
        sc.setAttribute("mapTileSubdomains", config.mapTileSubdomains());
        sc.setAttribute("mapTileAttribution", config.mapTileAttribution());
        sc.setAttribute("mapTileMaxZoom", config.mapTileMaxZoom());
        ctx.start();
        // Web Push application server key for the "notifications on this device" card (appCard.tag).
        sc.setAttribute("pushPublicKey", ctx.pushService().publicKey());
        LOG.info("SheshBazar started (devMode=" + config.devMode() + ")");
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        AppContext ctx = AppContext.get(event.getServletContext());
        if (ctx != null) {
            ctx.close();
        }
        // Avoid classloader leaks on redeploy.
        for (Driver driver : Collections.list(DriverManager.getDrivers())) {
            if (driver.getClass().getClassLoader() == getClass().getClassLoader()) {
                try {
                    DriverManager.deregisterDriver(driver);
                } catch (SQLException e) {
                    LOG.log(Level.WARNING, "Could not deregister JDBC driver", e);
                }
            }
        }
        AbandonedConnectionCleanupThread.checkedShutdown();
    }
}
