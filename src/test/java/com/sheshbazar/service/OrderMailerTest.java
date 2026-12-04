package com.sheshbazar.service;

import com.sheshbazar.model.Money;
import com.sheshbazar.model.Order;
import com.sheshbazar.model.OrderItem;
import com.sheshbazar.model.PaymentType;
import com.sheshbazar.model.PickupWindow;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderMailerTest {

    private static Order order(PaymentType payment, String itemTitle) {
        Order o = new Order();
        o.setId(42);
        o.setPickupCode("482913");
        o.setPaymentType(payment);
        o.setShopName("Ruchi Kitchen");
        o.setShopAddress("Road 2, Dhanmondi");
        o.setCustomerName("Nafis");
        o.setPickupWindow(new PickupWindow(Instant.parse("2026-12-05T11:00:00Z"), Instant.parse("2026-12-05T14:00:00Z")));
        o.addItem(new OrderItem(1, 1L, itemTitle, 2, Money.of("54"), Money.of("90")));
        return o;
    }

    @Test
    void customerGetsTheCodeAndEverythingNeededToCollect() {
        String[] m = OrderMailer.customerMail(order(PaymentType.CASH_ON_PICKUP, "Chicken Roll"), Locale.ENGLISH,
                "https://x.test/customer/order?id=42");
        assertTrue(m[0].contains("#42") && m[0].contains("482913"), m[0]);
        for (String part : new String[] {m[1], m[2]}) {
            assertTrue(part.contains("482913"));
            assertTrue(part.contains("Ruchi Kitchen") && part.contains("Road 2, Dhanmondi"));
            assertTrue(part.contains("Chicken Roll") && part.contains("৳108"));   // 2 x 54
            assertTrue(part.contains("৳72"), "saved 2 x 36");
            assertTrue(part.contains("Pay ৳108 in cash"));
            assertTrue(part.contains("customer/order?id=42"));
        }
    }

    @Test
    void customerMailIsInBanglaOnBanglaPages() {
        String[] m = OrderMailer.customerMail(order(PaymentType.SIMULATED_ONLINE, "চিকেন রোল"), Locale.forLanguageTag("bn"), "u");
        assertTrue(m[0].startsWith("অর্ডার #42"), m[0]);
        assertTrue(m[1].contains("পেমেন্ট হয়ে গেছে"));
    }

    @Test
    void sellerSeesWhatToPrepareButNeverThePickupCode() {
        String[] m = OrderMailer.sellerMail(order(PaymentType.CASH_ON_PICKUP, "Chicken Roll"), "https://x.test/seller/orders");
        assertTrue(m[0].contains("#42"));
        for (String part : m) {
            assertFalse(part.contains("482913"), "the customer shows the code at pickup");
        }
        assertTrue(m[1].contains("2 x Chicken Roll") && m[1].contains("Collect ৳108 in cash"));
    }

    @Test
    void itemNamesCannotInjectHtml() {
        String html = OrderMailer.customerMail(order(PaymentType.CASH_ON_PICKUP, "<b>Roll</b>"), Locale.ENGLISH, "u")[2];
        assertFalse(html.contains("<b>Roll"));
        assertTrue(html.contains("&lt;b&gt;Roll"));
    }
}
