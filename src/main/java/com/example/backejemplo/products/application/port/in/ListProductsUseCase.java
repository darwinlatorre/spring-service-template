package com.example.backejemplo.products.application.port.in;

import com.example.backejemplo.products.application.query.list.ListProductsQuery;
import com.example.backejemplo.products.application.query.result.ProductResult;
import com.example.backejemplo.shared.application.query.result.PageResult;

public interface ListProductsUseCase {
    PageResult<ProductResult> handle(ListProductsQuery query);
}
