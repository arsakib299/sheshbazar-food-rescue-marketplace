package com.sheshbazar.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.Duration;
import java.util.OptionalLong;

/**
 * "Stop these e-mails" link in new-deal e-mails: works without logging in, through a signed link for that customer.
 * Opening it asks for a button press (POST), so mail scanners that open links never unsubscribe anyone.
 */
@WebServlet("/unsubscribe")
public class UnsubscribeServlet extends BaseServlet {
    static final String ACTION = "deal-emails-off";
    static final Duration VALID_FOR = Duration.ofDays(365);
    private static final String VIEW = "unsubscribe";

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String token = req.getParameter("t");
        if (app().actionTokens().verify(ACTION, token).isEmpty()) {
            req.setAttribute("invalid", true);
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
        }
        req.setAttribute("token", token);
        render(req, resp, VIEW);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String token = req.getParameter("t");
        OptionalLong customerId = app().actionTokens().verify(ACTION, token);
        if (customerId.isEmpty()) {
            req.setAttribute("invalid", true);
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
        } else {
            app().favouriteService().setEmailsOn(customerId.getAsLong(), false);
            req.setAttribute("done", true);
        }
        req.setAttribute("token", token);
        render(req, resp, VIEW);
    }
}
