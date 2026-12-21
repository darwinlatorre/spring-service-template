package com.example.servicetemplate.products.application.command.logging;

import java.util.UUID;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
@Slf4j
public final class ProductWriteLog {
    public static void created(UUID productId) {
        afterCommit("product.created", "Product created", productId);
    }

    public static void updated(UUID productId) {
        afterCommit("product.updated", "Product updated", productId);
    }

    public static void deleted(UUID productId) {
        afterCommit("product.deleted", "Product deleted", productId);
    }

    private static void afterCommit(String action, String message, UUID productId) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            // The repository call has already committed its own transaction.
            publish(action, message, productId);
        } else if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    publish(action, message, productId);
                }
            });
        }
    }

    private static void publish(String action, String message, UUID productId) {
        log.atInfo()
                .addKeyValue("event.action", action)
                .addKeyValue("productId", productId.toString())
                .log(message);
    }
}
