package com.sheshbazar.service;

import com.sheshbazar.model.Seller;
import com.sheshbazar.model.Shop;
import com.sheshbazar.model.ShopCategory;
import com.sheshbazar.service.notification.EmailSender;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminAlertServiceTest {

    private static Seller seller(String shopName) {
        Shop shop = new Shop();
        shop.setName(shopName);
        shop.setCategory(ShopCategory.SWEET_SHOP);
        shop.setAddress("House 3, Road 5");
        shop.setArea("Dhanmondi");
        shop.setDistrict("Dhaka");
        Seller s = new Seller();
        s.setFullName("Rina Akter");
        s.setEmail("rina@example.com");
        s.setMobile("01711000099");
        s.setShop(shop);
        return s;
    }

    @Test
    void mailShowsTheDetailsAndBothLinks() {
        String[] m = AdminAlertService.newSellerMail(seller("Rina Sweets"), "https://x.test/seller-approval?t=1.2.abc",
                "https://x.test/admin/seller?id=1");
        assertTrue(m[0].contains("Rina Sweets"));
        for (String part : new String[] {m[1], m[2]}) {
            assertTrue(part.contains("Rina Akter") && part.contains("rina@example.com") && part.contains("01711000099"));
            assertTrue(part.contains("Dhanmondi, Dhaka") && part.contains("Sweet shop"));
            assertTrue(part.contains("seller-approval?t=1.2.abc") && part.contains("/admin/seller?id=1"));
        }
    }

    @Test
    void shopTextCannotInjectHtml() {
        String html = AdminAlertService.newSellerMail(seller("<script>x</script> & Co"), "u", "v")[2];
        assertFalse(html.contains("<script>"));
        assertTrue(html.contains("&lt;script&gt;x&lt;/script&gt; &amp; Co"));
    }

    @Test
    void noMailWithoutProviderOrAddress() {
        assertFalse(new AdminAlertService(EmailSender.DISABLED, "admin@example.com").isEnabled());
        EmailSender on = new EmailSender() {
            @Override public boolean send(String to, String s, String t, String h) { return true; }
            @Override public boolean isEnabled() { return true; }
        };
        assertFalse(new AdminAlertService(on, " ").isEnabled());
        assertTrue(new AdminAlertService(on, "admin@example.com").isEnabled());
    }
}
