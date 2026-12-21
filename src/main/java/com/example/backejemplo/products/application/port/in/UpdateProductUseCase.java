package com.example.backejemplo.products.application.port.in;

import com.example.backejemplo.products.application.command.update.UpdateProductCommand;

public interface UpdateProductUseCase {
    void handle(UpdateProductCommand command);
}
