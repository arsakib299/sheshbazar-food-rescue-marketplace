package com.sheshbazar.controller;

import com.sheshbazar.model.SessionUser;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * Logout invalidates the whole session (POST only, CSRF-protected). Admins return to the admin login,
 * customers and sellers to the "How would you like to continue?" page. Pages are served with
 * Cache-Control: no-store, so the browser's Back button cannot show protected pages afterwards.
 */
@WebServlet("/logout")
public class LogoutServlet extends BaseServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser user = currentUser(req);
        HttpSession session = req.getSession(false);
        String lang = session == null ? null : (String) session.getAttribute("lang");
        if (session != null) {
            session.invalidate();
        }
        if (lang != null) {
            req.getSession().setAttribute("lang", lang);
        }
        flash(req, "success", "flash.loggedOut");
        redirect(req, resp, user != null && user.isAdmin() ? "/admin-login" : "/");
    }
}
