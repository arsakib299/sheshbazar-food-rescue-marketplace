package com.sheshbazar.controller.seller;

import com.sheshbazar.controller.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** The seller's monthly statement: sales, platform commission, net earnings and who owes whom. */
@WebServlet("/seller/earnings")
public class SellerEarningsServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        var month = app().earningsService().month(req.getParameter("month"));
        req.setAttribute("st", app().earningsService().sellerStatement(currentUser(req).getId(), month));
        req.setAttribute("supportEmail", app().supportEmail());
        req.setAttribute("bars", app().earningsService().last30Days(currentUser(req).getId()));
        long sellerId = currentUser(req).getId();
        long shopId = app().shopService().shopOf(sellerId).getId();
        var invite = app().referralService().summary(sellerId, shopId);
        req.setAttribute("invite", invite);
        req.setAttribute("inviteLink", siteBase(req) + "/r/" + invite.code());
        req.setAttribute("weeklyOn", app().weeklyReportService().isEnabled(shopId));
        render(req, resp, "seller/earnings");
    }

    /** Turns the weekly report e-mail on or off. */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long shopId = app().shopService().shopOf(currentUser(req).getId()).getId();
        boolean on = "on".equals(req.getParameter("weekly"));
        app().weeklyReportService().setEnabled(shopId, on);
        flash(req, "success", on ? "weekly.flashOn" : "weekly.flashOff");
        redirect(req, resp, "/seller/earnings#weekly-report");
    }
}
