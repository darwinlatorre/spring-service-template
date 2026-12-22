package com.example.servicetemplate.products.application.command.delete;

import java.util.UUID;

import com.example.servicetemplate.products.application.command.logging.ProductWriteLog;
import com.example.servicetemplate.products.application.exception.ProductNotFoundException;
import com.example.servicetemplate.products.application.port.in.DeleteProductUseCase;
import com.example.servicetemplate.products.application.port.out.ProductRepositoryPort;
import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DeleteProductHandler implements DeleteProductUseCase {
    private final ProductRepositoryPort productRepositoryPort;

    @Override
    public Void handle(UUID id) {
        if (!productRepositoryPort.delete(id)) {
            throw new ProductNotFoundException(id);
        }
        ProductWriteLog.deleted(id);
        return null;
    }
}
