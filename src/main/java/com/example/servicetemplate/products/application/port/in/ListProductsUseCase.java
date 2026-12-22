package com.example.servicetemplate.products.application.port.in;

import com.example.servicetemplate.products.application.query.list.ListProductsQuery;
import com.example.servicetemplate.products.application.query.result.ProductResult;
import com.example.servicetemplate.shared.application.cqrs.QueryHandler;

import org.springframework.data.domain.Page;

public interface ListProductsUseCase extends QueryHandler<ListProductsQuery, Page<ProductResult>> {
}
