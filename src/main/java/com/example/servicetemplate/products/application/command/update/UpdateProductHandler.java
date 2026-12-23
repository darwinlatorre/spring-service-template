package com.example.servicetemplate.products.application.command.update;

import com.example.servicetemplate.products.application.command.logging.ProductWriteLog;
import com.example.servicetemplate.products.application.exception.ProductNotFoundException;
import com.example.servicetemplate.products.application.exception.StaleProductVersionException;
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
    public Void handle(UpdateProductCommand command) {
        var product = productRepositoryPort.findById(command.id())
                .orElseThrow(() -> new ProductNotFoundException(command.id()));
        if (product.getVersion() != command.version()) {
            throw new StaleProductVersionException(command.id());
        }
        product.rename(command.name());
        product.changePrice(command.price());
        productRepositoryPort.update(product);
        ProductWriteLog.updated(command.id());
        return null;
    }
}
