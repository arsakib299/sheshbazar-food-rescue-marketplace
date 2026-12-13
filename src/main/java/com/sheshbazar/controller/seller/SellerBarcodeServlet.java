package com.sheshbazar.controller.seller;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.service.BarcodeService;
import com.sheshbazar.util.Json;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** JSON for the barcode scanner on the product page: what we know about a barcode. */
@WebServlet("/seller/barcode")
public class SellerBarcodeServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        BarcodeService.Found f = app().barcodeService().find(currentUser(req).getId(), req.getParameter("code"));
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        if (f == null) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write("{\"source\":\"INVALID\"}");
            return;
        }
        resp.getWriter().write("{\"source\":" + Json.str(f.source().name()) + ",\"id\":" + f.productId()
                + ",\"name\":" + text(f.name()) + ",\"unit\":" + text(f.unit())
                + ",\"category\":" + text(f.category() == null ? null : f.category().name())
                + ",\"foodType\":" + text(f.type() == null ? null : f.type().name()) + "}");
    }

    private static String text(String s) {
        return s == null ? "null" : Json.str(s);
    }
}
