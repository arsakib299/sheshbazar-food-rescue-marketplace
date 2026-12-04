package com.sheshbazar.controller;

import com.sheshbazar.model.SessionUser;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Mobile OTP verification (development fallback: the code is shown on screen in dev mode). */
@WebServlet("/verify-mobile")
public class VerifyMobileServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser user = currentUser(req);
        if (user.isMobileVerified()) {
            redirect(req, resp, user.getHomePath());
            return;
        }
        // Coming back (e.g. from Notifications, where the code is delivered) keeps the code box while the code is valid,
        // so the customer never has to request a new code that would replace the one they just read.
        req.setAttribute("sent", app().otpService().hasPending(user.getId()));
        render(req, resp, "auth/verify-mobile");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser user = currentUser(req);
        if ("send".equals(req.getParameter("action"))) {
            String devCode = app().otpService().issue(user.getId());
            req.setAttribute("sent", true);
            req.setAttribute("devCode", devCode);
            render(req, resp, "auth/verify-mobile");
            return;
        }
        if (app().otpService().verify(user.getId(), req.getParameter("code"))) {
            app().authService().markMobileVerified(user.getId());
            req.getSession().setAttribute(SESSION_USER, user.withMobileVerified());
            flash(req, "success", "flash.mobileVerified");
            redirect(req, resp, user.getHomePath());
            return;
        }
        req.setAttribute("sent", true);
        req.setAttribute("codeError", true);
        resp.setStatus(422);
        render(req, resp, "auth/verify-mobile");
    }
}
