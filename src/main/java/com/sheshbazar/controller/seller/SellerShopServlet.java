package com.sheshbazar.controller.seller;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.AlertThreshold;
import com.sheshbazar.model.Seller;
import com.sheshbazar.model.Shop;
import com.sheshbazar.model.ShopCategory;
import com.sheshbazar.model.ShopImageKind;
import com.sheshbazar.model.SessionUser;
import com.sheshbazar.service.AccountService;
import com.sheshbazar.util.ImageProcessor;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * My Shop: shop details and opening hours, logo and cover photo, map preview, account details, password,
 * expiry alert preferences, recent notifications and "resubmit for review".
 * Multipart is enabled for the photo upload form; the generous container limit lets the app show a friendly
 * "file too large" message (the real limit is {@link ImageProcessor#MAX_UPLOAD_BYTES}).
 */
@WebServlet("/seller/shop")
@MultipartConfig(maxFileSize = 10 * 1024 * 1024, maxRequestSize = 11 * 1024 * 1024, fileSizeThreshold = 512 * 1024)
public class SellerShopServlet extends BaseServlet {
    private static final String VIEW = "seller/shop";
    private static final String[] FIELDS = {"shopName", "shopCategory", "shopAddress", "division", "district", "area",
            "zoneId", "lat", "lon", "opensAt", "closesAt", "changeNote"};
    private static final DateTimeFormatter HHMM = DateTimeFormatter.ofPattern("HH:mm");
    private static final int RECENT_NOTIFICATIONS = 5;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Seller seller = app().shopService().seller(currentUser(req).getId());
        req.setAttribute("form", toForm(seller));
        show(req, resp, seller);
    }

    private void show(HttpServletRequest req, HttpServletResponse resp, Seller seller) throws ServletException, IOException {
        req.setAttribute("seller", seller);
        req.setAttribute("zones", app().shopService().zones());
        req.setAttribute("shopCategories", ShopCategory.values());
        req.setAttribute("thresholds", AlertThreshold.values());
        req.setAttribute("openNow", seller.getShop().isOpenAt(app().clock().instant()));
        req.setAttribute("recentNotifications", app().notificationService().latest(seller.getId(), RECENT_NOTIFICATIONS));
        req.setAttribute("maxImageMb", ImageProcessor.MAX_UPLOAD_BYTES / (1024 * 1024));
        req.setAttribute("pendingChange", app().changeRequestService().pendingForShop(seller.getId()).orElse(null));
        req.setAttribute("needsApproval", app().changeRequestService().needsApproval(seller.getId()));
        req.setAttribute("zoneById", zoneById(app().shopService().zones()));
        render(req, resp, VIEW);
    }

    private static Map<String, String> toForm(Seller seller) {
        Shop shop = seller.getShop();
        Map<String, String> f = new HashMap<>();
        f.put("fullName", seller.getFullName());
        f.put("mobile", seller.getMobile());
        f.put("opensAt", shop.getOpensAt() == null ? "" : HHMM.format(shop.getOpensAt()));
        f.put("closesAt", shop.getClosesAt() == null ? "" : HHMM.format(shop.getClosesAt()));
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
                case "image" -> {
                    ShopImageKind kind = ShopImageKind.parse(req.getParameter("kind"));
                    if (kind == null) {
                        throw new BusinessException("error.image.missing");
                    }
                    app().shopService().saveImage(sellerId, kind, uploadedPhoto(req, true));
                    flash(req, "success", "flash.image." + kind.name());
                }
                case "removeImage" -> {
                    ShopImageKind kind = ShopImageKind.parse(req.getParameter("kind"));
                    if (kind != null) {
                        app().shopService().removeImage(sellerId, kind);
                        flash(req, "success", "flash.imageRemoved." + kind.name());
                    }
                }
                case "profile" -> {
                    Map<String, String> values = form(req, "fullName", "mobile", "changeNote");
                    AccountService.ProfileChange change;
                    com.sheshbazar.service.ChangeRequestService.Outcome outcome;
                    try {
                        var result = app().changeRequestService().saveProfile(sellerId, values);
                        change = result.change();
                        outcome = result.outcome();
                    } catch (ValidationException e) {
                        invalid(req, resp, sellerId, e, values, "account-h");
                        return;
                    }
                    SessionUser me = currentUser(req);
                    req.getSession().setAttribute(SESSION_USER,
                            me.withProfile(change.user().getFullName(), change.user().isEmailVerified()));
                    if (change.mobileChanged()) {
                        flash(req, "warning", "flash.mobileChanged");
                        redirect(req, resp, "/verify-mobile");
                        return;
                    }
                    if (outcome == com.sheshbazar.service.ChangeRequestService.Outcome.SENT_FOR_APPROVAL) {
                        flash(req, "info", "change.flashNameSent");
                    } else {
                        flash(req, "success", "flash.profileSaved");
                    }
                }
                case "password" -> {
                    try {
                        app().accountService().changePassword(sellerId, req.getParameter("currentPassword"),
                                req.getParameter("newPassword"), req.getParameter("confirmPassword"));
                    } catch (ValidationException e) {
                        invalid(req, resp, sellerId, e, Map.of(), "password-h");
                        return;
                    }
                    // New session id (and CSRF token) after a credential change.
                    startSession(req, currentUser(req));
                    flash(req, "success", "flash.passwordChanged");
                }
                case "cancelChange" -> {
                    app().changeRequestService().cancel(sellerId, requiredId(req, "requestId"));
                    flash(req, "success", "change.flashCancelled");
                }
                case "resubmit" -> {
                    app().shopService().resubmit(sellerId);
                    flash(req, "success", "flash.resubmitted");
                }
                default -> {
                    Map<String, String> values = form(req, FIELDS);
                    com.sheshbazar.service.ChangeRequestService.Outcome outcome;
                    try {
                        outcome = app().changeRequestService().saveShop(sellerId, values);
                    } catch (ValidationException e) {
                        invalid(req, resp, sellerId, e, values, "shop-form-h");
                        return;
                    }
                    if (outcome == com.sheshbazar.service.ChangeRequestService.Outcome.SENT_FOR_APPROVAL) {
                        flash(req, "info", "change.flashShopSent");
                    } else {
                        flash(req, "success", "flash.shopSaved");
                    }
                }
            }
            redirect(req, resp, "/seller/shop");
        } catch (BusinessException e) {
            failAndRedirect(req, resp, e, "/seller/shop");
        }
    }

    /** Zones by id (as text) so a change request can show a zone's name. */
    public static Map<String, com.sheshbazar.model.Zone> zoneById(java.util.List<com.sheshbazar.model.Zone> zones) {
        Map<String, com.sheshbazar.model.Zone> m = new HashMap<>();
        zones.forEach(z -> m.put(String.valueOf(z.getId()), z));
        return m;
    }

    /** Re-shows the page with inline errors; the other forms keep their saved values. */
    private void invalid(HttpServletRequest req, HttpServletResponse resp, long sellerId, ValidationException e,
                         Map<String, String> submitted, String focusSection) throws ServletException, IOException {
        Seller seller = app().shopService().seller(sellerId);
        Map<String, String> values = toForm(seller);
        values.putAll(submitted);
        req.setAttribute("errors", e.getFieldErrors());
        req.setAttribute("form", values);
        req.setAttribute("invalidSection", focusSection);
        req.setAttribute(FLASH, com.sheshbazar.controller.Flash.of("danger", "error.validation"));
        resp.setStatus(422);
        show(req, resp, seller);
    }
}
