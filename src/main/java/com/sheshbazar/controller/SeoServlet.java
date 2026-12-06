package com.sheshbazar.controller;

import com.sheshbazar.model.Listing;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * robots.txt (keeps search engines out of the account, seller and admin areas) and sitemap.xml (public pages,
 * approved shops and the deals on sale now), so Google finds every shop and deal.
 */
@WebServlet({"/robots.txt", "/sitemap.xml"})
public class SeoServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String base = siteBase(req);
        resp.setHeader("Cache-Control", "public, max-age=3600");
        if (req.getServletPath().equals("/robots.txt")) {
            resp.setContentType("text/plain;charset=UTF-8");
            PrintWriter w = resp.getWriter();
            w.println("User-agent: *");
            for (String p : new String[] {"/admin", "/seller/", "/customer/", "/account/", "/cart", "/checkout",
                    "/verify-email", "/forgot-password", "/seller-approval", "/unsubscribe", "/r/", "/api/", "/healthz"}) {
                w.println("Disallow: " + p);
            }
            w.println("Allow: /");
            w.println();
            w.println("Sitemap: " + base + "/sitemap.xml");
            return;
        }
        Set<String> urls = new LinkedHashSet<>();
        for (String p : new String[] {"/", "/home", "/deals", "/deals?type=RESCUE_BOX", "/help", "/terms", "/privacy",
                "/for-shops", "/register", "/register/seller"}) {
            urls.add(base + p);
        }
        for (long shopId : app().marketplaceService().publicShopIds()) {
            urls.add(base + "/shop?id=" + shopId);
        }
        for (Listing l : app().marketplaceService().search(new com.sheshbazar.model.SearchCriteria(
                null, null, null, null, com.sheshbazar.model.SortOption.EXPIRING, null, null, 200))) {
            urls.add(base + "/listing?id=" + l.getId());
        }
        resp.setContentType("application/xml;charset=UTF-8");
        PrintWriter w = resp.getWriter();
        w.println("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
        w.println("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">");
        for (String u : urls) {
            w.println("  <url><loc>" + u.replace("&", "&amp;") + "</loc></url>");
        }
        w.println("</urlset>");
    }
}
