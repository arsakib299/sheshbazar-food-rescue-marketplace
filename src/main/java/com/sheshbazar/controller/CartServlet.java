package com.sheshbazar.controller;

import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.model.Listing;
import com.sheshbazar.model.SessionUser;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Session cart. Guests can fill it; login is required only at checkout. */
@WebServlet("/cart")
public class CartServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("view", app().cartService().view(cart(req)));
        render(req, resp, "customer/cart");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser user = currentUser(req);
        if (user != null && !user.isCustomer()) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        long listingId = requiredId(req, "listingId");
        String action = req.getParameter("action");
        String back = safeNext(req.getParameter("back"), "/cart");
        try {
            switch (action == null ? "" : action) {
                case "add" -> {
                    Listing l = app().cartService().add(cart(req), listingId, intParam(req, "qty", 1));
                    flash(req, "success", "flash.addedToCart", l.getTitle());
                }
                case "update" -> app().cartService().update(cart(req), listingId, intParam(req, "qty", 1));
                case "remove" -> cart(req).remove(listingId);
                default -> throw new BusinessException("error.notFound");
            }
        } catch (BusinessException e) {
            flash(req, "danger", e.getMessageKey(), e.getArgs());
        }
        redirect(req, resp, back);
    }
}
