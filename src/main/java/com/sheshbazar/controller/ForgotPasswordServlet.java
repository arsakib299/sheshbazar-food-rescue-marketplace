package com.sheshbazar.controller;

import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.filter.ViewContextFilter;
import com.sheshbazar.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Locale;
import java.util.Map;

/**
 * Forgot password, in two steps on one page: (1) e-mail address or mobile number, and a code is e-mailed;
 * (2) the code plus a new password. Step 1 always answers the same way, so it never reveals who has an account.
 */
@WebServlet("/forgot-password")
public class ForgotPasswordServlet extends BaseServlet {
    private static final String VIEW = "auth/forgot-password";
    private static final String IDENTIFIER = "resetIdentifier";

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if ("again".equals(req.getParameter("step"))) {
            req.getSession().removeAttribute(IDENTIFIER);
        }
        prepare(req);
        render(req, resp, VIEW);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if ("send".equals(req.getParameter("action"))) {
            String identifier = req.getParameter("identifier") == null ? "" : req.getParameter("identifier").trim();
            if (identifier.isEmpty()) {
                prepare(req);
                renderInvalid(req, resp, VIEW, new ValidationException(Map.of("identifier", "validation.required")),
                        Map.of("identifier", ""));
                return;
            }
            app().passwordResetService().requestCode(identifier, locale(req));
            req.getSession().setAttribute(IDENTIFIER, identifier);
            req.setAttribute("justSent", true);
            prepare(req);
            render(req, resp, VIEW);
            return;
        }
        String identifier = (String) req.getSession().getAttribute(IDENTIFIER);
        if (identifier == null) {
            redirect(req, resp, "/forgot-password");
            return;
        }
        try {
            User user = app().passwordResetService().reset(identifier, req.getParameter("code"),
                    req.getParameter("newPassword"), req.getParameter("confirmPassword"));
            req.getSession().removeAttribute(IDENTIFIER);
            flash(req, "success", "forgot.done");
            redirect(req, resp, user.getRole().name().equals("ADMIN") ? "/admin-login" : "/login");
        } catch (ValidationException e) {
            prepare(req);
            renderInvalid(req, resp, VIEW, e, Map.of("code", ""));
        }
    }

    private void prepare(HttpServletRequest req) {
        req.setAttribute("available", app().passwordResetService().isAvailable());
        req.setAttribute("minutes", app().passwordResetService().codeMinutes());
        Object identifier = req.getSession().getAttribute(IDENTIFIER);
        req.setAttribute("step2", identifier != null);
        req.setAttribute("sentTo", identifier);
    }

    private static Locale locale(HttpServletRequest req) {
        Object lang = req.getSession().getAttribute(ViewContextFilter.LANG);
        return "bn".equals(lang) ? Locale.forLanguageTag("bn") : Locale.ENGLISH;
    }
}
