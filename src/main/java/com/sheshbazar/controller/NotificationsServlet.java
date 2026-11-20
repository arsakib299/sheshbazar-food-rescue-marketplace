package com.sheshbazar.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** In-app notification centre for every role. */
@WebServlet("/account/notifications")
public class NotificationsServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("notifications", app().notificationService().recent(currentUser(req).getId()));
        render(req, resp, "account/notifications");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        app().notificationService().markAllRead(currentUser(req).getId());
        redirect(req, resp, "/account/notifications");
    }
}
