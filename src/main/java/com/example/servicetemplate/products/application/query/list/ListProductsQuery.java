package com.example.servicetemplate.products.application.query.list;

import java.math.BigDecimal;

public record ListProductsQuery(
        int page,
        int size,
        String sku,
        String name,
        BigDecimal minPrice,
        BigDecimal maxPrice
) {
    public ListProductsQuery(int page, int size) {
        this(page, size, null, null, null, null);
    }
}
