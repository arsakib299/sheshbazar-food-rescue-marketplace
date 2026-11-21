package com.sheshbazar.controller;

import com.sheshbazar.service.GeoService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * Small read-only JSON API for the location map: /api/geo/suggest, /api/geo/search, /api/geo/reverse and /api/geo/nearby.
 * Public (guests choose a location too); input is validated and the geocoder is throttled in {@link GeoService}.
 */
@WebServlet("/api/geo/*")
public class GeoApiServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        String lang = GeoService.normaliseLang(session == null ? null : (String) session.getAttribute("lang"));
        String op = req.getPathInfo() == null ? "" : req.getPathInfo();
        String json;
        try {
            json = switch (op) {
                case "/suggest" -> app().geoService().suggest(req.getParameter("q"), lang);
                case "/search" -> app().geoService().search(req.getParameter("q"), lang);
                case "/reverse" -> app().geoService().reverse(coordinate(req, "lat"), coordinate(req, "lon"), lang);
                case "/nearby" -> app().geoService().nearby(coordinate(req, "lat"), coordinate(req, "lon"), lang);
                default -> null;
            };
        } catch (IllegalArgumentException e) {
            sendJson(resp, HttpServletResponse.SC_BAD_REQUEST, "{\"error\":\"bad-request\"}");
            return;
        }
        if (json == null) {
            sendJson(resp, HttpServletResponse.SC_NOT_FOUND, "{\"error\":\"not-found\"}");
            return;
        }
        sendJson(resp, HttpServletResponse.SC_OK, json);
    }

    /** Parses a coordinate; GeoPoint validates the range. */
    private static double coordinate(HttpServletRequest req, String name) {
        String v = req.getParameter(name);
        if (v == null) {
            throw new IllegalArgumentException(name);
        }
        double d = Double.parseDouble(v.trim());
        if (Double.isNaN(d) || Double.isInfinite(d)) {
            throw new IllegalArgumentException(name);
        }
        return d;
    }

    private static void sendJson(HttpServletResponse resp, int status, String json) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.getWriter().write(json);
    }
}
