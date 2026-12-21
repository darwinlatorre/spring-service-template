package com.example.servicetemplate.products.application.port.in;

import java.util.UUID;

public interface DeleteProductUseCase {
    void handle(UUID id);
}
