package com.sheshbazar.controller;

import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.NotFoundException;
import com.sheshbazar.model.Seller;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.Duration;
import java.util.OptionalLong;

/**
 * Approve a new seller from the link in the admin's e-mail, without logging in. The link carries a signed token for
 * this one seller that expires after {@link #VALID_FOR}. Opening it only shows the details (GET); approving needs the
 * button (POST, CSRF-protected), so mail scanners that open links never approve anyone. Rejecting or asking for
 * more details stays in the admin panel.
 */
@WebServlet("/seller-approval")
public class SellerApprovalServlet extends BaseServlet {
    static final String ACTION = "approve-seller";
    static final Duration VALID_FOR = Duration.ofDays(7);
    private static final String VIEW = "seller-approval";

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        show(req, resp, req.getParameter("t"), null);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String token = req.getParameter("t");
        OptionalLong sellerId = app().actionTokens().verify(ACTION, token);
        if (sellerId.isEmpty()) {
            show(req, resp, token, null);
            return;
        }
        try {
            app().sellerAdminService().approveFromEmailLink(sellerId.getAsLong());
            req.setAttribute("approved", true);
            show(req, resp, token, null);
        } catch (BusinessException e) {
            show(req, resp, token, e.getMessageKey());
        }
    }

    private void show(HttpServletRequest req, HttpServletResponse resp, String token, String errorKey)
            throws ServletException, IOException {
        OptionalLong sellerId = app().actionTokens().verify(ACTION, token);
        if (sellerId.isEmpty()) {
            req.setAttribute("invalid", true);
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
            render(req, resp, VIEW);
            return;
        }
        try {
            Seller seller = app().sellerAdminService().detail(sellerId.getAsLong()).seller();
            req.setAttribute("s", seller);
            req.setAttribute("token", token);
            req.setAttribute("errorKey", errorKey);
        } catch (NotFoundException e) {
            req.setAttribute("invalid", true);
            resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
        }
        render(req, resp, VIEW);
    }
}
