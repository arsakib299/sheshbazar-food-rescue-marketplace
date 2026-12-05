package com.sheshbazar.filter;

import com.sheshbazar.config.AppContext;
import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.model.Cart;
import com.sheshbazar.model.LocationContext;
import com.sheshbazar.model.SessionUser;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.jsp.jstl.core.Config;

import java.io.IOException;
import java.time.Instant;
import java.util.Locale;

/**
 * Prepares request attributes every view needs: language (en/bn) for JSTL fmt, low-data mode,
 * the application "now" from the demo clock, the pending flash message and badge counts.
 */
public class ViewContextFilter extends HttpFilter {
    public static final String LANG = "lang";
    public static final String CART = "cart";
    private static final Locale BANGLA = Locale.forLanguageTag("bn-BD");

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        String path = req.getRequestURI().substring(req.getContextPath().length());
        if (path.startsWith("/assets/") || path.equals("/healthz")) {
            chain.doFilter(req, resp);
            return;
        }
        HttpSession session = req.getSession();
        String requested = req.getParameter("lang");
        if ("bn".equals(requested) || "en".equals(requested)) {
            session.setAttribute(LANG, requested);
        }
        String lang = session.getAttribute(LANG) instanceof String s ? s : "en";
        Config.set(req, Config.FMT_LOCALE, "bn".equals(lang) ? BANGLA : Locale.ENGLISH);
        req.setAttribute(LANG, lang);
        req.setAttribute("currentPath", req.getRequestURI());
        req.setAttribute("langQuery", queryWithoutLang(req.getQueryString()));
        req.setAttribute("lowData", isLowData(req));

        AppContext app = AppContext.get(req.getServletContext());
        Instant now = app.clock().instant();
        req.setAttribute("now", now);
        req.setAttribute("nowMillis", now.toEpochMilli());
        req.setAttribute("devMode", app.config().devMode());
        req.setAttribute("clockShifted", !app.demoClock().getOffset().isZero());

        Object flash = session.getAttribute(BaseServlet.FLASH);
        if (flash != null) {
            req.setAttribute(BaseServlet.FLASH, flash);
            session.removeAttribute(BaseServlet.FLASH);
        }
        if (session.getAttribute(BaseServlet.SESSION_USER) instanceof SessionUser user) {
            req.setAttribute("me", user);
            try {
                req.setAttribute("unreadCount", app.notifications().countUnread(user.getId()));
            } catch (RuntimeException e) {
                // A badge count must never break the page (e.g. while the database restarts).
                req.setAttribute("unreadCount", 0);
            }
        }
        if (session.getAttribute(BaseServlet.LOCATION) instanceof LocationContext loc) {
            req.setAttribute("loc", loc);
        }
        if (session.getAttribute(CART) instanceof Cart cart) {
            req.setAttribute("cartCount", cart.getCount());
        }
        chain.doFilter(req, resp);
    }

    /** Current query string minus any "lang" parameter, ending with '&' when non-empty (for the language switch). */
    static String queryWithoutLang(String query) {
        if (query == null || query.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (String part : query.split("&")) {
            if (!part.isEmpty() && !part.startsWith("lang=")) {
                sb.append(part).append('&');
            }
        }
        return sb.toString();
    }

    private static boolean isLowData(HttpServletRequest req) {
        if (req.getCookies() == null) {
            return false;
        }
        for (Cookie c : req.getCookies()) {
            if ("lowData".equals(c.getName()) && "1".equals(c.getValue())) {
                return true;
            }
        }
        return false;
    }
}
