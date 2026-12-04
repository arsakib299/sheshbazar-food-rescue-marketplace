package com.sheshbazar.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.OptionalLong;

/**
 * Signed, expiring links for one action on one record, e.g. "approve seller 42" from the admin's e-mail.
 * Token = {@code id.expiryEpochSeconds.HMAC-SHA256(action:id:expiry)}: it cannot be forged or changed to another id
 * without the server secret, and it stops working after its expiry. Opening the link never acts by itself: the page
 * asks for a button press (POST), so mail scanners that open links cannot trigger the action.
 */
public final class ActionTokens {
    private final byte[] key;
    private final Clock clock;

    public ActionTokens(byte[] key, Clock clock) {
        this.key = key.clone();
        this.clock = clock;
    }

    /** Key from a configured secret, or (when none is set) derived from another server-only secret. */
    public static byte[] keyFrom(String secret) {
        try {
            return MessageDigest.getInstance("SHA-256")
                    .digest(("sheshbazar-action-tokens:" + secret).getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    public String create(String action, long id, Duration validFor) {
        long expiry = clock.instant().plus(validFor).getEpochSecond();
        return id + "." + expiry + "." + sign(action, id, expiry);
    }

    /** The id the token was made for, if it is genuine, for this action and not expired. */
    public OptionalLong verify(String action, String token) {
        if (token == null) {
            return OptionalLong.empty();
        }
        String[] parts = token.trim().split("\\.");
        if (parts.length != 3) {
            return OptionalLong.empty();
        }
        try {
            long id = Long.parseLong(parts[0]);
            long expiry = Long.parseLong(parts[1]);
            boolean genuine = MessageDigest.isEqual(sign(action, id, expiry).getBytes(StandardCharsets.US_ASCII),
                    parts[2].getBytes(StandardCharsets.US_ASCII));
            boolean current = clock.instant().isBefore(Instant.ofEpochSecond(expiry));
            return genuine && current ? OptionalLong.of(id) : OptionalLong.empty();
        } catch (NumberFormatException e) {
            return OptionalLong.empty();
        }
    }

    private String sign(String action, long id, long expiry) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            byte[] sig = mac.doFinal((action + ":" + id + ":" + expiry).getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(sig);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
