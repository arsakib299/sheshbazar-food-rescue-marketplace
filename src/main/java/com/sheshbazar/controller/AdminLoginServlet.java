package com.sheshbazar.controller;

import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.model.Role;
import com.sheshbazar.model.SessionUser;
import com.sheshbazar.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.EnumSet;

/** Separate, unlinked login URL that only accepts admin accounts. */
@WebServlet("/admin-login")
public class AdminLoginServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (redirectIfLoggedIn(req, resp)) {
            return;
        }
        req.setAttribute("next", safeNext(req.getParameter("next"), ""));
        render(req, resp, "auth/admin-login");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (redirectIfLoggedIn(req, resp)) {
            return;
        }
        try {
            User user = app().authService().login(req.getParameter("identifier"), req.getParameter("password"),
                    EnumSet.of(Role.ADMIN));
            SessionUser su = SessionUser.of(user);
            startSession(req, su);
            String next = safeNext(req.getParameter("next"), su.getHomePath());
            redirect(req, resp, next.startsWith("/admin/") ? next : su.getHomePath());
        } catch (BusinessException e) {
            req.setAttribute("loginError", e);
            req.setAttribute("identifier", req.getParameter("identifier"));
            resp.setStatus(401);
            render(req, resp, "auth/admin-login");
        }
    }
}
