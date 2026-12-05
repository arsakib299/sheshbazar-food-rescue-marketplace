package com.sheshbazar.controller;

import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.Customer;
import com.sheshbazar.model.SessionUser;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

/** Customer sign-up; afterwards the customer is logged in and asked to verify the e-mail address. */
@WebServlet("/register")
public class RegisterCustomerServlet extends BaseServlet {
    private static final String VIEW = "auth/register-customer";
    private static final String[] FIELDS = {"fullName", "email", "mobile", "password", "confirmPassword"};

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (redirectIfLoggedIn(req, resp)) {
            return;
        }
        exposeInvite(req);
        render(req, resp, VIEW);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (redirectIfLoggedIn(req, resp)) {
            return;
        }
        Map<String, String> values = form(req, FIELDS);
        try {
            Customer customer = app().authService().registerCustomer(values);
            recordInvite(req, customer.getId());
            startSession(req, SessionUser.of(customer));
            flash(req, "success", "flash.welcome", customer.getFirstName());
            redirect(req, resp, "/verify-email");
        } catch (ValidationException e) {
            values.remove("password");
            values.remove("confirmPassword");
            exposeInvite(req);
            renderInvalid(req, resp, VIEW, e, values);
        }
    }
}
