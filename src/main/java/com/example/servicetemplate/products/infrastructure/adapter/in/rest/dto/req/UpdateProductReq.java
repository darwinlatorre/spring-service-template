package com.example.servicetemplate.products.infrastructure.adapter.in.rest.dto.req;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import com.example.servicetemplate.products.application.command.update.UpdateProductCommand;
import io.swagger.v3.oas.annotations.media.Schema;

public record UpdateProductReq(
        @NotBlank
        @Size(max = 200)
        String name,
        @NotNull
        @PositiveOrZero
        @Digits(integer = 10, fraction = 2)
        BigDecimal price,
        @NotNull
        @Schema(description = "The version read before editing.", example = "0")
        Long version
) {
    public UpdateProductCommand toCommand(UUID id) {
        return new UpdateProductCommand(
                id,
                version,
                name,
                price
        );
    }
}
