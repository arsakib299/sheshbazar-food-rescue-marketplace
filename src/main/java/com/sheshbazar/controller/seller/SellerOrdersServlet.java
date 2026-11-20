package com.sheshbazar.controller.seller;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.model.Order;
import com.sheshbazar.model.OrderStatus;
import com.sheshbazar.model.PaymentType;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Pickups: confirm by the customer's 6-digit code, record no-shows, browse orders by status. */
@WebServlet("/seller/orders")
public class SellerOrdersServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        OrderStatus status = enumParam(req, "status", OrderStatus.class);
        req.setAttribute("status", status);
        req.setAttribute("statuses", OrderStatus.values());
        req.setAttribute("orders", app().orderService().ordersForSeller(currentUser(req).getId(), status));
        render(req, resp, "seller/orders");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long sellerId = currentUser(req).getId();
        String back = safeNext(req.getParameter("back"), "/seller/orders");
        try {
            if ("noshow".equals(req.getParameter("action"))) {
                app().orderService().markNoShow(sellerId, requiredId(req, "orderId"));
                flash(req, "success", "flash.noShowRecorded");
            } else {
                Order order = app().orderService().confirmPickup(sellerId, req.getParameter("code"));
                boolean cash = order.getPaymentType() == PaymentType.CASH_ON_PICKUP;
                flash(req, "success", cash ? "flash.pickupConfirmedCash" : "flash.pickupConfirmedPaid",
                        order.getId(), order.getCustomerName(), order.getTotal());
            }
        } catch (BusinessException e) {
            flash(req, "danger", e.getMessageKey(), e.getArgs());
        }
        redirect(req, resp, back);
    }
}
