package com.sheshbazar.util;

import java.security.SecureRandom;
import java.util.HexFormat;

/** Cryptographically random codes: pickup codes, OTPs, CSRF tokens and payment references. */
public final class SecureCodes {
    private static final SecureRandom RANDOM = new SecureRandom();

    private SecureCodes() {
    }

    /** A zero-padded numeric code, e.g. 6 digits for pickup codes and OTPs. */
    public static String digits(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(RANDOM.nextInt(10));
        }
        return sb.toString();
    }

    public static String token(int bytes) {
        byte[] buf = new byte[bytes];
        RANDOM.nextBytes(buf);
        return HexFormat.of().formatHex(buf);
    }
}
