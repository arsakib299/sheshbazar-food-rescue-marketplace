package com.sheshbazar.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PushServiceTest {

    @Test
    void onlyRealBrowserPushServicesAreContacted() {
        assertTrue(PushService.validEndpoint("https://fcm.googleapis.com/fcm/send/abc:def"));
        assertTrue(PushService.validEndpoint("https://updates.push.services.mozilla.com/wpush/v2/xyz"));
        assertTrue(PushService.validEndpoint("https://web.push.apple.com/QGx"));
        assertTrue(PushService.validEndpoint("https://wns2-par02p.notify.windows.com/w/?token=x"));
        assertFalse(PushService.validEndpoint("http://fcm.googleapis.com/fcm/send/abc"), "https only");
        assertFalse(PushService.validEndpoint("https://evil.example/fcm.googleapis.com"));
        assertFalse(PushService.validEndpoint("https://fcm.googleapis.com.evil.example/x"));
        assertFalse(PushService.validEndpoint("https://localhost:8080/x"));
        assertFalse(PushService.validEndpoint("https://fcm.googleapis.com:8443/x"), "no custom ports");
        assertFalse(PushService.validEndpoint(null));
    }

    @Test
    void messagesAreRenderedInTheDeviceLanguage() {
        String en = PushService.payload("en", "notify.newOrder", "/seller/orders", "42\u001F3");
        assertEquals("{\"title\":\"SheshBazar\",\"body\":\"New order #42 with 3 item(s) is ready for pickup.\",\"url\":\"/seller/orders\"}", en);
        String bn = PushService.payload("bn", "notify.newOrder", "//evil.example", "42\u001F3");
        assertTrue(bn.startsWith("{\"title\":\"শেষবাজার\""));
        assertTrue(bn.endsWith("\"url\":\"/account/notifications\"}"), "only links inside the site");
        assertTrue(PushService.payload("en", "no.such.key", null, null).contains("You have a new notification"));
    }
}
