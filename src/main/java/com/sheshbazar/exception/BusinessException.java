package com.sheshbazar.exception;

/**
 * Base class for rule violations that should be shown to the user.
 * Carries an i18n message key instead of hard-coded text (Inheritance: superclass of all custom exceptions).
 */
public class BusinessException extends RuntimeException {
    private final String messageKey;
    private final transient Object[] args;

    public BusinessException(String messageKey, Object... args) {
        super(messageKey);
        this.messageKey = messageKey;
        this.args = args == null ? new Object[0] : args.clone();
    }

    public String getMessageKey() {
        return messageKey;
    }

    public Object[] getArgs() {
        return args.clone();
    }
}
