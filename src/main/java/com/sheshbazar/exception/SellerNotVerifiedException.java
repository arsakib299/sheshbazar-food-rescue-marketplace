package com.sheshbazar.exception;

/** Custom exception: an unverified seller tried to publish. */
public class SellerNotVerifiedException extends BusinessException {
    public SellerNotVerifiedException() {
        super("error.sellerNotVerified");
    }
}
