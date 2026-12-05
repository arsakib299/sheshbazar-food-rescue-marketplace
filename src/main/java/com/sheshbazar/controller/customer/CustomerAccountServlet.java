package com.sheshbazar.controller.customer;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.model.LocationLabel;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Savings tracker, saved locations (Home / University / Office) and account details. */
@WebServlet("/customer/account")
public class CustomerAccountServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("account", app().customerAccountService().account(currentUser(req).getId()));
        req.setAttribute("favShops", app().favouriteService().favouriteShops(currentUser(req).getId()));
        req.setAttribute("dealEmails", app().favouriteService().emailsOn(currentUser(req).getId()));
        var invite = app().referralService().summary(currentUser(req).getId(), null);
        req.setAttribute("invite", invite);
        req.setAttribute("inviteLink", siteBase(req) + "/r/" + invite.code());
        render(req, resp, "customer/account");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long customerId = currentUser(req).getId();
        LocationLabel label = enumParam(req, "label", LocationLabel.class);
        try {
            if (label == null) {
                throw new BusinessException("error.notFound");
            }
            if ("delete".equals(req.getParameter("action"))) {
                app().customerAccountService().deleteLocation(customerId, label);
                flash(req, "success", "flash.locationDeleted");
            } else {
                app().customerAccountService().saveLocation(customerId, label, requiredId(req, "zoneId"));
                flash(req, "success", "flash.locationSaved");
            }
        } catch (BusinessException e) {
            flash(req, "danger", e.getMessageKey(), e.getArgs());
        }
        redirect(req, resp, "/customer/account");
    }
}
