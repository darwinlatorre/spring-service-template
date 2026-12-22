package com.example.servicetemplate.products.application.exception;

import lombok.Getter;

@Getter
public final class InvalidProductQueryException extends IllegalArgumentException {
    private final String field;

    public InvalidProductQueryException(String field, String message) {
        super(message);
        this.field = field;
    }
}
