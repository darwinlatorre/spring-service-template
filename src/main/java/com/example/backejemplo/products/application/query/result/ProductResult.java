package com.example.backejemplo.products.application.query.result;

import java.math.BigDecimal;
import java.util.UUID;

import com.example.backejemplo.products.domain.model.Product;

public record ProductResult(
        UUID id,
        String sku,
        String name,
        BigDecimal price
) {
    public static ProductResult from(Product product) {
        return new ProductResult(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getPrice()
        );
    }
}
