package com.sheshbazar.service;

import com.sheshbazar.service.notification.EmailSender;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OtpServiceTest {
    private static final Instant T0 = Instant.parse("2026-12-04T06:00:00Z");

    private final List<String> inApp = new ArrayList<>();
    private final List<String[]> mails = new ArrayList<>();
    private Instant now = T0;
    private final Clock clock = new Clock() {
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    };

    private EmailSender mailer(boolean accepts) {
        return new EmailSender() {
            @Override public boolean send(String to, String subject, String text, String html) {
                mails.add(new String[] {to, subject, text, html});
                return accepts;
            }
            @Override public boolean isEnabled() { return true; }
        };
    }

    private OtpService otp(EmailSender email) {
        return new OtpService((userId, key, link, args) -> inApp.add(String.valueOf(args[0])), email, clock, false);
    }

    @Test
    void theCodeIsEmailedWhenAProviderIsConfigured() {
        OtpService otp = otp(mailer(true));
        OtpService.Issued issued = otp.issue(7, "rafi@example.com", Locale.ENGLISH);

        assertEquals(OtpService.Channel.EMAIL, issued.channel());
        assertNull(issued.devCode(), "outside dev mode the code is never returned to the page");
        assertTrue(inApp.isEmpty(), "no in-app copy when the e-mail was accepted");
        String[] mail = mails.get(0);
        assertEquals("rafi@example.com", mail[0]);
        String code = mail[1].replaceAll("\\D", "");
        assertEquals(6, code.length(), "subject carries the code: " + mail[1]);
        assertTrue(mail[2].contains(code) && mail[3].contains(code));
        assertTrue(otp.verify(7, code));
    }

    @Test
    void theEmailIsWrittenInTheReadersLanguage() {
        otp(mailer(true)).issue(7, "rafi@example.com", Locale.forLanguageTag("bn"));
        assertTrue(mails.get(0)[1].startsWith("শেষবাজার"), mails.get(0)[1]);
    }

    @Test
    void fallsBackToTheNotificationsWhenEmailFailsOrIsOff() {
        assertEquals(OtpService.Channel.IN_APP, otp(mailer(false)).issue(7, "rafi@example.com", Locale.ENGLISH).channel());
        assertEquals(1, inApp.size());
        assertEquals(OtpService.Channel.IN_APP, otp(EmailSender.DISABLED).issue(8, "rafi@example.com", Locale.ENGLISH).channel());
        assertEquals(2, inApp.size());
    }

    @Test
    void theCodeStaysPendingUntilItIsUsedOrExpires() {
        OtpService otp = otp(EmailSender.DISABLED);
        assertFalse(otp.hasPending(7));
        otp.issue(7, "rafi@example.com", Locale.ENGLISH);
        assertTrue(otp.hasPending(7), "coming back to the page keeps the code box");

        now = T0.plus(Duration.ofMinutes(9));
        assertTrue(otp.verify(7, inApp.get(0)));
        assertFalse(otp.hasPending(7), "a used code is gone");
    }

    @Test
    void anExpiredOrOverTriedCodeIsNoLongerPending() {
        OtpService otp = otp(EmailSender.DISABLED);
        otp.issue(7, "a@example.com", Locale.ENGLISH);
        now = T0.plus(Duration.ofMinutes(11));
        assertFalse(otp.hasPending(7));

        otp.issue(8, "b@example.com", Locale.ENGLISH);
        for (int i = 0; i < 5; i++) {
            assertFalse(otp.verify(8, "wrong!"));
        }
        assertFalse(otp.hasPending(8));
    }
}
