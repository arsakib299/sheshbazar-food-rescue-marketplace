package com.sheshbazar.controller.seller;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.exception.BusinessException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/** All of the seller's listings with status, stock, price and quick actions. */
@WebServlet("/seller/listings")
public class SellerListingsServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("listings", app().listingService().listingsForSeller(currentUser(req).getId()));
        Map<Long, Boolean> canDonate = new HashMap<>();
        app().donationService().donatable(currentUser(req).getId()).forEach(p -> canDonate.put(p.listing().getId(), true));
        req.setAttribute("canDonate", canDonate);
        req.setAttribute("schedules", app().boxScheduleService().list(currentUser(req).getId()));
        render(req, resp, "seller/listings");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long sellerId = currentUser(req).getId();
        String action = req.getParameter("action");
        if (action != null && action.startsWith("daily-")) {
            dailyBox(req, resp, sellerId, action);
            return;
        }
        long listingId = requiredId(req, "listingId");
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

    /** Pause, resume or delete a daily Rescue Box. */
    private void dailyBox(HttpServletRequest req, HttpServletResponse resp, long sellerId, String action) throws IOException {
        long scheduleId = requiredId(req, "scheduleId");
        try {
            switch (action) {
                case "daily-pause" -> app().boxScheduleService().setActive(sellerId, scheduleId, false);
                case "daily-resume" -> app().boxScheduleService().setActive(sellerId, scheduleId, true);
                case "daily-delete" -> app().boxScheduleService().delete(sellerId, scheduleId);
                default -> throw new BusinessException("error.notFound");
            }
            flash(req, "success", "box." + action);
        } catch (BusinessException e) {
            flash(req, "danger", e.getMessageKey(), e.getArgs());
        }
        redirect(req, resp, "/seller/listings#daily");
    }
}
