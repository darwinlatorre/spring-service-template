package com.example.servicetemplate.products.application.query.get;

import java.util.UUID;

import com.example.servicetemplate.products.application.exception.ProductNotFoundException;
import com.example.servicetemplate.products.application.port.in.GetProductUseCase;
import com.example.servicetemplate.products.application.port.out.ProductRepositoryPort;
import com.example.servicetemplate.products.application.query.result.ProductResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class GetProductHandler implements GetProductUseCase {
    private final ProductRepositoryPort productRepositoryPort;

    @Override
    public ProductResult handle(UUID id) {
        var product = productRepositoryPort.findById(id)
                .map(ProductResult::from)
                .orElseThrow(() -> new ProductNotFoundException(id));
        log.atDebug()
                .addKeyValue("event.action", "product.fetched")
                .addKeyValue("productId", id.toString())
                .log("Product found");
        return product;
    }
}
