package com.sheshbazar.controller.seller;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.Donation;
import com.sheshbazar.util.TimeUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/** Offer unsold stock to a partner organisation: first choose the food (no "listing" parameter), then the details. */
@WebServlet("/seller/donate")
public class SellerDonateServlet extends BaseServlet {
    private static final String VIEW = "seller/donate";

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (optionalLong(req, "listing").isEmpty()) {
            req.setAttribute("plans", app().donationService().donatable(currentUser(req).getId()));
            render(req, resp, "seller/donate-choose");
            return;
        }
        var plan = load(req);
        Map<String, String> form = new HashMap<>();
        form.put("askOthers", "1");
        form.put("quantity", String.valueOf(plan.listing().getStock()));
        form.put("collectBy", TimeUtil.toLocalInput(plan.suggested()));
        // Suggest the nearest organisation that has not said no to this item yet.
        app().donationService().partners(currentUser(req).getId()).stream().map(p -> p.ngo())
                .filter(n -> !app().donationService().saidNo(currentUser(req).getId(), plan.listing().getId()).containsKey(n.id()))
                .findFirst().ifPresent(n -> {
                    form.put("ngoId", n.getKey());
                    form.put("lang", n.lang());
                });
        req.setAttribute("form", form);
        render(req, resp, VIEW);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long listingId = requiredId(req, "listing");
        Map<String, String> form = form(req, "ngoId", "askOthers", "lang", "quantity", "collectBy", "note");
        try {
            Donation d = app().donationService().offer(currentUser(req).getId(), listingId, form);
            flash(req, "success", app().donationMailer().reaches(d) ? "flash.donationOffered"
                    : d.isDemo() ? "flash.donationOfferedDemo" : "flash.donationOfferedNoMail", d.getOffers().get(0).ngo().name());
            redirect(req, resp, "/seller/donations");
        } catch (ValidationException e) {
            load(req);
            renderInvalid(req, resp, VIEW, e, form);
        } catch (BusinessException e) {
            failAndRedirect(req, resp, e, "/seller/donate?listing=" + listingId);
        }
    }

    private com.sheshbazar.service.DonationService.Plan load(HttpServletRequest req) {
        long sellerId = currentUser(req).getId();
        var plan = app().donationService().plan(sellerId, requiredId(req, "listing"));
        req.setAttribute("plan", plan);
        req.setAttribute("saidNo", app().donationService().saidNo(sellerId, plan.listing().getId()));
        req.setAttribute("partners", app().donationService().partners(sellerId));
        return plan;
    }
}
