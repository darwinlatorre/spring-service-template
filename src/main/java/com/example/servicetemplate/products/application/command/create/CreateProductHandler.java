package com.example.servicetemplate.products.application.command.create;

import java.util.UUID;

import com.example.servicetemplate.products.application.command.logging.ProductWriteLog;
import com.example.servicetemplate.products.application.port.in.CreateProductUseCase;
import com.example.servicetemplate.products.application.port.out.ProductRepositoryPort;
import com.example.servicetemplate.products.domain.model.Product;
import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CreateProductHandler implements CreateProductUseCase {
    private final ProductRepositoryPort productRepositoryPort;

    @Override
    public UUID handle(CreateProductCommand command) {
        var product = Product.create(
                command.sku(),
                command.name(),
                command.price()
        );
        productRepositoryPort.insert(product);
        ProductWriteLog.created(product.getId());
        return product.getId();
    }
}
