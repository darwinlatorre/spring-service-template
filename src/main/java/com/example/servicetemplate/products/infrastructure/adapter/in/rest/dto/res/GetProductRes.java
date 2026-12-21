package com.example.servicetemplate.products.infrastructure.adapter.in.rest.dto.res;

import java.math.BigDecimal;
import java.util.UUID;

import com.example.servicetemplate.products.application.query.result.ProductResult;

public record GetProductRes(
        UUID id,
        String sku,
        String name,
        BigDecimal price
) {
    public static GetProductRes from(ProductResult product) {
        return new GetProductRes(
                product.id(),
                product.sku(),
                product.name(),
                product.price()
        );
    }
}
