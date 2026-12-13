package com.sheshbazar.controller;

import com.sheshbazar.exception.NotFoundException;
import com.sheshbazar.model.Shop;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Locale;

/** For e-mails: a map picture of a verified shop, and a short link that opens directions to it. */
@WebServlet({"/map/shop", "/map/directions"})
public class ShopMapServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Shop shop = app().shopService().shopById(requiredId(req, "id"));
        if (!shop.isVerified() || shop.getLocation() == null) {
            throw new NotFoundException();
        }
        if ("/map/directions".equals(req.getServletPath())) {
            resp.sendRedirect(String.format(Locale.ROOT, "https://www.google.com/maps/dir/?api=1&destination=%.6f,%.6f",
                    shop.getLocation().getLat(), shop.getLocation().getLon()));
            return;
        }
        byte[] png = app().shopMapService().png(shop.getLocation());
        if (png == null) {
            resp.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            return;
        }
        resp.setHeader("Cache-Control", "public, max-age=86400");
        resp.setCharacterEncoding((String) null);
        resp.setContentType("image/png");
        resp.setContentLength(png.length);
        resp.getOutputStream().write(png);
    }
}
