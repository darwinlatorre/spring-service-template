package com.example.backejemplo.products.application.port.in;

import java.util.UUID;

import com.example.backejemplo.products.application.query.result.ProductResult;

public interface GetProductUseCase {
    ProductResult handle(UUID id);
}
