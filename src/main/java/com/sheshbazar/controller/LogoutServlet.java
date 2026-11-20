package com.sheshbazar.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/** Logout invalidates the whole session (POST only, CSRF-protected). */
@WebServlet("/logout")
public class LogoutServlet extends BaseServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        String lang = session == null ? null : (String) session.getAttribute("lang");
        if (session != null) {
            session.invalidate();
        }
        if (lang != null) {
            req.getSession().setAttribute("lang", lang);
        }
        flash(req, "success", "flash.loggedOut");
        redirect(req, resp, "/");
    }
}
