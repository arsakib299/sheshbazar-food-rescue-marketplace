package com.sheshbazar.controller.seller;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.exception.BusinessException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** All of the seller's listings with status, stock, price and quick actions. */
@WebServlet("/seller/listings")
public class SellerListingsServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("listings", app().listingService().listingsForSeller(currentUser(req).getId()));
        render(req, resp, "seller/listings");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long sellerId = currentUser(req).getId();
        long listingId = requiredId(req, "listingId");
        String action = req.getParameter("action");
        try {
            switch (action == null ? "" : action) {
                case "pause" -> app().listingService().setPaused(sellerId, listingId, true);
                case "resume" -> app().listingService().setPaused(sellerId, listingId, false);
                case "remove" -> app().listingService().remove(sellerId, listingId);
                default -> throw new BusinessException("error.notFound");
            }
            flash(req, "success", "flash.listing." + action);
        } catch (BusinessException e) {
            flash(req, "danger", e.getMessageKey(), e.getArgs());
        }
        redirect(req, resp, safeNext(req.getParameter("back"), "/seller/listings"));
    }
}
