package com.sheshbazar.controller.admin;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.ValidationException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.math.BigDecimal;

/** Platform revenue: commission rate, earnings today / this month / all time, and each shop's monthly settlement. */
@WebServlet("/admin/revenue")
public class AdminRevenueServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        var month = app().earningsService().month(req.getParameter("month"));
        req.setAttribute("rev", app().earningsService().adminRevenue(month));
        render(req, resp, "admin/revenue");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String back = "/admin/revenue";
        try {
            if ("paid".equals(req.getParameter("action"))) {
                var month = app().earningsService().month(req.getParameter("month"));
                back += "?month=" + month;
                var amount = app().earningsService().markPaid(currentUser(req).getId(), requiredId(req, "shopId"), month,
                        req.getParameter("note"));
                flash(req, "success", "revenue.paidSaved", amount.format());
            } else {
                BigDecimal saved = app().earningsService().changeCommission(currentUser(req).getId(), req.getParameter("percent"));
                flash(req, "success", "revenue.rateSaved", saved.toPlainString());
            }
        } catch (ValidationException e) {
            flash(req, "danger", e.getFieldErrors().values().iterator().next());
        } catch (BusinessException e) {
            flash(req, "danger", e.getMessageKey(), e.getArgs());
        }
        redirect(req, resp, back);
    }
}
