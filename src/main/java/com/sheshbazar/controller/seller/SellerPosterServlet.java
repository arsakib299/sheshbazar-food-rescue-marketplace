package com.sheshbazar.controller.seller;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.util.QrCode;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * The shop's printable A4 poster for the counter or window: shop name, a QR code that opens the shop's page with
 * today's deals, and three steps telling customers how it works. Print it or save it as PDF from the browser.
 */
@WebServlet("/seller/poster")
public class SellerPosterServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        var shop = app().shopService().shopOf(currentUser(req).getId());
        String link = siteBase(req) + "/shop?id=" + shop.getId();
        req.setAttribute("shop", shop);
        req.setAttribute("shopLink", link);
        req.setAttribute("shopLinkShort", link.replaceFirst("^https?://", ""));
        req.setAttribute("qr", QrCode.of(link));
        app().onboardingService().posterOpened(currentUser(req).getId());
        render(req, resp, "seller/poster");
    }
}
