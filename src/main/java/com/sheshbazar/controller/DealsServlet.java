package com.sheshbazar.controller;

import com.sheshbazar.model.ListingType;
import com.sheshbazar.model.ProductCategory;
import com.sheshbazar.model.SearchCriteria;
import com.sheshbazar.model.SortOption;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Search, filter (category, type, radius) and sort (nearest, highest discount, expiring soonest). */
@WebServlet("/deals")
public class DealsServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String q = req.getParameter("q");
        if (q != null) {
            q = q.trim();
            if (q.length() > 60) {
                q = q.substring(0, 60);
            }
        }
        int radius = intParam(req, "radius", 0);
        SearchCriteria criteria = new SearchCriteria(q, enumParam(req, "category", ProductCategory.class),
                enumParam(req, "type", ListingType.class), radius == 0 ? null : radius,
                enumParam(req, "sort", SortOption.class), origin(req), null, 60,
                com.sheshbazar.model.DietaryTag.parse(req.getParameter("diet")),
                com.sheshbazar.model.DietaryTag.parse(req.getParameter("free")));
        req.setAttribute("criteria", criteria);
        var results = app().marketplaceService().search(criteria);
        req.setAttribute("results", results);
        boolean map = "map".equals(req.getParameter("view"));
        req.setAttribute("mapView", map);
        if (map) {
            req.setAttribute("pins", com.sheshbazar.service.MarketplaceService.mapPins(results));
        }
        // Same filters, the other view (links keep the search, category, type, distance and sort).
        String query = req.getQueryString() == null ? "" : req.getQueryString().replaceAll("(^|&)view=[^&]*", "");
        query = query.startsWith("&") ? query.substring(1) : query;
        req.setAttribute("listUrl", "/deals" + (query.isEmpty() ? "" : "?" + query));
        req.setAttribute("mapUrl", "/deals?" + (query.isEmpty() ? "" : query + "&") + "view=map");
        req.setAttribute("categories", ProductCategory.values());
        req.setAttribute("sorts", SortOption.values());
        req.setAttribute("radii", SearchCriteria.RADIUS_OPTIONS);
        req.setAttribute("diets", com.sheshbazar.model.DietaryTags.DIETS);
        req.setAttribute("allergens", com.sheshbazar.model.DietaryTags.ALLERGENS);
        render(req, resp, "customer/deals");
    }
}
