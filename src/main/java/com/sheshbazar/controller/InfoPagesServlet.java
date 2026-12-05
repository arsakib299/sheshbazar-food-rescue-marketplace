package com.sheshbazar.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Public help (frequently asked questions) and terms of use pages. */
@WebServlet({"/help", "/terms"})
public class InfoPagesServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("holdMinutes", app().settingsService().holdDuration().toMinutes());
        req.setAttribute("noShowLimit", app().settingsService().noShowLimit());
        req.setAttribute("commission", app().earningsService().commissionPercent().stripTrailingZeros().toPlainString());
        render(req, resp, "/help".equals(req.getServletPath()) ? "help" : "terms");
    }
}
