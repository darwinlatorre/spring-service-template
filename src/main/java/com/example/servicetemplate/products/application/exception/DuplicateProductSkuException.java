package com.example.servicetemplate.products.application.exception;

/**
 * A product cannot be created because its SKU is already reserved. The original
 * failure is retained for diagnostics; the message describes only the SKU
 * conflict.
 */
public final class DuplicateProductSkuException extends RuntimeException {
    public DuplicateProductSkuException(Throwable cause) {
        super("A product with this SKU already exists.", cause);
    }
}
