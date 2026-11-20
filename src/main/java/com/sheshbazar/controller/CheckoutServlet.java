package com.sheshbazar.controller;

import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.model.Order;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

/** Review the cart, then reserve: stock is held for 15 minutes while the customer chooses how to pay. */
@WebServlet("/checkout")
public class CheckoutServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("view", app().cartService().view(cart(req)));
        req.setAttribute("holdMinutes", app().settingsService().holdDuration().toMinutes());
        render(req, resp, "customer/checkout");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            List<Order> orders = app().orderService().checkout(currentUser(req).getId(), cart(req));
            flash(req, "success", "flash.reserved", app().settingsService().holdDuration().toMinutes());
            redirect(req, resp, orders.size() == 1 ? "/customer/order?id=" + orders.get(0).getId() : "/customer/orders");
        } catch (BusinessException e) {
            failAndRedirect(req, resp, e, "/cart");
        }
    }
}
