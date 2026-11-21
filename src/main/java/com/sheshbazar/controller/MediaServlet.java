package com.sheshbazar.controller;

import com.sheshbazar.exception.NotFoundException;
import com.sheshbazar.model.ProductImage;
import com.sheshbazar.model.SessionUser;
import com.sheshbazar.model.Shop;
import com.sheshbazar.model.ShopImage;
import com.sheshbazar.model.ShopImageKind;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.Instant;
import java.util.Optional;

/**
 * Serves pictures stored in the database: shop logos and cover photos (/media/shop?id=1&amp;kind=logo) and
 * product photos (/media/product?id=7). Pictures of verified shops are public; others only for the owner and admins.
 */
@WebServlet({"/media/shop", "/media/product"})
public class MediaServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id;
        try {
            id = Long.parseLong(req.getParameter("id"));
        } catch (NumberFormatException e) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        if ("/media/product".equals(req.getServletPath())) {
            Optional<Long> shopId = app().catalogService().shopIdOf(id);
            Optional<ProductImage> found = shopId.isPresent() && mayView(req, shopId.get())
                    ? app().catalogService().image(id) : Optional.empty();
            if (found.isEmpty()) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            ProductImage image = found.get();
            send(req, resp, "p" + id, image.updatedAt(), image.contentType(), image.data());
            return;
        }
        ShopImageKind kind = ShopImageKind.parse(req.getParameter("kind"));
        Optional<ShopImage> found = mayView(req, id) ? app().shopService().image(id, kind) : Optional.empty();
        if (found.isEmpty()) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        ShopImage image = found.get();
        send(req, resp, id + "-" + kind.name(), image.updatedAt(), image.contentType(), image.data());
    }

    private static void send(HttpServletRequest req, HttpServletResponse resp, String key, Instant updatedAt,
                             String contentType, byte[] data) throws IOException {
        String etag = "\"" + key + "-" + updatedAt.toEpochMilli() + "\"";
        // Pages add ?v=<updated time> so a new upload gets a new URL; the ETag covers plain URLs.
        resp.setHeader("Cache-Control", req.getParameter("v") != null ? "private, max-age=604800" : "no-cache");
        resp.setHeader("ETag", etag);
        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.setHeader("Content-Disposition", "inline");
        if (etag.equals(req.getHeader("If-None-Match"))) {
            resp.setStatus(HttpServletResponse.SC_NOT_MODIFIED);
            return;
        }
        // The site-wide UTF-8 filter would otherwise add ";charset=UTF-8" to the image type.
        resp.setCharacterEncoding((String) null);
        resp.setContentType(contentType);
        resp.setContentLength(data.length);
        resp.getOutputStream().write(data);
    }

    /** Pictures of verified shops are public; others only for the owner and admins (pending review). */
    private boolean mayView(HttpServletRequest req, long shopId) {
        Shop shop;
        try {
            shop = app().shopService().shopById(shopId);
        } catch (NotFoundException e) {
            return false;
        }
        if (shop.isVerified()) {
            return true;
        }
        SessionUser me = currentUser(req);
        return me != null && (me.isAdmin() || me.getId() == shop.getSellerId());
    }
}
