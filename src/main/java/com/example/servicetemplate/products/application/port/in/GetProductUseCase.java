package com.example.servicetemplate.products.application.port.in;

import java.util.UUID;

import com.example.servicetemplate.products.application.query.result.ProductResult;
import com.example.servicetemplate.shared.application.cqrs.QueryHandler;

public interface GetProductUseCase extends QueryHandler<UUID, ProductResult> {
}
