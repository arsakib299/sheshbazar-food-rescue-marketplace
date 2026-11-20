package com.sheshbazar.exception;

/** Unchecked wrapper for SQLException so repositories keep a clean interface. */
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
