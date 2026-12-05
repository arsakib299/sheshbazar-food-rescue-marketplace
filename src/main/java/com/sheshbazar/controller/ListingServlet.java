package com.sheshbazar.controller;

import com.sheshbazar.model.Listing;
import com.sheshbazar.model.ReportReason;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Product detail: countdown, original vs discounted price, pickup window, shop info, reserve. */
@WebServlet("/listing")
public class ListingServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Listing listing = app().marketplaceService().listing(requiredId(req, "id"), origin(req));
        req.setAttribute("l", listing);
        var me = currentUser(req);
        req.setAttribute("favourite", me != null && me.isCustomer()
                && app().favouriteService().isFavourite(me.getId(), listing.getShopId()));
        req.setAttribute("available", app().marketplaceService().isAvailable(listing));
        req.setAttribute("reasons", ReportReason.values());
        render(req, resp, "customer/listing");
    }
}
