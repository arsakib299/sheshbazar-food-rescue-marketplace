package com.sheshbazar.exception;

/** Custom exception: requested quantity is larger than the remaining stock. */
public class InsufficientStockException extends BusinessException {
    public InsufficientStockException(String itemTitle) {
        super("error.stock", itemTitle);
    }
}
