package com.sheshbazar.controller;

import com.sheshbazar.model.Listing;
import com.sheshbazar.model.Shop;
import com.sheshbazar.service.MarketplaceService;
import com.sheshbazar.util.Json;
import com.sheshbazar.util.ViewFunctions;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.StringJoiner;

/** Live search suggestions for the Home and All Deals search boxes: GET /api/suggest?q=... (read-only JSON). */
@WebServlet("/api/suggest")
public class SuggestServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        MarketplaceService.Suggestions s = app().marketplaceService().suggest(req.getParameter("q"), origin(req));
        String ctx = req.getContextPath();
        StringJoiner deals = new StringJoiner(",", "[", "]");
        for (Listing l : s.deals()) {
            deals.add("{\"id\":" + l.getId() + ",\"title\":" + Json.str(l.getTitle())
                    + ",\"shop\":" + Json.str(l.getShop().getName())
                    + ",\"price\":" + Json.str(l.getPayablePrice().format())
                    + ",\"discount\":" + l.getDiscountPercent()
                    + ",\"distance\":" + Json.str(ViewFunctions.km(l.getDistanceKm()))
                    + ",\"url\":" + Json.str(ctx + "/listing?id=" + l.getId()) + "}");
        }
        StringJoiner shops = new StringJoiner(",", "[", "]");
        for (Shop shop : s.shops()) {
            shops.add("{\"id\":" + shop.getId() + ",\"name\":" + Json.str(shop.getName())
                    + ",\"zone\":" + Json.str(shop.getZoneName())
                    + ",\"url\":" + Json.str(ctx + "/shop?id=" + shop.getId()) + "}");
        }
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.getWriter().write("{\"deals\":" + deals + ",\"shops\":" + shops + "}");
    }
}
