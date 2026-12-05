package com.sheshbazar.controller;

import com.sheshbazar.model.ProductCategory;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Customer home (guests may browse): nearby, expiring soon, flash deals, rescue boxes, popular stores. */
@WebServlet("/home")
public class HomeServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("home", app().marketplaceService().home(origin(req)));
        req.setAttribute("categories", ProductCategory.values());
        req.setAttribute("impact", app().impactService().impact());
        render(req, resp, "customer/home");
    }
}
