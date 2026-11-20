package com.sheshbazar.exception;

/** Requested record does not exist or is not visible to the current user. */
public class NotFoundException extends BusinessException {
    public NotFoundException() {
        super("error.notFound");
    }
}
