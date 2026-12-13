package com.sheshbazar.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Public shop page with the shop's live deals. */
@WebServlet("/shop")
public class ShopServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        var page = app().marketplaceService().shop(requiredId(req, "id"), origin(req));
        req.setAttribute("page", page);
        req.setAttribute("openNow", page.getShop().isOpenAt(app().clock().instant()));
        req.setAttribute("reviews", app().marketplaceService().latestReviews(page.getShop().getId()));
        req.setAttribute("trust", app().issueService().trust(page.getShop().getId()));
        var me = currentUser(req);
        req.setAttribute("favourite", me != null && me.isCustomer()
                && app().favouriteService().isFavourite(me.getId(), page.getShop().getId()));
        var shop = page.getShop();
        String url = siteBase(req) + "/shop?id=" + shop.getId();
        req.setAttribute("canonical", url);
        req.setAttribute("metaDescription", shop.getName() + (shop.getArea() == null || shop.getArea().isBlank() ? "" : ", " + shop.getArea())
                + ": good items before they expire, at a discount. Reserve on SheshBazar and pick it up at the shop.");
        req.setAttribute("jsonLd", com.sheshbazar.util.StructuredData.store(shop, url,
                shop.getLogoVersion() > 0 ? siteBase(req) + "/media/shop?id=" + shop.getId() + "&kind=logo&v=" + shop.getLogoVersion() : null));
        render(req, resp, "customer/shop");
    }
}
