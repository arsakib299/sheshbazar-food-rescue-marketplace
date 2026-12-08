package com.sheshbazar.controller.admin;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.model.SellerStatus;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Seller verification queue and seller management, filterable by status. */
@WebServlet("/admin/sellers")
public class AdminSellersServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SellerStatus status = enumParam(req, "status", SellerStatus.class);
        req.setAttribute("status", status);
        req.setAttribute("statuses", SellerStatus.values());
        req.setAttribute("pendingChanges", app().changeRequestService().pendingCount());
        req.setAttribute("sellers", app().sellerAdminService().sellers(status));
        req.setAttribute("invites", app().referralService().recentInvites());
        render(req, resp, "admin/sellers");
    }
}
