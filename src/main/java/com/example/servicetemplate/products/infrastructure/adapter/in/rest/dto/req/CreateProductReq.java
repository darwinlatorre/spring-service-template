package com.example.servicetemplate.products.infrastructure.adapter.in.rest.dto.req;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import com.example.servicetemplate.products.application.command.create.CreateProductCommand;

public record CreateProductReq(
        @NotBlank
        @Size(max = 64)
        String sku,
        @NotBlank
        @Size(max = 200)
        String name,
        @NotNull
        @PositiveOrZero
        @Digits(integer = 10, fraction = 2)
        BigDecimal price
) {
    public CreateProductCommand toCommand() {
        return new CreateProductCommand(
                sku,
                name,
                price
        );
    }
}
