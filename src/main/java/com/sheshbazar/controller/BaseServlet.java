package com.sheshbazar.controller;

import com.sheshbazar.config.AppContext;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.NotFoundException;
import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.filter.CsrfFilter;
import com.sheshbazar.filter.ViewContextFilter;
import com.sheshbazar.model.Cart;
import com.sheshbazar.model.GeoPoint;
import com.sheshbazar.model.LocationContext;
import com.sheshbazar.model.SessionUser;
import com.sheshbazar.util.ImageProcessor;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Abstract base controller (Inheritance): shared helpers for rendering, redirects, flash messages
 * and turning business exceptions into friendly responses. Controllers contain no SQL and no business rules.
 */
public abstract class BaseServlet extends HttpServlet {
    public static final String SESSION_USER = "sessionUser";
    public static final String FLASH = "flash";
    public static final String LOCATION = "location";

    protected AppContext app() {
        return AppContext.get(getServletContext());
    }

    /** Template method: unknown ids become a friendly 404 page instead of a stack trace. */
    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            super.service(req, resp);
        } catch (NotFoundException e) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    protected SessionUser currentUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return session == null ? null : (SessionUser) session.getAttribute(SESSION_USER);
    }

    /** Session fixation protection: new session id on login, fresh CSRF token, then store the principal. */
    /** Session key of the invite code from an /r/CODE link, kept until the visitor opens an account. */
    public static final String INVITE_CODE = "inviteCode";

    /** On the sign-up pages: who invited this visitor (request attribute "invitedBy"), if anyone. */
    protected void exposeInvite(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session != null && session.getAttribute(INVITE_CODE) instanceof String code) {
            app().referralService().referrer(code).ifPresent(r -> req.setAttribute("invitedBy", r));
        }
    }

    /** After an account is opened: remember who invited it, then forget the code. */
    protected void recordInvite(HttpServletRequest req, long newUserId) {
        HttpSession session = req.getSession(false);
        if (session != null && session.getAttribute(INVITE_CODE) instanceof String code) {
            app().referralService().recordSignup(newUserId, code);
            session.removeAttribute(INVITE_CODE);
        }
    }

    protected void startSession(HttpServletRequest req, SessionUser user) {
        req.getSession();
        req.changeSessionId();
        HttpSession session = req.getSession();
        session.setAttribute(SESSION_USER, user);
        if (user.isAdmin()) {
            session.setMaxInactiveInterval(30 * 60); // an admin left signed in is riskier; everyone else has 60 minutes
        }
        CsrfFilter.rotate(session);
    }

    /**
     * Login and register pages are for guests only: a logged-in user is sent to the home page of the role
     * stored in their server-side session. Returns true if a redirect was sent.
     */
    protected boolean redirectIfLoggedIn(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser user = currentUser(req);
        if (user == null) {
            return false;
        }
        flash(req, "info", "flash.alreadyLoggedIn");
        redirect(req, resp, user.getHomePath());
        return true;
    }

    /** Only same-site relative paths are accepted as a post-login target (no open redirects). */
    protected static String safeNext(String next, String fallback) {
        if (next == null || !next.startsWith("/") || next.startsWith("//") || next.contains("\\")) {
            return fallback;
        }
        return next;
    }

    /** The customer's browsing location from the session (may be null). */
    protected LocationContext location(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return session == null ? null : (LocationContext) session.getAttribute(LOCATION);
    }

    protected GeoPoint origin(HttpServletRequest req) {
        LocationContext loc = location(req);
        return loc == null ? null : loc.point();
    }

    /** The session cart, created on first use. */
    protected Cart cart(HttpServletRequest req) {
        HttpSession session = req.getSession();
        Cart cart = (Cart) session.getAttribute(ViewContextFilter.CART);
        if (cart == null) {
            cart = new Cart();
            session.setAttribute(ViewContextFilter.CART, cart);
        }
        return cart;
    }

    protected void render(HttpServletRequest req, HttpServletResponse resp, String view)
            throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/jsp/" + view + ".jsp").forward(req, resp);
    }

    protected void redirect(HttpServletRequest req, HttpServletResponse resp, String path) throws IOException {
        resp.sendRedirect(req.getContextPath() + path);
    }

    protected void flash(HttpServletRequest req, String type, String key, Object... args) {
        req.getSession().setAttribute(FLASH, Flash.of(type, key, args));
    }

    /** Absolute address of the site (https on Render, via RemoteIpValve), for links in e-mails. */
    protected static String siteBase(HttpServletRequest req) {
        int port = req.getServerPort();
        return req.getScheme() + "://" + req.getServerName() + (port == 80 || port == 443 ? "" : ":" + port)
                + req.getContextPath();
    }

    /** The reader's language for e-mails: Bangla when the site is shown in Bangla, otherwise English. */
    protected static java.util.Locale mailLocale(HttpServletRequest req) {
        Object lang = req.getSession().getAttribute(com.sheshbazar.filter.ViewContextFilter.LANG);
        return "bn".equals(lang) ? java.util.Locale.forLanguageTag("bn") : java.util.Locale.ENGLISH;
    }

    /** A seller listed a new deal: tell the customers who saved the shop (in the background). */
    protected void alertFollowers(HttpServletRequest req, long sellerId, long listingId, String dealTitle) {
        var shop = app().shopService().shopOf(sellerId);
        String base = siteBase(req);
        app().favouriteService().newDeal(shop.getId(), shop.getName(), dealTitle, "/listing?id=" + listingId, base,
                customerId -> base + "/unsubscribe?t=" + app().actionTokens().create(
                        UnsubscribeServlet.ACTION, customerId, UnsubscribeServlet.VALID_FOR));
    }

    /** Re-shows a form with inline errors and the values the user typed. */
    protected void renderInvalid(HttpServletRequest req, HttpServletResponse resp, String view, ValidationException e,
                                 Map<String, String> values) throws ServletException, IOException {
        req.setAttribute("errors", e.getFieldErrors());
        req.setAttribute("form", values);
        req.setAttribute(FLASH, Flash.of("danger", "error.validation"));
        resp.setStatus(422);
        render(req, resp, view);
    }

    /** Shows a business error as a flash message and redirects back. */
    protected void failAndRedirect(HttpServletRequest req, HttpServletResponse resp, BusinessException e, String path)
            throws IOException {
        flash(req, "danger", e.getMessageKey(), e.getArgs());
        redirect(req, resp, path);
    }

    /**
     * Reads the "photo" part of a multipart form, refusing files over the allowed size before reading them.
     * Returns null when no file was chosen and the photo is optional. The servlet needs {@code @MultipartConfig}.
     */
    protected static byte[] uploadedPhoto(HttpServletRequest req, boolean required) throws IOException, ServletException {
        String type = req.getContentType();
        Part part = type != null && type.startsWith("multipart/") ? req.getPart("photo") : null;
        if (part == null || part.getSize() == 0) {
            if (required) {
                throw new BusinessException("error.image.missing");
            }
            return null;
        }
        try {
            if (part.getSize() > ImageProcessor.MAX_UPLOAD_BYTES) {
                throw new BusinessException("error.image.tooLarge", ImageProcessor.MAX_UPLOAD_BYTES / (1024 * 1024));
            }
            try (InputStream in = part.getInputStream()) {
                return in.readNBytes(ImageProcessor.MAX_UPLOAD_BYTES + 1);
            }
        } finally {
            part.delete();
        }
    }

    protected Map<String, String> form(HttpServletRequest req, String... names) {
        Map<String, String> values = new HashMap<>();
        for (String name : names) {
            String v = req.getParameter(name);
            values.put(name, v == null ? "" : v);
        }
        return values;
    }

    /**
     * The ticked dietary-tag boxes (name="diet") as one comma-separated value for the form map, plus anything still in
     * the "add your own" box (name="dietOther"): it counts even if the seller saved without pressing Add.
     */
    protected String dietParam(HttpServletRequest req) {
        java.util.List<String> values = new java.util.ArrayList<>();
        String[] ticked = req.getParameterValues("diet");
        if (ticked != null) {
            for (String t : ticked) {
                values.add(t.replace(',', ' '));
            }
        }
        String other = req.getParameter("dietOther");
        if (other != null) {
            for (String part : other.split("[,;\n\u060C]")) {
                if (!part.isBlank()) {
                    values.add(com.sheshbazar.model.DietaryTags.OWN + part.trim());
                }
            }
        }
        return String.join(",", values);
    }

    protected Optional<Long> optionalLong(HttpServletRequest req, String name) {
        String v = req.getParameter(name);
        if (v == null || v.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(Long.parseLong(v.trim()));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    /** Required numeric id; malformed or missing ids are treated as "not found". */
    protected long requiredId(HttpServletRequest req, String name) {
        return optionalLong(req, name).orElseThrow(NotFoundException::new);
    }

    protected int intParam(HttpServletRequest req, String name, int fallback) {
        try {
            return Integer.parseInt(req.getParameter(name).trim());
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    protected <E extends Enum<E>> E enumParam(HttpServletRequest req, String name, Class<E> type) {
        String v = req.getParameter(name);
        if (v == null || v.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(type, v.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
