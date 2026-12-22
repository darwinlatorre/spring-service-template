package com.example.servicetemplate.products.application.query.list;

import com.example.servicetemplate.products.application.port.in.ListProductsUseCase;
import com.example.servicetemplate.products.application.port.out.ProductRepositoryPort;
import com.example.servicetemplate.products.application.query.result.ProductResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ListProductsHandler implements ListProductsUseCase {
    private final ProductRepositoryPort productRepositoryPort;

    @Override
    public Page<ProductResult> handle(ListProductsQuery query) {
        var products = productRepositoryPort.list(query).map(ProductResult::from);
        log.atDebug()
                .addKeyValue("event.action", "product.listed")
                .addKeyValue("page", query.pageable().getPageNumber())
                .addKeyValue("resultCount", products.getNumberOfElements())
                .log("Products listed");
        return products;
    }
}
