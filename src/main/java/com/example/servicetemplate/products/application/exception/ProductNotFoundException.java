package com.example.servicetemplate.products.application.exception;

import java.util.UUID;

public final class ProductNotFoundException extends RuntimeException {
    public ProductNotFoundException(UUID id) {
        super("Product with ID " + id + " was not found.");
    }
}
