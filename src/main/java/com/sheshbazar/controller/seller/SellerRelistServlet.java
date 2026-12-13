package com.sheshbazar.controller.seller;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.controller.Flash;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.SingleItemListing;
import com.sheshbazar.util.TimeUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/** Relist from a saved template: same product details, new batch, new pickup window. */
@WebServlet("/seller/relist")
public class SellerRelistServlet extends BaseServlet {
    private static final String VIEW = "seller/relist";
    private static final String[] FIELDS = {"batchNumber", "quantity", "expiryAt", "cookedAt", "keptAs", "keptAdjust", "keptHours", "pickupStart", "pickupEnd"};

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Instant now = app().clock().instant();
        Map<String, String> defaults = new HashMap<>();
        defaults.put("expiryAt", TimeUtil.toLocalInput(now.plus(Duration.ofDays(1))));
        defaults.put("pickupStart", TimeUtil.toLocalInput(now));
        defaults.put("pickupEnd", TimeUtil.toLocalInput(now.plus(Duration.ofHours(4))));
        req.setAttribute("form", defaults);
        show(req, resp);
    }

    private void show(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("cookedNow", TimeUtil.toLocalInput(app().clock().instant()));
        req.setAttribute("template", app().listingService().ownedListing(currentUser(req).getId(), requiredId(req, "id")));
        render(req, resp, VIEW);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Map<String, String> values = form(req, FIELDS);
        long templateId = requiredId(req, "id");
        try {
            SingleItemListing listing = app().listingService().relist(currentUser(req).getId(), templateId, values);
            flash(req, "success", "flash.relisted");
            alertFollowers(req, currentUser(req).getId(), listing.getId(), listing.getTitle());
            redirect(req, resp, "/seller/listing?id=" + listing.getId());
        } catch (ValidationException e) {
            req.setAttribute("errors", e.getFieldErrors());
            req.setAttribute("form", values);
            req.setAttribute(FLASH, Flash.of("danger", "error.validation"));
            resp.setStatus(422);
            show(req, resp);
        } catch (BusinessException e) {
            failAndRedirect(req, resp, e, "/seller/relist?id=" + templateId);
        }
    }
}
