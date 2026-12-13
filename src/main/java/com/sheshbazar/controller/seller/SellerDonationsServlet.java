package com.sheshbazar.controller.seller;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.model.Donation;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The shop's donations: waiting for an answer, ready to collect (confirm with the partner's code) and history. */
@WebServlet("/seller/donations")
public class SellerDonationsServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        List<Donation> all = app().donationService().forSeller(currentUser(req).getId());
        Map<Long, String> demoLinks = new HashMap<>();
        Map<Long, String> whatsapp = new HashMap<>();
        for (Donation d : all) {
            for (Donation.Offer o : d.getOffers()) {
                // The organisation whose turn it is, or the one that accepted.
                boolean current = d.getNgo() == null ? o.isOpenAt(app().clock().instant()) : d.getNgo().id() == o.ngo().id();
                if (d.getStatus().isOpen() && current) {
                    whatsapp.put(o.id(), app().donationMailer().whatsapp(d, o));
                }
                if (d.getStatus().isOpen() && o.ngo().isDemo() && !app().donationMailer().reaches(o.ngo()) && (d.getNgo() != null || o.isOpenAt(app().clock().instant()))) {
                    // A demo partner has no mailbox: the page offers its link, so the whole flow can be shown.
                    demoLinks.put(o.id(), "/donation?t=" + app().actionTokens().create(
                            com.sheshbazar.controller.DonationServlet.ACTION, o.id(),
                            com.sheshbazar.controller.DonationServlet.VALID_FOR));
                }
            }
        }
        req.setAttribute("open", all.stream().filter(d -> d.getStatus().isOpen()).toList());
        req.setAttribute("closed", all.stream().filter(d -> !d.getStatus().isOpen()).toList());
        Map<Long, Boolean> askAnother = new HashMap<>();
        app().donationService().donatable(currentUser(req).getId()).forEach(p -> askAnother.put(p.listing().getId(), true));
        req.setAttribute("askAnother", askAnother);
        req.setAttribute("whatsapp", whatsapp);
        req.setAttribute("demoLinks", demoLinks);
        render(req, resp, "seller/donations");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long sellerId = currentUser(req).getId();
        long id = requiredId(req, "id");
        try {
            if ("cancel".equals(req.getParameter("action"))) {
                app().donationService().cancel(sellerId, id);
                flash(req, "success", "flash.donationCancelled");
            } else {
                Donation d = app().donationService().confirmCollected(sellerId, id, req.getParameter("code"));
                flash(req, "success", "flash.donationCollected", d.getQuantity(), d.getTitle(), d.getNgo().name());
            }
        } catch (BusinessException e) {
            failAndRedirect(req, resp, e, "/seller/donations");
            return;
        }
        redirect(req, resp, "/seller/donations");
    }
}
