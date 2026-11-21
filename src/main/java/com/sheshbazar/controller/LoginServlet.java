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

/** Login for customers and sellers (admins use the separate /admin-login URL). */
@WebServlet("/login")
public class LoginServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (redirectIfLoggedIn(req, resp)) {
            return;
        }
        req.setAttribute("next", safeNext(req.getParameter("next"), ""));
        req.setAttribute("as", loginMode(req));
        render(req, resp, "auth/login");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (redirectIfLoggedIn(req, resp)) {
            return;
        }
        try {
            User user = app().authService().login(req.getParameter("identifier"), req.getParameter("password"),
                    EnumSet.of(Role.CUSTOMER, Role.SELLER));
            SessionUser su = SessionUser.of(user);
            startSession(req, su);
            redirect(req, resp, safeNext(req.getParameter("next"), su.getHomePath()));
        } catch (BusinessException e) {
            req.setAttribute("loginError", e);
            req.setAttribute("identifier", req.getParameter("identifier"));
            req.setAttribute("next", safeNext(req.getParameter("next"), ""));
            req.setAttribute("as", loginMode(req));
            resp.setStatus(401);
            render(req, resp, "auth/login");
        }
    }

    /**
     * Display mode only (seller heading vs customer heading). It never influences authentication:
     * the account's role comes from the database.
     */
    private static String loginMode(HttpServletRequest req) {
        return "SELLER".equals(req.getParameter("as")) ? "SELLER" : "CUSTOMER";
    }
}
