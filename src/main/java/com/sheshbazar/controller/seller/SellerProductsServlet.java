package com.sheshbazar.controller.seller;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.FoodType;
import com.sheshbazar.model.Product;
import com.sheshbazar.model.ProductCategory;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

/** Product list with batch expiry overview, plus the "add product" form. */
@WebServlet("/seller/products")
public class SellerProductsServlet extends BaseServlet {
    private static final String VIEW = "seller/products";
    private static final String[] FIELDS = {"name", "description", "category", "foodType", "unit", "originalPrice", "floorPrice"};

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        show(req, resp);
    }

    private void show(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("products", app().catalogService().productsWithBatches(currentUser(req).getId()));
        req.setAttribute("categories", ProductCategory.values());
        req.setAttribute("foodTypes", FoodType.values());
        req.setAttribute("buffer", app().settingsService().stopSellingBuffer());
        render(req, resp, VIEW);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Map<String, String> values = form(req, FIELDS);
        try {
            Product p = app().catalogService().addProduct(currentUser(req).getId(), values);
            flash(req, "success", "flash.productAdded", p.getName());
            redirect(req, resp, "/seller/product?id=" + p.getId());
        } catch (ValidationException e) {
            req.setAttribute("errors", e.getFieldErrors());
            req.setAttribute("form", values);
            req.setAttribute("openForm", true);
            req.setAttribute(FLASH, com.sheshbazar.controller.Flash.of("danger", "error.validation"));
            resp.setStatus(422);
            show(req, resp);
        }
    }
}
