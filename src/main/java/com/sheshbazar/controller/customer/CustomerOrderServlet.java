package com.sheshbazar.controller.customer;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.Order;
import com.sheshbazar.model.PaymentType;
import com.sheshbazar.service.OrderService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** One order: pay a held reservation, show the pickup code, or cancel. */
@WebServlet("/customer/order")
@MultipartConfig(maxFileSize = 10 * 1024 * 1024, maxRequestSize = 11 * 1024 * 1024, fileSizeThreshold = 512 * 1024)
public class CustomerOrderServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long customerId = currentUser(req).getId();
        OrderService orders = app().orderService();
        Order order = orders.ownOrder(customerId, requiredId(req, "id"));
        req.setAttribute("order", order);
        req.setAttribute("cancellable", order.isCancellableAt(app().clock().instant()));
        req.setAttribute("customer", orders.customer(customerId));
        req.setAttribute("review", app().reviewService().reviewOf(order.getId()).orElse(null));
        req.setAttribute("canReview", app().reviewService().canReview(order));
        req.setAttribute("issue", app().issueService().ofOrder(order.getId()).orElse(null));
        req.setAttribute("canReport", app().issueService().canReport(order));
        req.setAttribute("issueKinds", com.sheshbazar.model.OrderIssue.Kind.values());
        render(req, resp, "customer/order");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long customerId = currentUser(req).getId();
        long orderId = requiredId(req, "id");
        String back = "/customer/order?id=" + orderId;
        try {
            if ("review".equals(req.getParameter("action"))) {
                app().reviewService().submit(customerId, orderId, req.getParameter("rating"), req.getParameter("comment"));
                flash(req, "success", "review.thanks");
                redirect(req, resp, back);
                return;
            }
            if (String.valueOf(req.getParameter("action")).startsWith("issue-")) {
                issue(req, customerId, orderId);
                redirect(req, resp, back + "#issue");
                return;
            }
            if ("cancel".equals(req.getParameter("action"))) {
                app().orderService().cancel(customerId, orderId);
                flash(req, "success", "flash.orderCancelled");
            } else {
                Order order = app().orderService().pay(customerId, orderId, enumParam(req, "payment", PaymentType.class));
                flash(req, "success", "flash.orderConfirmed");
                mailOrder(req, order);
            }
        } catch (ValidationException e) {
            flash(req, "danger", e.getFieldErrors().values().iterator().next());
        } catch (BusinessException e) {
            flash(req, "danger", e.getMessageKey(), e.getArgs());
        }
        redirect(req, resp, back);
    }

    /** A problem with a collected order: report it, or say whether the shop's answer solved it. */
    private void issue(HttpServletRequest req, long customerId, long orderId) throws ServletException, IOException {
        switch (req.getParameter("action")) {
            case "issue-report" -> {
                app().issueService().report(customerId, orderId, form(req, "kind", "details"), uploadedPhoto(req, false));
                flash(req, "success", "issue.sent");
            }
            case "issue-solved" -> {
                app().issueService().solved(customerId, requiredId(req, "issueId"));
                flash(req, "success", "issue.thanksSolved");
            }
            default -> {
                app().issueService().escalate(customerId, requiredId(req, "issueId"));
                flash(req, "success", "issue.escalated");
            }
        }
    }

    /** Pickup code to the customer and the new order to the seller by e-mail (in the background). */
    private void mailOrder(HttpServletRequest req, Order order) {
        String base = siteBase(req);
        long sellerId = app().shopService().shopById(order.getShopId()).getSellerId();
        app().orderMailer().orderConfirmed(order, app().authService().emailOf(order.getCustomerId()), mailLocale(req),
                base + "/customer/order?id=" + order.getId(), app().authService().emailOf(sellerId), base + "/seller/orders");
    }
}
