package com.sheshbazar.controller.customer;

import com.sheshbazar.controller.BaseServlet;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Save or unsave a shop (the heart button), and turn new-deal e-mails on or off. Customers only. */
@WebServlet("/customer/favourites")
public class CustomerFavouritesServlet extends BaseServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long customerId = currentUser(req).getId();
        String back = safeNext(req.getParameter("back"), "/customer/account#favourites");
        if ("emails".equals(req.getParameter("action"))) {
            boolean on = "on".equals(req.getParameter("value"));
            app().favouriteService().setEmailsOn(customerId, on);
            flash(req, "success", on ? "favourites.emailsOn" : "favourites.emailsOff");
        } else {
            boolean saved = app().favouriteService().toggle(customerId, requiredId(req, "shopId"));
            flash(req, "success", saved ? "favourites.saved" : "favourites.removed");
        }
        redirect(req, resp, back);
    }
}
