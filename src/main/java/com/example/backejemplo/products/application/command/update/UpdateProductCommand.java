package com.example.backejemplo.products.application.command.update;

import java.math.BigDecimal;
import java.util.UUID;

public record UpdateProductCommand(
        UUID id,
        String name,
        BigDecimal price
) {
}
