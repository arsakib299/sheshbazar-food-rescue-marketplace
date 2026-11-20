package com.sheshbazar.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {

    @Test
    void hashVerifiesAndIsSalted() {
        String a = PasswordHasher.hash("correct horse");
        String b = PasswordHasher.hash("correct horse");
        assertNotEquals(a, b);
        assertTrue(a.startsWith("pbkdf2$"));
        assertTrue(PasswordHasher.verify("correct horse", a));
        assertFalse(PasswordHasher.verify("wrong", a));
    }

    @Test
    void malformedHashesNeverVerify() {
        assertFalse(PasswordHasher.verify("x", "md5$abc"));
        assertFalse(PasswordHasher.verify("x", null));
        assertFalse(PasswordHasher.verify(null, "pbkdf2$1$AA==$AA=="));
    }
}
