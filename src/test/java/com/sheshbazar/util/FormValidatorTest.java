package com.sheshbazar.util;

import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.Money;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FormValidatorTest {

    @Test
    void normalisesBangladeshiMobileNumbers() {
        assertEquals("01712345678", FormValidator.normalizeMobile("+8801712345678"));
        assertEquals("01712345678", FormValidator.normalizeMobile("01712-345 678"));
        assertEquals("01712345678", FormValidator.normalizeMobile("8801712345678"));
        FormValidator v = new FormValidator();
        v.mobile("mobile", "01212345678");
        assertTrue(v.hasErrors(), "operator digit 2 is not valid");
    }

    @Test
    void collectsAllFieldErrorsAtOnce() {
        FormValidator v = new FormValidator();
        v.required("name", "  ", 10);
        v.email("email", "not-an-email");
        v.password("password", "short", "short");
        ValidationException e = assertThrows(ValidationException.class, v::throwIfInvalid);
        assertEquals("validation.required", e.getFieldErrors().get("name"));
        assertEquals("validation.email", e.getFieldErrors().get("email"));
        assertEquals("validation.passwordLength", e.getFieldErrors().get("password"));
    }

    @Test
    void passwordMismatchIsReportedOnConfirmField() {
        FormValidator v = new FormValidator();
        v.password("password", "longenough1", "longenough2");
        ValidationException e = assertThrows(ValidationException.class, v::throwIfInvalid);
        assertEquals("validation.passwordMatch", e.getFieldErrors().get("confirmPassword"));
    }

    @Test
    void moneyRejectsNegativeZeroAndTooManyDecimals() {
        FormValidator v = new FormValidator();
        assertEquals(Money.of("12.5"), v.money("a", "12.50", false));
        assertNull(v.money("b", "-1", false));
        assertNull(v.money("c", "0", false));
        assertNull(v.money("d", "1.005", false));
        assertNull(v.money("e", "abc", true));
        assertEquals(Money.ZERO, new FormValidator().money("f", "0", true));
    }

    @Test
    void dateTimeIsParsedInDhakaTime() {
        FormValidator v = new FormValidator();
        Instant i = v.dateTime("t", "2026-01-01T06:00");
        assertEquals(Instant.parse("2026-01-01T00:00:00Z"), i);
        assertFalse(v.hasErrors());
        new FormValidator().dateTime("t", "tomorrow");
    }

    @Test
    void enumAndRangeValidation() {
        FormValidator v = new FormValidator();
        assertNull(v.enumValue("e", com.sheshbazar.model.FoodType.class, "PIZZA"));
        v.intRange("n", "0", 1, 5);
        assertTrue(v.hasErrors());
    }
}
