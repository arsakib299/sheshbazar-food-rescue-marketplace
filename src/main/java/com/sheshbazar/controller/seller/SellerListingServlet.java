package com.sheshbazar.controller.seller;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.controller.Flash;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.service.DiscountService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** One listing: discount decision with earnings preview, pickup window and status actions. */
@WebServlet("/seller/listing")
public class SellerListingServlet extends BaseServlet {
    private static final String VIEW = "seller/listing";

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("detail", app().discountService().detail(currentUser(req).getId(), requiredId(req, "id")));
        req.setAttribute("donate", app().donationService().plan(currentUser(req).getId(), requiredId(req, "id")));
        render(req, resp, VIEW);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long sellerId = currentUser(req).getId();
        long listingId = requiredId(req, "id");
        String back = "/seller/listing?id=" + listingId;
        String action = req.getParameter("action");
        try {
            if ("window".equals(action)) {
                app().listingService().updatePickupWindow(sellerId, listingId, form(req, "pickupStart", "pickupEnd"));
                flash(req, "success", "flash.windowSaved");
            } else {
                DiscountService.Mode mode = DiscountService.parseMode(req.getParameter("mode"));
                app().discountService().decide(sellerId, listingId, mode, req.getParameter("percent"), req.getParameter("amount"));
                flash(req, "success", "flash.discount." + mode.name());
            }
            redirect(req, resp, safeNext(req.getParameter("back"), back));
        } catch (ValidationException e) {
            req.setAttribute("errors", e.getFieldErrors());
            req.setAttribute("form", form(req, "mode", "percent", "amount", "pickupStart", "pickupEnd"));
            req.setAttribute("failedAction", action);
            req.setAttribute(FLASH, Flash.of("danger", "error.validation"));
            req.setAttribute("detail", app().discountService().detail(sellerId, listingId));
            req.setAttribute("donate", app().donationService().plan(sellerId, listingId));
            resp.setStatus(422);
            render(req, resp, VIEW);
        } catch (BusinessException e) {
            failAndRedirect(req, resp, e, back);
        }
    }
}
