package com.sheshbazar.controller;

import com.sheshbazar.model.NotificationFilter;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** In-app notification centre for every role: filter tabs, mark one or all as read. */
@WebServlet("/account/notifications")
public class NotificationsServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        NotificationFilter filter = NotificationFilter.parse(req.getParameter("filter"));
        req.setAttribute("filter", filter);
        req.setAttribute("filters", NotificationFilter.forRole(currentUser(req).getRole()));
        req.setAttribute("notifications", app().notificationService().recent(currentUser(req).getId(), filter));
        render(req, resp, "account/notifications");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long userId = currentUser(req).getId();
        NotificationFilter filter = NotificationFilter.parse(req.getParameter("filter"));
        String back = "/account/notifications" + (filter == NotificationFilter.ALL ? "" : "?filter=" + filter.name());
        String action = req.getParameter("action");
        if ("read".equals(action) || "open".equals(action)) {
            try {
                app().notificationService().markRead(userId, Long.parseLong(req.getParameter("id")));
            } catch (NumberFormatException ignored) {
                // tampered id: nothing to mark
            }
            // "open" continues to the notification's own page (internal paths only).
            redirect(req, resp, "open".equals(action) ? safeNext(req.getParameter("next"), back) : back);
            return;
        }
        app().notificationService().markAllRead(userId);
        redirect(req, resp, back);
    }
}
