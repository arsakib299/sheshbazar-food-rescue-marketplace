package com.sheshbazar.controller.seller;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.controller.Flash;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.FoodType;
import com.sheshbazar.model.ProductCategory;
import com.sheshbazar.model.RescueBoxListing;
import com.sheshbazar.util.TimeUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/** Create a Rescue Box: fixed-price surprise bundle with a declared minimum value, a count and a pickup window. */
@WebServlet("/seller/rescue-box")
public class SellerRescueBoxServlet extends BaseServlet {
    private static final String VIEW = "seller/rescue-box";
    private static final String[] FIELDS = {"title", "description", "category", "foodType", "boxPrice", "minValue",
            "count", "pickupStart", "pickupEnd"};

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Instant now = app().clock().instant();
        Map<String, String> defaults = new HashMap<>();
        defaults.put("count", "5");
        defaults.put("pickupStart", TimeUtil.toLocalInput(now.plus(Duration.ofHours(1))));
        defaults.put("pickupEnd", TimeUtil.toLocalInput(now.plus(Duration.ofHours(4))));
        req.setAttribute("form", defaults);
        show(req, resp);
    }

    private void show(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("categories", ProductCategory.values());
        req.setAttribute("foodTypes", FoodType.values());
        render(req, resp, VIEW);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Map<String, String> values = form(req, FIELDS);
        values.put("dietaryTags", dietParam(req));
        try {
            RescueBoxListing box = app().listingService().createRescueBox(currentUser(req).getId(), values);
            if ("on".equals(req.getParameter("repeat"))) {
                app().boxScheduleService().repeatDaily(currentUser(req).getId(), values);
                flash(req, "success", "box.dailySaved");
            } else {
                flash(req, "success", "flash.boxCreated");
            }
            alertFollowers(req, currentUser(req).getId(), box.getId(), box.getTitle());
            redirect(req, resp, "/seller/listing?id=" + box.getId());
        } catch (ValidationException e) {
            req.setAttribute("errors", e.getFieldErrors());
            req.setAttribute("form", values);
            req.setAttribute(FLASH, Flash.of("danger", "error.validation"));
            resp.setStatus(422);
            show(req, resp);
        } catch (BusinessException e) {
            failAndRedirect(req, resp, e, "/seller/rescue-box");
        }
    }
}
