package com.sheshbazar.controller.seller;

import com.sheshbazar.controller.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Seller dashboard: verification status and what to do next. */
@WebServlet("/seller/dashboard")
public class SellerDashboardServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("seller", app().shopService().seller(currentUser(req).getId()));
        render(req, resp, "seller/dashboard");
    }
}
