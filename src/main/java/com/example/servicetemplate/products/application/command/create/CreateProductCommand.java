package com.example.servicetemplate.products.application.command.create;

import java.math.BigDecimal;

public record CreateProductCommand(
        String sku,
        String name,
        BigDecimal price
) {
}
