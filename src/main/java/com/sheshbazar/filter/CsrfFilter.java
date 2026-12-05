package com.sheshbazar.filter;

import com.sheshbazar.util.SecureCodes;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Synchronizer-token CSRF protection: every POST must echo the session token in the "_csrf" field. */
public class CsrfFilter extends HttpFilter {
    public static final String TOKEN = "csrfToken";
    public static final String PARAM = "_csrf";

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        if ("/healthz".equals(req.getRequestURI().substring(req.getContextPath().length()))) {
            chain.doFilter(req, resp); // the host's health check polls every few seconds; no session for it
            return;
        }
        HttpSession session = req.getSession();
        String token = (String) session.getAttribute(TOKEN);
        if (token == null) {
            token = SecureCodes.token(32);
            session.setAttribute(TOKEN, token);
        }
        if ("POST".equalsIgnoreCase(req.getMethod())) {
            String sent = req.getParameter(PARAM);
            if (sent == null || !MessageDigest.isEqual(token.getBytes(StandardCharsets.UTF_8),
                    sent.getBytes(StandardCharsets.UTF_8))) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
        }
        chain.doFilter(req, resp);
    }

    /** Called after login: a fresh token for the fresh session id. */
    public static void rotate(HttpSession session) {
        session.setAttribute(TOKEN, SecureCodes.token(32));
    }
}
