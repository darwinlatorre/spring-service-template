package com.example.servicetemplate.products.application.port.in;

import com.example.servicetemplate.products.application.command.update.UpdateProductCommand;
import com.example.servicetemplate.shared.application.cqrs.CommandHandler;

public interface UpdateProductUseCase extends CommandHandler<UpdateProductCommand, Void> {
}
