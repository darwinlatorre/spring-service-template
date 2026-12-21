package com.example.servicetemplate.products.application.command.update;

import com.example.servicetemplate.products.application.command.logging.ProductWriteLog;
import com.example.servicetemplate.products.application.exception.ProductNotFoundException;
import com.example.servicetemplate.products.application.port.in.UpdateProductUseCase;
import com.example.servicetemplate.products.application.port.out.ProductRepositoryPort;
import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class UpdateProductHandler implements UpdateProductUseCase {
    private final ProductRepositoryPort productRepositoryPort;

    @Override
    @Transactional
    public void handle(UpdateProductCommand command) {
        var product = productRepositoryPort.findById(command.id())
                .orElseThrow(() -> new ProductNotFoundException(command.id()));
        product.rename(command.name());
        product.changePrice(command.price());
        if (!productRepositoryPort.update(product)) {
            throw new ProductNotFoundException(command.id());
        }
        ProductWriteLog.updated(command.id());
    }
}
