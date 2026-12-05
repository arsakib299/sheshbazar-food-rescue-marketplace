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
        var invite = app().referralService().summary(sellerId, app().shopService().shopOf(sellerId).getId());
        req.setAttribute("invite", invite);
        req.setAttribute("inviteLink", siteBase(req) + "/r/" + invite.code());
        render(req, resp, "seller/earnings");
    }
}
