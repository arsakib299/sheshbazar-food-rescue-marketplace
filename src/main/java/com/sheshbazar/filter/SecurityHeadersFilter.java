package com.sheshbazar.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** UTF-8 everywhere plus defensive HTTP headers (CSP, clickjacking and MIME-sniffing protection). */
public class SecurityHeadersFilter extends HttpFilter {
    /*
     * Only the exact CDN files the pages load (page.tag). Allowing the whole of cdn.jsdelivr.net would let any
     * injected <script> tag load any npm package from it and bypass the policy.
     */
    static final String BOOTSTRAP = "https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/";
    static final String ICONS = "https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/";
    static final String LEAFLET = "https://cdn.jsdelivr.net/npm/leaflet@1.9.4/";
    static final String SCRIPTS = BOOTSTRAP + "dist/js/bootstrap.bundle.min.js " + LEAFLET + "dist/leaflet.js";

    private String csp;

    /** The image source for map tiles comes from the configured tile provider (MAP_TILE_URL). */
    @Override
    public void init() {
        csp = policy(new com.sheshbazar.config.AppConfig().mapTileCspSource());
    }

    static String policy(String tileSource) {
        return String.join("; ",
            "default-src 'self'",
            "script-src 'self' " + SCRIPTS,
            "style-src 'self' " + BOOTSTRAP + " " + ICONS + " " + LEAFLET + " https://fonts.googleapis.com",
            "font-src 'self' https://fonts.gstatic.com " + ICONS,
            "img-src 'self' data: " + tileSource,
            "connect-src 'self'",
            "form-action 'self'",
            "frame-ancestors 'none'",
            "base-uri 'self'",
            "object-src 'none'");
    }

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        req.setCharacterEncoding("UTF-8");
        resp.setCharacterEncoding("UTF-8");
        resp.setHeader("Content-Security-Policy", csp);
        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.setHeader("X-Frame-Options", "DENY");
        resp.setHeader("Referrer-Policy", "same-origin");
        if (req.isSecure()) {
            // Browsers then always use https for this site, even when someone types http:// or follows an old link.
            resp.setHeader("Strict-Transport-Security", "max-age=31536000");
        }
        String path = req.getRequestURI().substring(req.getContextPath().length());
        if (!path.startsWith("/assets/")) {
            resp.setHeader("Cache-Control", "no-store");
        } else if (req.getParameter("v") != null) {
            // Pages link CSS/JS as ?v=<build>, so a new release gets a new URL: browsers may keep these a year.
            resp.setHeader("Cache-Control", "public, max-age=31536000, immutable");
        } else {
            resp.setHeader("Cache-Control", "public, max-age=86400");
        }
        chain.doFilter(req, resp);
    }
}
