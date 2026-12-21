package com.example.servicetemplate.products.application.port.in;

import com.example.servicetemplate.products.application.query.list.ListProductsQuery;
import com.example.servicetemplate.products.application.query.result.ProductResult;
import com.example.servicetemplate.shared.application.query.result.PageResult;

public interface ListProductsUseCase {
    PageResult<ProductResult> handle(ListProductsQuery query);
}
