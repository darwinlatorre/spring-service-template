package com.example.backejemplo.products.application.port.in;

import java.util.UUID;

import com.example.backejemplo.products.application.command.create.CreateProductCommand;

public interface CreateProductUseCase {
    UUID handle(CreateProductCommand command);
}
