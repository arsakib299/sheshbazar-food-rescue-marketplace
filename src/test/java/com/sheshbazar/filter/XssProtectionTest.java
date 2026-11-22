package com.sheshbazar.filter;

import com.sheshbazar.util.ViewFunctions;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Message arguments are escaped, and the Content-Security-Policy allows only the CDN files the pages use. */
class XssProtectionTest {

    @Test
    void textArgumentsAreHtmlEscaped() {
        String shopName = "<script src=https://cdn.jsdelivr.net/npm/x/a.js></script>'\"&";
        assertEquals("&lt;script src=https://cdn.jsdelivr.net/npm/x/a.js&gt;&lt;/script&gt;&#039;&#034;&amp;",
                ViewFunctions.arg(shopName));
        assertEquals("Golden Crust Bakery", ViewFunctions.arg("Golden Crust Bakery"));
        assertEquals("রহিম & সন্স", ViewFunctions.escapeHtml("রহিম & সন্স").replace("&amp;", "&"));
        assertEquals("", ViewFunctions.escapeHtml(null));
    }

    @Test
    void numbersStayNumbersSoTheyKeepTheLanguageDigits() {
        Integer minutes = 14;
        assertSame(minutes, ViewFunctions.arg(minutes));
        assertEquals(null, ViewFunctions.arg(null));
    }

    @Test
    void policyNeverAllowsTheWholeCdn() {
        String csp = SecurityHeadersFilter.policy("https://tile.openstreetmap.org");
        assertFalse(Pattern.compile("https://cdn\\.jsdelivr\\.net(\\s|;|$)").matcher(csp).find(), csp);
        assertTrue(csp.contains("script-src 'self' https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js "
                + "https://cdn.jsdelivr.net/npm/leaflet@1.9.4/dist/leaflet.js;"), csp);
        assertTrue(csp.contains("object-src 'none'"));
        assertTrue(csp.contains("img-src 'self' data: https://tile.openstreetmap.org"));
    }

    /** Every CDN file page.tag loads must still be allowed, or the site would lose its styles, icons or map. */
    @Test
    void everyCdnFileThePagesLoadIsAllowed() throws Exception {
        String page = Files.readString(Path.of("src/main/webapp/WEB-INF/tags/page.tag"), StandardCharsets.UTF_8);
        String csp = SecurityHeadersFilter.policy("https://tile.openstreetmap.org");
        Matcher m = Pattern.compile("<(script|link)[^>]+(?:src|href)=\"(https://cdn\\.jsdelivr\\.net/[^\"]+)\"").matcher(page);
        int found = 0;
        while (m.find()) {
            found++;
            String url = m.group(2);
            String directive = m.group(1).equals("script") ? "script-src" : "style-src";
            String sources = csp.substring(csp.indexOf(directive)).split(";")[0];
            boolean allowed = false;
            for (String src : sources.split(" ")) {
                allowed |= src.endsWith("/") ? url.startsWith(src) : url.equals(src);
            }
            assertTrue(allowed, url + " is not allowed by " + directive);
        }
        assertEquals(5, found, "page.tag CDN references");
    }
}
