package com.sheshbazar.util;

import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.Money;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Server-side input validation. Collects every field error (field to i18n key) and throws a single
 * {@link ValidationException} so the form can show all problems inline at once.
 */
public final class FormValidator {
    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    /** Bangladeshi mobile numbers: 01 followed by operator digit 3-9 and 8 digits. */
    private static final Pattern BD_MOBILE = Pattern.compile("^01[3-9]\\d{8}$");

    private final Map<String, String> errors = new LinkedHashMap<>();

    public String required(String field, String value, int maxLength) {
        String v = value == null ? "" : value.trim();
        if (v.isEmpty()) {
            reject(field, "validation.required");
        } else if (v.length() > maxLength) {
            reject(field, "validation.tooLong");
        }
        return v;
    }

    public String optional(String field, String value, int maxLength) {
        String v = value == null ? "" : value.trim();
        if (v.length() > maxLength) {
            reject(field, "validation.tooLong");
        }
        return v.isEmpty() ? null : v;
    }

    public String email(String field, String value) {
        String v = required(field, value, 150).toLowerCase(Locale.ROOT);
        if (!v.isEmpty() && !EMAIL.matcher(v).matches()) {
            reject(field, "validation.email");
        }
        return v;
    }

    public String mobile(String field, String value) {
        String v = normalizeMobile(value);
        if (v.isEmpty()) {
            reject(field, "validation.required");
        } else if (!BD_MOBILE.matcher(v).matches()) {
            reject(field, "validation.mobile");
        }
        return v;
    }

    /** Accepts "+8801712345678", "01712-345678" etc. and returns "01712345678". */
    public static String normalizeMobile(String value) {
        if (value == null) {
            return "";
        }
        String digits = value.replaceAll("[\\s-]", "");
        if (digits.startsWith("+88")) {
            digits = digits.substring(3);
        } else if (digits.startsWith("88") && digits.length() == 13) {
            digits = digits.substring(2);
        }
        return digits;
    }

    public String password(String field, String password, String confirm) {
        String p = password == null ? "" : password;
        if (p.length() < 8) {
            reject(field, "validation.passwordLength");
        } else if (p.length() > 100) {
            reject(field, "validation.tooLong");
        } else if (!p.equals(confirm)) {
            reject("confirmPassword", "validation.passwordMatch");
        }
        return p;
    }

    public Money money(String field, String value, boolean allowZero) {
        try {
            BigDecimal amount = new BigDecimal(value == null ? "" : value.trim());
            if (amount.signum() < 0 || (!allowZero && amount.signum() == 0)
                    || amount.compareTo(BigDecimal.valueOf(1_000_000)) > 0 || amount.scale() > 2) {
                reject(field, "validation.amount");
                return null;
            }
            return Money.of(amount);
        } catch (NumberFormatException e) {
            reject(field, "validation.amount");
            return null;
        }
    }

    public int intRange(String field, String value, int min, int max) {
        try {
            int v = Integer.parseInt(value == null ? "" : value.trim());
            if (v < min || v > max) {
                reject(field, "validation.range");
            }
            return v;
        } catch (NumberFormatException e) {
            reject(field, "validation.number");
            return min;
        }
    }

    public Instant dateTime(String field, String value) {
        return TimeUtil.parseLocalInput(value).orElseGet(() -> {
            reject(field, "validation.dateTime");
            return null;
        });
    }

    public <E extends Enum<E>> E enumValue(String field, Class<E> type, String value) {
        try {
            return Enum.valueOf(type, value == null ? "" : value.trim());
        } catch (IllegalArgumentException e) {
            reject(field, "validation.choice");
            return null;
        }
    }

    public Double optionalCoordinate(String field, String value, double min, double max) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            double v = Double.parseDouble(value.trim());
            if (v < min || v > max) {
                reject(field, "validation.range");
                return null;
            }
            return v;
        } catch (NumberFormatException e) {
            reject(field, "validation.number");
            return null;
        }
    }

    /** Dietary tags from a comma-separated list of ticked boxes; contradicting choices are rejected. */
    public com.sheshbazar.model.DietaryTags dietaryTags(String field, String csv) {
        try {
            return com.sheshbazar.model.DietaryTags.fromParams(csv == null || csv.isBlank() ? null : csv.split(","));
        } catch (IllegalArgumentException e) {
            reject(field, e.getMessage());
            return com.sheshbazar.model.DietaryTags.NONE;
        }
    }

    public void reject(String field, String messageKey) {
        errors.putIfAbsent(field, messageKey);
    }

    public boolean hasErrors() {
        return !errors.isEmpty();
    }

    public void throwIfInvalid() {
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }
}
