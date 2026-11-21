package com.sheshbazar.controller;

import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.LocationContext;
import com.sheshbazar.model.LocationLabel;
import com.sheshbazar.model.SessionUser;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Choose where to browse: a zone (main path), a point on the map, browser GPS, or a saved place. Works for guests too. */
@WebServlet("/location")
public class LocationServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser user = currentUser(req);
        req.setAttribute("zones", app().locationService().zones());
        req.setAttribute("popular", app().locationService().popularZones());
        if (user != null && user.isCustomer()) {
            req.setAttribute("saved", app().locationService().savedLocations(user.getId()));
        }
        req.setAttribute("back", safeNext(req.getParameter("back"), "/home"));
        render(req, resp, "customer/location");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String back = safeNext(req.getParameter("back"), "/home");
        String mode = req.getParameter("mode");
        try {
            LocationContext loc;
            switch (mode == null ? "" : mode) {
                case "gps" -> loc = app().locationService().fromGps(req.getParameter("lat"), req.getParameter("lon"));
                case "map" -> loc = app().locationService().fromMap(req.getParameter("lat"), req.getParameter("lon"),
                        req.getParameter("label"));
                case "saved" -> {
                    SessionUser user = currentUser(req);
                    LocationLabel label = enumParam(req, "label", LocationLabel.class);
                    if (user == null || label == null) {
                        throw new BusinessException("error.notFound");
                    }
                    loc = app().locationService().fromSaved(user.getId(), label);
                }
                case "clear" -> loc = null;
                default -> loc = app().locationService().fromZone(requiredId(req, "zoneId"));
            }
            if (loc == null) {
                req.getSession().removeAttribute(LOCATION);
            } else {
                req.getSession().setAttribute(LOCATION, loc);
                flash(req, "success", "flash.locationSet", loc.displayName((String) req.getSession().getAttribute("lang")));
            }
        } catch (ValidationException e) {
            // No form fields to highlight here, so show the specific reason (e.g. unreadable GPS position).
            flash(req, "danger", e.getFieldErrors().values().iterator().next());
        } catch (BusinessException e) {
            flash(req, "danger", e.getMessageKey(), e.getArgs());
        }
        redirect(req, resp, back);
    }
}
