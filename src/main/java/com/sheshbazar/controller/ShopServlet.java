package com.sheshbazar.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Public shop page with the shop's live deals. */
@WebServlet("/shop")
public class ShopServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        var page = app().marketplaceService().shop(requiredId(req, "id"), origin(req));
        req.setAttribute("page", page);
        req.setAttribute("openNow", page.getShop().isOpenAt(app().clock().instant()));
        render(req, resp, "customer/shop");
    }
}
