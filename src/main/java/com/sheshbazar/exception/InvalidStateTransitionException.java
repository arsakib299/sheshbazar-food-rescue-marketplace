package com.sheshbazar.exception;

/** Custom exception: a State-pattern transition that is not allowed, e.g. COMPLETED to HELD. */
public class InvalidStateTransitionException extends BusinessException {
    private final String from;
    private final String to;

    public InvalidStateTransitionException(String from, String to) {
        super("error.invalidTransition", from, to);
        this.from = from;
        this.to = to;
    }

    public String getFrom() {
        return from;
    }

    public String getTo() {
        return to;
    }
}
