package com.example.servicetemplate.shared.infrastructure.adapter.in.web.exception.dto;

public record ValidationErrorRes(
        String field,
        String message
) {
}
