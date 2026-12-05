package com.sheshbazar.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Health check for the host (Render "Health Check Path" = /healthz): 200 when the app and its database answer,
 * 503 otherwise, so a stuck instance is restarted instead of serving errors for hours. Plain text, no session.
 */
@WebServlet("/healthz")
public class HealthServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        boolean ok = app().databaseHealthy();
        resp.setStatus(ok ? HttpServletResponse.SC_OK : HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        resp.setHeader("Cache-Control", "no-store");
        resp.setContentType("text/plain;charset=UTF-8");
        resp.getWriter().write(ok ? "ok" : "database unavailable");
    }
}
