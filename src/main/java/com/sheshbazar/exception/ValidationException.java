package com.sheshbazar.exception;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Collects field-level validation errors (field name to message key) for inline form feedback. */
public class ValidationException extends BusinessException {
    private final Map<String, String> fieldErrors;

    public ValidationException(Map<String, String> fieldErrors) {
        super("error.validation");
        this.fieldErrors = Collections.unmodifiableMap(new LinkedHashMap<>(fieldErrors));
    }

    public static ValidationException of(String field, String messageKey) {
        return new ValidationException(Map.of(field, messageKey));
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }
}
