package com.sheshbazar.controller;

import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.NotFoundException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.Duration;
import java.util.OptionalLong;

/**
 * A partner organisation's page for one donation (the token names its own offer), opened from the signed link in its e-mail (no account needed).
 * Opening it only shows the offer (GET); accepting or declining needs a button (POST, CSRF-protected), so mail
 * scanners that open links never answer for the partner.
 */
@WebServlet("/donation")
public class DonationServlet extends BaseServlet {
    public static final String ACTION = "donation";
    /** Longer than any donation can stay open, so the page still shows how it ended. */
    public static final Duration VALID_FOR = Duration.ofDays(2);
    private static final String VIEW = "donation";

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        show(req, resp, null);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        OptionalLong id = app().actionTokens().verify(ACTION, req.getParameter("t"));
        String error = null;
        if (id.isPresent()) {
            try {
                if ("accept".equals(req.getParameter("action"))) {
                    app().donationService().accept(id.getAsLong());
                } else if ("decline".equals(req.getParameter("action"))) {
                    app().donationService().decline(id.getAsLong());
                }
                redirect(req, resp, "/donation?t=" + req.getParameter("t").trim()); // a refresh never answers twice
                return;
            } catch (NotFoundException e) {
                throw e;
            } catch (BusinessException e) {
                error = e.getMessageKey();
            }
        }
        show(req, resp, error);
    }

    private void show(HttpServletRequest req, HttpServletResponse resp, String errorKey) throws ServletException, IOException {
        String token = req.getParameter("t");
        OptionalLong id = app().actionTokens().verify(ACTION, token);
        resp.setHeader("Referrer-Policy", "no-referrer"); // the address holds the token
        resp.setHeader("X-Robots-Tag", "noindex");
        if (id.isEmpty()) {
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
        } else {
            var donation = app().donationService().byOffer(id.getAsLong());
            var offer = com.sheshbazar.service.DonationService.offerOf(donation, id.getAsLong());
            boolean accepted = donation.getNgo() != null;
            boolean mine = accepted && donation.getNgo().id() == offer.ngo().id();
            req.setAttribute("d", donation);
            // Only the organisation that accepted sees the code and the shop's number.
            req.setAttribute("view", accepted && !mine ? "TAKEN"
                    : offer.answer() == com.sheshbazar.model.Donation.Answer.DECLINED ? "DECLINED"
                    : donation.getStatus().name());
            req.setAttribute("token", token);
            req.setAttribute("errorKey", errorKey);
            req.setAttribute("answerable", offer.isOpenAt(app().clock().instant()) && donation.isAnswerableAt(app().clock().instant()));
        }
        render(req, resp, VIEW);
    }
}
