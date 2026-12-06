package com.sheshbazar.controller;

import com.sheshbazar.config.AppContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.Duration;
import java.util.OptionalLong;

/**
 * "Stop these e-mails" links: new-deal e-mails (signed for a customer) and the sellers' weekly report (signed for a
 * shop). Works without logging in. Opening it asks for a button press (POST), so mail scanners that open links never
 * unsubscribe anyone.
 */
@WebServlet("/unsubscribe")
public class UnsubscribeServlet extends BaseServlet {
    static final String ACTION = "deal-emails-off";
    static final Duration VALID_FOR = Duration.ofDays(365);
    private static final String VIEW = "unsubscribe";

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        handle(req, resp, false);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        handle(req, resp, true);
    }

    private void handle(HttpServletRequest req, HttpServletResponse resp, boolean confirm) throws ServletException, IOException {
        String token = req.getParameter("t");
        OptionalLong customerId = app().actionTokens().verify(ACTION, token);
        OptionalLong shopId = customerId.isPresent() ? OptionalLong.empty()
                : app().actionTokens().verify(AppContext.WEEKLY_REPORT_OFF, token);
        req.setAttribute("weekly", shopId.isPresent());
        if (customerId.isEmpty() && shopId.isEmpty()) {
            req.setAttribute("invalid", true);
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
        } else if (confirm) {
            if (customerId.isPresent()) {
                app().favouriteService().setEmailsOn(customerId.getAsLong(), false);
            } else {
                app().weeklyReportService().setEnabled(shopId.getAsLong(), false);
            }
            req.setAttribute("done", true);
        }
        req.setAttribute("token", token);
        render(req, resp, VIEW);
    }
}
