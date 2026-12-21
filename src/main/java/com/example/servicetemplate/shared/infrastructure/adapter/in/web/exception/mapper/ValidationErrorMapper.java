package com.example.servicetemplate.shared.infrastructure.adapter.in.web.exception.mapper;

import java.util.Objects;

import com.example.servicetemplate.shared.infrastructure.adapter.in.web.exception.dto.ValidationErrorRes;

import org.springframework.stereotype.Component;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;

@Component
public final class ValidationErrorMapper {
    private static final String INVALID_VALUE = "Invalid value.";

    public ValidationErrorRes toResponse(ObjectError error) {
        if (error instanceof FieldError fieldError && fieldError.isBindingFailure()) {
            return new ValidationErrorRes(
                    fieldError.getField(),
                    INVALID_VALUE
            );
        }
        var field = error instanceof FieldError fieldError ? fieldError.getField() : null;
        return new ValidationErrorRes(
                field,
                Objects.requireNonNullElse(error.getDefaultMessage(), INVALID_VALUE)
        );
    }
}
