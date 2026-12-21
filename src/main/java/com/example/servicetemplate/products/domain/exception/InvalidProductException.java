package com.example.servicetemplate.products.domain.exception;

import lombok.Getter;

@Getter
public final class InvalidProductException extends IllegalArgumentException {
    private final String field;

    public InvalidProductException(String field, String message) {
        super(message);
        this.field = field;
    }
}
