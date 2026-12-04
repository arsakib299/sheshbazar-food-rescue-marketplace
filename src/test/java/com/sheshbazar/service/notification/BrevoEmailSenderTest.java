package com.sheshbazar.service.notification;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BrevoEmailSenderTest {

    @Test
    void requestBodyIsBrevoJsonWithEverythingEscaped() {
        BrevoEmailSender sender = new BrevoEmailSender("secret-key", "shop@example.com", "Shesh \"Bazar\"");
        String body = sender.body("rafi@example.com", "Code: 123456", "Line 1\nLine 2", "<p>123456</p>");

        assertEquals("{\"sender\":{\"name\":\"Shesh \\\"Bazar\\\"\",\"email\":\"shop@example.com\"},"
                + "\"to\":[{\"email\":\"rafi@example.com\"}],"
                + "\"subject\":\"Code: 123456\","
                + "\"textContent\":\"Line 1\\nLine 2\","
                + "\"htmlContent\":\"\\u003cp\\u003e123456\\u003c/p\\u003e\"}", body);
        assertFalse(body.contains("secret-key"), "the API key travels in a header, never in the body");
        assertTrue(sender.isEnabled());
        assertEquals("https", BrevoEmailSender.ENDPOINT.getScheme());
    }
}
