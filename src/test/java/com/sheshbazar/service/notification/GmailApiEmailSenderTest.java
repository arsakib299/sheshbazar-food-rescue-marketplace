package com.sheshbazar.service.notification;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GmailApiEmailSenderTest {
    private final GmailApiEmailSender sender = new GmailApiEmailSender("id", "secret", "refresh",
            "site@gmail.com", "SheshBazar", Clock.systemUTC());

    @Test
    void banglaSubjectAndBothBodiesSurviveTheMimeMessage() {
        String mime = sender.mime("rafi@example.com", "শেষবাজার যাচাই কোড: 123456", "কোড 123456", "<p>123456</p>");

        assertTrue(mime.startsWith("From: =?UTF-8?B?"), mime);
        assertTrue(mime.contains(" <site@gmail.com>\r\n"));
        assertTrue(mime.contains("To: <rafi@example.com>\r\n"));
        Matcher subject = Pattern.compile("Subject: =\\?UTF-8\\?B\\?([A-Za-z0-9+/=]+)\\?=").matcher(mime);
        assertTrue(subject.find());
        assertEquals("শেষবাজার যাচাই কোড: 123456",
                new String(Base64.getDecoder().decode(subject.group(1)), StandardCharsets.UTF_8));
        assertTrue(mime.contains("Content-Type: text/plain; charset=UTF-8"));
        assertTrue(mime.contains("Content-Type: text/html; charset=UTF-8"));
        assertTrue(mime.contains(Base64.getEncoder().encodeToString("কোড 123456".getBytes(StandardCharsets.UTF_8))));
        assertFalse(mime.contains("secret") || mime.contains("refresh"), "no credentials inside the message");
    }

    @Test
    void endpointsAreGoogleOverHttps() {
        assertEquals("https", GmailApiEmailSender.TOKEN_ENDPOINT.getScheme());
        assertEquals("oauth2.googleapis.com", GmailApiEmailSender.TOKEN_ENDPOINT.getHost());
        assertEquals("gmail.googleapis.com", GmailApiEmailSender.SEND_ENDPOINT.getHost());
    }
}
