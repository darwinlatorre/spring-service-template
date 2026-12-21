package com.example.servicetemplate.products.application.port.in;

import java.util.UUID;

import com.example.servicetemplate.products.application.command.create.CreateProductCommand;

public interface CreateProductUseCase {
    UUID handle(CreateProductCommand command);
}
