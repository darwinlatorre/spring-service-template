package com.example.servicetemplate.products.application.port.in;

import java.util.UUID;

import com.example.servicetemplate.products.application.query.result.ProductResult;

public interface GetProductUseCase {
    ProductResult handle(UUID id);
}
