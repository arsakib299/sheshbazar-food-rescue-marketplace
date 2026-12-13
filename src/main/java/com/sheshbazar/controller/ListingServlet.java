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
        String url = siteBase(req) + "/listing?id=" + listing.getId();
        req.setAttribute("canonical", url);
        req.setAttribute("metaDescription", listing.getTitle() + " for " + listing.getPayablePrice().format()
                + (listing.getShop() == null ? "" : " at " + listing.getShop().getName()) + ". Reserve on SheshBazar and pick it up before it expires.");
        req.setAttribute("jsonLd", com.sheshbazar.util.StructuredData.product(listing, url,
                listing.isHasImage() ? siteBase(req) + "/media/product?id=" + listing.getImageProductId() + "&v=" + listing.getImageVersion() + "&w=800" : null,
                Boolean.TRUE.equals(req.getAttribute("available"))));
        req.setAttribute("trust", app().issueService().trust(listing.getShopId()));
        render(req, resp, "customer/listing");
    }
}
