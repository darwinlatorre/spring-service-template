package com.example.servicetemplate.products.application.exception;

import java.util.UUID;

/** Another request changed the product after it was read. */
public final class StaleProductVersionException extends RuntimeException {
    public StaleProductVersionException(UUID id) {
        this(id, null);
    }

    public StaleProductVersionException(UUID id, Throwable cause) {
        super("Product with ID " + id + " was changed after it was read.", cause);
    }
}
