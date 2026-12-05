package com.sheshbazar.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * The browser registers or removes this device for push notifications (called from app.js; logged-in users only,
 * CSRF-protected like every POST). Answers 204 when done, 400 when the subscription is not acceptable.
 */
@WebServlet("/account/push")
public class PushServlet extends BaseServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        var me = currentUser(req);
        if (me == null) {
            resp.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }
        String endpoint = req.getParameter("endpoint");
        boolean ok = true;
        if ("unsubscribe".equals(req.getParameter("action"))) {
            app().pushService().unsubscribe(me.getId(), endpoint);
        } else {
            Object lang = req.getAttribute("lang");
            ok = app().pushService().subscribe(me.getId(), endpoint, req.getParameter("p256dh"), req.getParameter("auth"),
                    lang == null ? "en" : lang.toString());
        }
        resp.setHeader("Cache-Control", "no-store");
        resp.setStatus(ok ? HttpServletResponse.SC_NO_CONTENT : HttpServletResponse.SC_BAD_REQUEST);
    }
}
