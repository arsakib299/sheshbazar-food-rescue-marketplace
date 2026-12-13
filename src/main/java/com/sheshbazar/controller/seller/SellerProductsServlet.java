package com.sheshbazar.controller.seller;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.controller.Flash;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.FoodType;
import com.sheshbazar.model.Product;
import com.sheshbazar.model.ProductCategory;
import com.sheshbazar.util.ImageProcessor;
import com.sheshbazar.util.TimeUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Product list with batch expiry overview, plus the "add product" form with an optional photo. The generous
 * container limit lets the app show its own "photo too large" message (real limit: ImageProcessor.MAX_UPLOAD_BYTES).
 */
@WebServlet("/seller/products")
@MultipartConfig(maxFileSize = 10 * 1024 * 1024, maxRequestSize = 11 * 1024 * 1024, fileSizeThreshold = 512 * 1024)
public class SellerProductsServlet extends BaseServlet {
    private static final String VIEW = "seller/products";
    private static final String[] FIELDS = {"name", "description", "category", "foodType", "unit", "originalPrice", "floorPrice", "barcode",
            "quantity", "expiryAt", "exactAt", "cookedAt", "keptAs", "keptAdjust"};

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        show(req, resp);
    }

    private void show(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("products", app().catalogService().productsWithBatches(currentUser(req).getId()));
        req.setAttribute("categories", ProductCategory.values());
        req.setAttribute("foodTypes", FoodType.values());
        req.setAttribute("cookedNow", TimeUtil.toLocalInput(app().clock().instant()));
        req.setAttribute("buffer", app().settingsService().stopSellingBuffer());
        req.setAttribute("maxImageMb", ImageProcessor.MAX_UPLOAD_BYTES / (1024 * 1024));
        req.setAttribute("maxBytes", ImageProcessor.MAX_UPLOAD_BYTES);
        render(req, resp, VIEW);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Map<String, String> values = form(req, FIELDS);
        values.put("dietaryTags", dietParam(req));
        // Cooked items have their own "set the time myself" field, because both kinds of expiry are on this form.
        boolean cooked = FoodType.COOKED.name().equals(values.get("foodType"));
        Map<String, String> product = new HashMap<>(values);
        if (cooked) {
            product.put("expiryAt", values.get("exactAt"));
        }
        try {
            Product p = app().catalogService().addProduct(currentUser(req).getId(), product, uploadedPhoto(req, false));
            flash(req, "success", "flash.productAdded", p.getName());
            redirect(req, resp, "/seller/product?id=" + p.getId());
        } catch (ValidationException e) {
            Map<String, String> errors = new HashMap<>(e.getFieldErrors());
            if (cooked && errors.containsKey("expiryAt")) {
                errors.put("exactAt", errors.remove("expiryAt"));
            }
            invalid(req, resp, values, errors, Flash.of("danger", "error.validation"));
        } catch (BusinessException e) {
            if (!e.getMessageKey().startsWith("error.image.")) {
                throw e;
            }
            // A rejected photo: keep what the seller typed; the file must be chosen again (browsers clear it).
            invalid(req, resp, values, Map.of("photo", "products.photoAgain"), Flash.of("danger", e.getMessageKey(), e.getArgs()));
        }
    }

    private void invalid(HttpServletRequest req, HttpServletResponse resp, Map<String, String> values,
                         Map<String, String> errors, Flash flash) throws ServletException, IOException {
        req.setAttribute("errors", errors);
        req.setAttribute("form", values);
        req.setAttribute("openForm", true);
        req.setAttribute(FLASH, flash);
        resp.setStatus(422);
        show(req, resp);
    }
}
