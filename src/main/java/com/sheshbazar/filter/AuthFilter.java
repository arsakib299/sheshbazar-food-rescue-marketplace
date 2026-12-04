package com.sheshbazar.filter;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.model.Role;
import com.sheshbazar.model.SessionUser;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Role-based access control by URL prefix. Guests are sent to the right login page. */
public class AuthFilter extends HttpFilter {

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        String path = req.getRequestURI().substring(req.getContextPath().length());
        Role required = requiredRole(path);
        boolean loginOnly = path.startsWith("/account/") || path.equals("/verify-email") || path.equals("/verify-mobile");
        if (required == null && !loginOnly) {
            chain.doFilter(req, resp);
            return;
        }
        HttpSession session = req.getSession(false);
        SessionUser user = session == null ? null : (SessionUser) session.getAttribute(BaseServlet.SESSION_USER);
        if (user == null) {
            String login = required == Role.ADMIN ? "/admin-login" : "/login";
            String next = "GET".equals(req.getMethod()) ? path + (req.getQueryString() == null ? "" : "?" + req.getQueryString()) : "";
            resp.sendRedirect(req.getContextPath() + login
                    + (next.isEmpty() ? "" : "?next=" + URLEncoder.encode(next, StandardCharsets.UTF_8)));
            return;
        }
        if (required != null && user.getRole() != required) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        chain.doFilter(req, resp);
    }

    static Role requiredRole(String path) {
        if (path.startsWith("/admin/")) {
            return Role.ADMIN;
        }
        if (path.startsWith("/seller/")) {
            return Role.SELLER;
        }
        if (path.startsWith("/customer/") || path.equals("/checkout")) {
            return Role.CUSTOMER;
        }
        return null;
    }
}
