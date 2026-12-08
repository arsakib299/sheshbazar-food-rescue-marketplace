package com.sheshbazar.controller.seller;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.controller.Flash;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.Batch;
import com.sheshbazar.model.FoodType;
import com.sheshbazar.model.Product;
import com.sheshbazar.model.ProductCategory;
import com.sheshbazar.service.ChangeRequestService;
import com.sheshbazar.util.ImageProcessor;
import com.sheshbazar.util.TimeUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/** One product: its photo, batches with expiry status, add-batch form and per-batch publish form. */
@WebServlet("/seller/product")
@MultipartConfig(maxFileSize = 10 * 1024 * 1024, maxRequestSize = 11 * 1024 * 1024, fileSizeThreshold = 512 * 1024)
public class SellerProductServlet extends BaseServlet {
    private static final String VIEW = "seller/product";
    private static final String[] EDIT_FIELDS = {"name", "description", "category", "foodType", "unit", "originalPrice",
            "floorPrice", "changeNote"};

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        show(req, resp, requiredId(req, "id"));
    }

    private void show(HttpServletRequest req, HttpServletResponse resp, long productId) throws ServletException, IOException {
        Product product = app().catalogService().product(currentUser(req).getId(), productId);
        Instant now = app().clock().instant();
        // Sensible pickup-window defaults per batch: from now until 4 hours later, never past expiry.
        Map<Long, String> defaultEnd = new HashMap<>();
        for (Batch b : product.getBatches()) {
            Instant end = now.plus(Duration.ofHours(4));
            defaultEnd.put(b.getId(), TimeUtil.toLocalInput(end.isAfter(b.getExpiryAt()) ? b.getExpiryAt() : end));
        }
        req.setAttribute("product", product);
        req.setAttribute("defaultStart", TimeUtil.toLocalInput(now));
        req.setAttribute("defaultEnd", defaultEnd);
        req.setAttribute("defaultExpiry", TimeUtil.toLocalInput(now.plus(Duration.ofDays(1))));
        req.setAttribute("buffer", app().settingsService().stopSellingBuffer());
        req.setAttribute("maxImageMb", ImageProcessor.MAX_UPLOAD_BYTES / (1024 * 1024));
        req.setAttribute("maxBytes", ImageProcessor.MAX_UPLOAD_BYTES);
        var pending = app().changeRequestService().pendingForProduct(currentUser(req).getId(), productId).orElse(null);
        if (req.getAttribute("edit") == null) {
            // With a request waiting, the form starts from the requested values so the seller can adjust them.
            Map<String, String> edit = new HashMap<>(ChangeRequestService.productValues(product));
            if (pending != null) {
                edit.putAll(pending.getNewValues());
                edit.put("changeNote", pending.getNote());
            }
            req.setAttribute("edit", edit);
        }
        req.setAttribute("categories", ProductCategory.values());
        req.setAttribute("foodTypes", FoodType.values());
        req.setAttribute("pendingChange", pending);
        req.setAttribute("needsApproval", app().changeRequestService().needsApproval(currentUser(req).getId()));
        render(req, resp, VIEW);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long sellerId = currentUser(req).getId();
        long productId = requiredId(req, "id");
        String back = "/seller/product?id=" + productId;
        String action = req.getParameter("action");
        try {
            switch (action == null ? "" : action) {
                case "addBatch" -> {
                    Batch b = app().catalogService().addBatch(sellerId, productId,
                            form(req, "batchNumber", "quantity", "expiryAt"));
                    flash(req, "success", "flash.batchAdded", b.getBatchNumber());
                }
                case "publish" -> {
                    var listing = app().listingService().publishBatch(sellerId, requiredId(req, "batchId"),
                            form(req, "pickupStart", "pickupEnd"));
                    flash(req, "success", "flash.published");
                    alertFollowers(req, sellerId, listing.getId(), listing.getTitle());
                }
                case "removeBatch" -> {
                    app().catalogService().removeBatch(sellerId, requiredId(req, "batchId"));
                    flash(req, "success", "flash.batchRemoved");
                }
                case "image" -> {
                    app().catalogService().saveImage(sellerId, productId, uploadedPhoto(req, true));
                    flash(req, "success", "flash.productImageSaved");
                }
                case "removeImage" -> {
                    app().catalogService().removeImage(sellerId, productId);
                    flash(req, "success", "flash.productImageRemoved");
                }
                case "diet" -> {
                    app().catalogService().saveDietaryTags(sellerId, productId, dietParam(req));
                    flash(req, "success", "flash.dietSaved");
                }
                case "edit" -> {
                    ChangeRequestService.Outcome outcome = app().changeRequestService().editProduct(sellerId, productId,
                            form(req, EDIT_FIELDS));
                    if (outcome == ChangeRequestService.Outcome.SENT_FOR_APPROVAL) {
                        flash(req, "info", "change.flashProductSent");
                    } else {
                        flash(req, "success", "change.flashProductSaved");
                    }
                }
                case "cancelChange" -> {
                    app().changeRequestService().cancel(sellerId, requiredId(req, "requestId"));
                    flash(req, "success", "change.flashCancelled");
                }
                case "archive" -> {
                    app().catalogService().setProductActive(sellerId, productId, false);
                    flash(req, "success", "flash.productArchived");
                }
                case "restore" -> {
                    app().catalogService().setProductActive(sellerId, productId, true);
                    flash(req, "success", "flash.productRestored");
                }
                default -> throw new BusinessException("error.notFound");
            }
            redirect(req, resp, back);
        } catch (ValidationException e) {
            req.setAttribute("errors", e.getFieldErrors());
            req.setAttribute("form", form(req, "batchNumber", "quantity", "expiryAt", "pickupStart", "pickupEnd"));
            req.setAttribute("failedAction", action);
            req.setAttribute("dietCsv", dietParam(req));
            req.setAttribute("failedBatch", req.getParameter("batchId"));
            if ("edit".equals(action)) {
                req.setAttribute("edit", form(req, EDIT_FIELDS));
            }
            req.setAttribute(FLASH, Flash.of("danger", "error.validation"));
            resp.setStatus(422);
            show(req, resp, productId);
        } catch (BusinessException e) {
            failAndRedirect(req, resp, e, back);
        }
    }
}
