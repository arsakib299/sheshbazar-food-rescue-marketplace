package com.sheshbazar.controller.seller;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.service.SellerDashboardService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Seller dashboard: verification status and the "Today's actions" panel. */
@WebServlet("/seller/dashboard")
public class SellerDashboardServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SellerDashboardService.Dashboard dashboard = app().sellerDashboardService().dashboard(currentUser(req).getId());
        req.setAttribute("dash", dashboard);
        req.setAttribute("seller", dashboard.seller());
        req.setAttribute("checklist", app().onboardingService().checklist(dashboard.seller()));
        req.setAttribute("openIssues", app().issueService().waitingForSeller(currentUser(req).getId()));
        req.setAttribute("trust", app().issueService().trust(dashboard.seller().getShop().getId()));
        render(req, resp, "seller/dashboard");
    }
}
