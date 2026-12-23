package com.example.servicetemplate.products.infrastructure.adapter.in.rest.dto.res;

import java.math.BigDecimal;
import java.util.UUID;

import com.example.servicetemplate.products.application.query.result.ProductResult;
import io.swagger.v3.oas.annotations.media.Schema;

public record GetProductRes(
        UUID id,
        String sku,
        String name,
        BigDecimal price,
        @Schema(description = "Send it back when updating the product.", example = "0")
        long version
) {
    public static GetProductRes from(ProductResult product) {
        return new GetProductRes(
                product.id(),
                product.sku(),
                product.name(),
                product.price(),
                product.version()
        );
    }
}
