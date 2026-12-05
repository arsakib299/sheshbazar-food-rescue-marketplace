package com.sheshbazar.controller;

import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.SessionUser;
import com.sheshbazar.model.Seller;
import com.sheshbazar.model.ShopCategory;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

/** Seller sign-up with shop details. The new seller starts as PENDING until an admin verifies them. */
@WebServlet("/register/seller")
public class RegisterSellerServlet extends BaseServlet {
    private static final String VIEW = "auth/register-seller";
    private static final String[] FIELDS = {"fullName", "mobile", "email", "shopName", "shopCategory", "shopAddress",
            "division", "district", "area", "zoneId", "lat", "lon", "password", "confirmPassword"};

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (redirectIfLoggedIn(req, resp)) {
            return;
        }
        prepare(req);
        exposeInvite(req);
        render(req, resp, VIEW);
    }

    private void prepare(HttpServletRequest req) {
        req.setAttribute("zones", app().locationService().zones());
        req.setAttribute("shopCategories", ShopCategory.values());
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (redirectIfLoggedIn(req, resp)) {
            return;
        }
        Map<String, String> values = form(req, FIELDS);
        try {
            Seller seller = app().authService().registerSeller(values);
            recordInvite(req, seller.getId());
            startSession(req, SessionUser.of(seller));
            flash(req, "success", "flash.sellerRegistered");
            redirect(req, resp, "/verify-email");
        } catch (ValidationException e) {
            values.remove("password");
            values.remove("confirmPassword");
            prepare(req);
            exposeInvite(req);
            renderInvalid(req, resp, VIEW, e, values);
        }
    }
}
