package com.example.servicetemplate.products.application.port.in;

import java.util.UUID;

import com.example.servicetemplate.products.application.command.create.CreateProductCommand;
import com.example.servicetemplate.shared.application.cqrs.CommandHandler;

public interface CreateProductUseCase extends CommandHandler<CreateProductCommand, UUID> {
}
