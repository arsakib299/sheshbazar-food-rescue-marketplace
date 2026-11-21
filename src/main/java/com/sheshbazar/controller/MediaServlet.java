package com.sheshbazar.controller;

import com.sheshbazar.exception.NotFoundException;
import com.sheshbazar.model.SessionUser;
import com.sheshbazar.model.Shop;
import com.sheshbazar.model.ShopImage;
import com.sheshbazar.model.ShopImageKind;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Optional;

/** Serves shop logos and cover photos stored in the database: /media/shop?id=1&kind=logo. */
@WebServlet("/media/shop")
public class MediaServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        ShopImageKind kind = ShopImageKind.parse(req.getParameter("kind"));
        long shopId;
        try {
            shopId = Long.parseLong(req.getParameter("id"));
        } catch (NumberFormatException e) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        Optional<ShopImage> found = mayView(req, shopId) ? app().shopService().image(shopId, kind) : Optional.empty();
        if (found.isEmpty()) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        ShopImage image = found.get();
        String etag = "\"" + shopId + "-" + kind.name() + "-" + image.updatedAt().toEpochMilli() + "\"";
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
        resp.setContentType(image.contentType());
        resp.setContentLength(image.data().length);
        resp.getOutputStream().write(image.data());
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
