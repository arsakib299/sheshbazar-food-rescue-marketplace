package com.sheshbazar.controller.seller;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.AlertThreshold;
import com.sheshbazar.model.Seller;
import com.sheshbazar.model.Shop;
import com.sheshbazar.model.ShopCategory;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** Shop profile, expiry alert preferences and "resubmit for review". */
@WebServlet("/seller/shop")
public class SellerShopServlet extends BaseServlet {
    private static final String VIEW = "seller/shop";
    private static final String[] FIELDS = {"shopName", "shopCategory", "shopAddress", "division", "district", "area",
            "zoneId", "lat", "lon"};

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Seller seller = app().shopService().seller(currentUser(req).getId());
        req.setAttribute("form", toForm(seller.getShop()));
        show(req, resp, seller);
    }

    private void show(HttpServletRequest req, HttpServletResponse resp, Seller seller) throws ServletException, IOException {
        req.setAttribute("seller", seller);
        req.setAttribute("zones", app().shopService().zones());
        req.setAttribute("shopCategories", ShopCategory.values());
        req.setAttribute("thresholds", AlertThreshold.values());
        render(req, resp, VIEW);
    }

    private static Map<String, String> toForm(Shop shop) {
        Map<String, String> f = new HashMap<>();
        f.put("shopName", shop.getName());
        f.put("shopCategory", shop.getCategory().name());
        f.put("shopAddress", shop.getAddress());
        f.put("division", shop.getDivision());
        f.put("district", shop.getDistrict());
        f.put("area", shop.getArea());
        f.put("zoneId", String.valueOf(shop.getZoneId()));
        f.put("lat", String.valueOf(shop.getLocation().getLat()));
        f.put("lon", String.valueOf(shop.getLocation().getLon()));
        return f;
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long sellerId = currentUser(req).getId();
        String action = req.getParameter("action");
        try {
            switch (action == null ? "" : action) {
                case "thresholds" -> {
                    Set<AlertThreshold> chosen = EnumSet.noneOf(AlertThreshold.class);
                    String[] values = req.getParameterValues("threshold");
                    if (values != null) {
                        for (String v : values) {
                            try {
                                chosen.add(AlertThreshold.valueOf(v));
                            } catch (IllegalArgumentException ignored) {
                                // ignore tampered values
                            }
                        }
                    }
                    app().shopService().updateAlertThresholds(sellerId, chosen);
                    flash(req, "success", "flash.thresholdsSaved");
                }
                case "resubmit" -> {
                    app().shopService().resubmit(sellerId);
                    flash(req, "success", "flash.resubmitted");
                }
                default -> {
                    Map<String, String> values = form(req, FIELDS);
                    try {
                        app().shopService().updateShop(sellerId, values);
                    } catch (ValidationException e) {
                        req.setAttribute("errors", e.getFieldErrors());
                        req.setAttribute("form", values);
                        req.setAttribute(FLASH, com.sheshbazar.controller.Flash.of("danger", "error.validation"));
                        resp.setStatus(422);
                        show(req, resp, app().shopService().seller(sellerId));
                        return;
                    }
                    flash(req, "success", "flash.shopSaved");
                }
            }
            redirect(req, resp, "/seller/shop");
        } catch (BusinessException e) {
            failAndRedirect(req, resp, e, "/seller/shop");
        }
    }
}
