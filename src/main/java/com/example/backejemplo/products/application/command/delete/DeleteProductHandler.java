package com.example.backejemplo.products.application.command.delete;

import java.util.UUID;

import com.example.backejemplo.products.application.command.logging.ProductWriteLog;
import com.example.backejemplo.products.application.exception.ProductNotFoundException;
import com.example.backejemplo.products.application.port.in.DeleteProductUseCase;
import com.example.backejemplo.products.application.port.out.ProductRepositoryPort;
import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DeleteProductHandler implements DeleteProductUseCase {
    private final ProductRepositoryPort productRepositoryPort;

    @Override
    public void handle(UUID id) {
        if (!productRepositoryPort.delete(id)) {
            throw new ProductNotFoundException(id);
        }
        ProductWriteLog.deleted(id);
    }
}
