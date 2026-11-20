package com.sheshbazar.exception;

/** Custom exception: thrown when someone tries to sell or reserve an expired or unsafe batch. */
public class ExpiredBatchException extends BusinessException {
    public ExpiredBatchException(String itemTitle) {
        super("error.expired", itemTitle);
    }
}
