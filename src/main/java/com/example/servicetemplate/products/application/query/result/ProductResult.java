package com.example.servicetemplate.products.application.query.result;

import java.math.BigDecimal;
import java.util.UUID;

import com.example.servicetemplate.products.domain.model.Product;

public record ProductResult(
        UUID id,
        String sku,
        String name,
        BigDecimal price,
        long version
) {
    public static ProductResult from(Product product) {
        return new ProductResult(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getPrice(),
                product.getVersion()
        );
    }
}
