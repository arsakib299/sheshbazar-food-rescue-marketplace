package com.sheshbazar.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Public help (frequently asked questions), terms of use and "for shops" (why and how to sell) pages. */
@WebServlet({"/help", "/terms", "/for-shops"})
public class InfoPagesServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("holdMinutes", app().settingsService().holdDuration().toMinutes());
        req.setAttribute("noShowLimit", app().settingsService().noShowLimit());
        var percent = app().earningsService().commissionPercent();
        req.setAttribute("commission", percent.stripTrailingZeros().toPlainString());
        req.setAttribute("commissionValue", percent);
        render(req, resp, switch (req.getServletPath()) {
            case "/help" -> "help";
            case "/for-shops" -> "for-shops";
            default -> "terms";
        });
    }
}
