package com.example.servicetemplate.products.application.port.in;

import java.util.UUID;

import com.example.servicetemplate.shared.application.cqrs.CommandHandler;

public interface DeleteProductUseCase extends CommandHandler<UUID, Void> {
}
