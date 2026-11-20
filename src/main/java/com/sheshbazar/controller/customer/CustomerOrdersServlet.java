package com.sheshbazar.controller.customer;

import com.sheshbazar.controller.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Order history with status. */
@WebServlet("/customer/orders")
public class CustomerOrdersServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("orders", app().orderService().ordersForCustomer(currentUser(req).getId()));
        render(req, resp, "customer/orders");
    }
}
