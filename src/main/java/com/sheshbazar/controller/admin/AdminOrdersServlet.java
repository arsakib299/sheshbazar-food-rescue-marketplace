package com.sheshbazar.controller.admin;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.OrderStatus;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Order monitoring across all shops, filterable by status. */
@WebServlet("/admin/orders")
public class AdminOrdersServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        OrderStatus status = enumParam(req, "status", OrderStatus.class);
        req.setAttribute("status", status);
        req.setAttribute("statuses", OrderStatus.values());
        req.setAttribute("orders", app().adminService().orders(status));
        render(req, resp, "admin/orders");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long orderId = requiredId(req, "orderId");
        try {
            app().adminService().cancelOrder(currentUser(req).getId(), orderId, req.getParameter("reason"));
            flash(req, "success", "flash.adminOrderCancelled", orderId);
        } catch (ValidationException e) {
            flash(req, "danger", e.getFieldErrors().values().iterator().next());
        } catch (BusinessException e) {
            flash(req, "danger", e.getMessageKey(), e.getArgs());
        }
        redirect(req, resp, "/admin/orders");
    }
}
