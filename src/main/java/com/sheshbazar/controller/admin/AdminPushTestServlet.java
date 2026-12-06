package com.sheshbazar.controller.admin;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.model.User;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Admin dashboard "Test notifications": sends a test notification to one account (by e-mail or mobile) and says
 * how many of its phones or browsers will get it as a push notification.
 */
@WebServlet("/admin/push-test")
public class AdminPushTestServlet extends BaseServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long adminId = currentUser(req).getId();
        try {
            User u = app().adminService().sendTestNotification(adminId, req.getParameter("login"));
            long devices = app().pushService().isEnabled() ? app().pushService().deviceCount(u.getId()) : 0;
            if (devices > 0) {
                flash(req, "success", "adminPush.sent", u.getEmail(), devices);
            } else {
                flash(req, "warning", "adminPush.inAppOnly", u.getEmail());
            }
        } catch (BusinessException e) {
            flash(req, "danger", e.getMessageKey(), e.getArgs());
        }
        redirect(req, resp, "/admin/dashboard#push-test");
    }
}
