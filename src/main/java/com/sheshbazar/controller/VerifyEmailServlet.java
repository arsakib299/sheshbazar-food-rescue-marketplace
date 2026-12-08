package com.sheshbazar.controller;

import com.sheshbazar.filter.ViewContextFilter;
import com.sheshbazar.model.Seller;
import com.sheshbazar.model.SellerStatus;
import com.sheshbazar.model.SessionUser;
import com.sheshbazar.service.OtpService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Locale;

/**
 * E-mail verification with a one-time 6-digit code, once per account. /verify-mobile is the old address (links in
 * earlier notifications) and redirects here.
 */
@WebServlet({"/verify-email", "/verify-mobile"})
public class VerifyEmailServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser user = currentUser(req);
        if (user.isEmailVerified()) {
            redirect(req, resp, user.getHomePath());
            return;
        }
        if ("/verify-mobile".equals(req.getServletPath())) {
            redirect(req, resp, "/verify-email");
            return;
        }
        // Coming back (e.g. from the inbox or Notifications) keeps the code box while the code is valid, so nobody
        // has to request a new code that would replace the one they just read.
        req.setAttribute("sent", app().otpService().hasPending(user.getId()));
        req.setAttribute("email", app().authService().emailOf(user.getId()));
        render(req, resp, "auth/verify-email");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser user = currentUser(req);
        String email = app().authService().emailOf(user.getId());
        req.setAttribute("email", email);
        if ("send".equals(req.getParameter("action"))) {
            OtpService.Issued issued = app().otpService().issue(user.getId(), email, locale(req));
            if (issued.isThrottled()) {
                // Asked again within a minute, or today's limit is reached: keep the code box if a code is still valid.
                req.setAttribute("sent", app().otpService().hasPending(user.getId()));
                req.setAttribute("channel", "THROTTLED");
                render(req, resp, "auth/verify-email");
                return;
            }
            req.setAttribute("sent", true);
            req.setAttribute("channel", issued.channel().name());
            req.setAttribute("devCode", issued.devCode());
            render(req, resp, "auth/verify-email");
            return;
        }
        if (app().otpService().verify(user.getId(), req.getParameter("code"))) {
            app().authService().markEmailVerified(user.getId());
            req.getSession().setAttribute(SESSION_USER, user.withEmailVerified());
            if (user.isSeller()) {
                alertAdminIfPending(req, user.getId());
            }
            flash(req, "success", "flash.emailVerified");
            redirect(req, resp, user.getHomePath());
            return;
        }
        req.setAttribute("sent", true);
        req.setAttribute("codeError", true);
        resp.setStatus(422);
        render(req, resp, "auth/verify-email");
    }

    /** A pending seller just became approvable: e-mail the admin the details and a signed approve link. */
    private void alertAdminIfPending(HttpServletRequest req, long sellerId) {
        Seller seller = app().sellerAdminService().detail(sellerId).seller();
        if (seller.getStatus() != SellerStatus.PENDING || seller.getShop() == null) {
            return;
        }
        String base = siteBase(req);
        String token = app().actionTokens().create(SellerApprovalServlet.ACTION, sellerId, SellerApprovalServlet.VALID_FOR);
        app().adminAlertService().sellerReadyForApproval(seller,
                base + "/seller-approval?t=" + token, base + "/admin/seller?id=" + sellerId);
    }

    private static Locale locale(HttpServletRequest req) {
        Object lang = req.getSession().getAttribute(ViewContextFilter.LANG);
        return "bn".equals(lang) ? Locale.forLanguageTag("bn") : Locale.ENGLISH;
    }
}
