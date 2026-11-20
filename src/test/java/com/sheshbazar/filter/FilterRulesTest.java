package com.sheshbazar.filter;

import com.sheshbazar.controller.BaseServlet;
import com.sheshbazar.model.Role;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class FilterRulesTest {

    @Test
    void rolesAreRequiredByUrlPrefix() {
        assertEquals(Role.ADMIN, AuthFilter.requiredRole("/admin/clock"));
        assertEquals(Role.SELLER, AuthFilter.requiredRole("/seller/orders"));
        assertEquals(Role.CUSTOMER, AuthFilter.requiredRole("/customer/order"));
        assertEquals(Role.CUSTOMER, AuthFilter.requiredRole("/checkout"));
        assertNull(AuthFilter.requiredRole("/admin-login"), "admin login page itself is public");
        assertNull(AuthFilter.requiredRole("/register/seller"));
        assertNull(AuthFilter.requiredRole("/home"));
    }

    @Test
    void languageSwitchKeepsOtherQueryParameters() {
        assertEquals("", ViewContextFilter.queryWithoutLang(null));
        assertEquals("q=milk&sort=DISCOUNT&", ViewContextFilter.queryWithoutLang("q=milk&lang=bn&sort=DISCOUNT"));
        assertEquals("", ViewContextFilter.queryWithoutLang("lang=en"));
    }

    @Test
    void postLoginRedirectRejectsExternalTargets() {
        assertEquals("/checkout", Probe.next("/checkout"));
        assertEquals("/home", Probe.next("//evil.example"));
        assertEquals("/home", Probe.next("https://evil.example"));
        assertEquals("/home", Probe.next("/\\evil.example"));
        assertEquals("/home", Probe.next(null));
    }

    /** Exposes the protected static helper for the test. */
    private static final class Probe extends BaseServlet {
        static String next(String n) {
            return safeNext(n, "/home");
        }
    }
}
