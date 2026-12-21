package com.example.servicetemplate.products.application.port.in;

import com.example.servicetemplate.products.application.command.update.UpdateProductCommand;

public interface UpdateProductUseCase {
    void handle(UpdateProductCommand command);
}
