package com.sheshbazar.controller;

import com.sheshbazar.repository.ReferralRepository.Referrer;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Optional;

/**
 * Invite link /r/CODE: remembers the code in the session and opens the right sign-up page (a shop's link opens
 * the shop sign-up, a customer's link the customer sign-up). An unknown code simply opens the customer sign-up.
 */
@WebServlet("/r/*")
public class InviteServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getPathInfo();
        Optional<Referrer> referrer = path == null ? Optional.empty()
                : app().referralService().referrer(path.substring(1));
        if (currentUser(req) != null) {
            redirect(req, resp, "/");
            return;
        }
        if (referrer.isEmpty()) {
            redirect(req, resp, "/register");
            return;
        }
        req.getSession().setAttribute(INVITE_CODE, com.sheshbazar.service.ReferralService.normalize(path.substring(1)));
        redirect(req, resp, referrer.get().isSeller() ? "/register/seller" : "/register");
    }
}
