package com.example.servicetemplate.products.application;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.example.servicetemplate.products.application.command.create.CreateProductCommand;
import com.example.servicetemplate.products.application.command.update.UpdateProductCommand;
import com.example.servicetemplate.products.application.exception.ProductNotFoundException;
import com.example.servicetemplate.products.application.port.in.CreateProductUseCase;
import com.example.servicetemplate.products.application.port.in.DeleteProductUseCase;
import com.example.servicetemplate.products.application.port.in.GetProductUseCase;
import com.example.servicetemplate.products.application.port.in.ListProductsUseCase;
import com.example.servicetemplate.products.application.port.in.UpdateProductUseCase;
import com.example.servicetemplate.products.application.query.get.GetProductHandler;
import com.example.servicetemplate.products.application.query.list.ListProductsHandler;
import com.example.servicetemplate.products.application.query.list.ListProductsQuery;
import com.example.servicetemplate.products.infrastructure.adapter.out.persistence.ProductJpaEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class ProductLoggingTest {
    private final Logger writeLogger = (Logger) LoggerFactory.getLogger(
            "com.example.servicetemplate.products.application.command.logging.ProductWriteLog"
    );
    private final Logger listLogger = (Logger) LoggerFactory.getLogger(ListProductsHandler.class);
    private final ListAppender<ILoggingEvent> events = new ListAppender<>();
    private final ArrayList<UUID> committedProducts = new ArrayList<>();
    private Level previousListLevel;

    @Autowired
    private CreateProductUseCase create;

    @Autowired
    private UpdateProductUseCase update;

    @Autowired
    private DeleteProductUseCase delete;

    @Autowired
    private GetProductUseCase get;

    @Autowired
    private ListProductsUseCase list;

    @Autowired
    private PlatformTransactionManager transactions;

    @Autowired
    private EntityManagerFactory entities;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void captureEvents() {
        events.start();
        writeLogger.addAppender(events);
        listLogger.addAppender(events);
        previousListLevel = listLogger.getLevel();
        listLogger.setLevel(Level.DEBUG);
    }

    @AfterEach
    void restoreLoggingAndRemoveTestProducts() {
        writeLogger.detachAppender(events);
        listLogger.detachAppender(events);
        listLogger.setLevel(previousListLevel);
        events.stop();
        entities.runInTransaction(
                em -> committedProducts.forEach(id -> em.remove(em.find(ProductJpaEntity.class, id)))
        );
    }

    @Test
    void logsCreationOnlyAfterTheWriteCommits() {
        var transaction = new TransactionTemplate(transactions);
        transaction.executeWithoutResult(status -> {
            create.handle(createCommand());
            assertTrue(events.list.isEmpty());
            status.setRollbackOnly();
        });
        assertTrue(events.list.isEmpty());

        var joined = transaction.execute(status -> {
            var id = create.handle(createCommand());
            assertTrue(events.list.isEmpty());
            return id;
        });
        committedProducts.add(joined);
        assertWriteEvent("product.created", joined);
        events.list.clear();

        var direct = create.handle(createCommand());
        committedProducts.add(direct);
        assertWriteEvent("product.created", direct);
    }

    @Test
    void logsUpdatesOnlyAfterTheWriteCommits() {
        var id = create.handle(createCommand());
        committedProducts.add(id);
        events.list.clear();
        var transaction = new TransactionTemplate(transactions);
        transaction.executeWithoutResult(status -> {
            update.handle(new UpdateProductCommand(id, 0, "Rolled back", BigDecimal.TWO));
            assertTrue(events.list.isEmpty());
            status.setRollbackOnly();
        });
        assertTrue(events.list.isEmpty());
        assertEquals("Notebook", get.handle(id).name());

        update.handle(new UpdateProductCommand(id, 0, "Saved", BigDecimal.TEN));
        assertWriteEvent("product.updated", id);
        assertEquals("Saved", get.handle(id).name());
    }

    @Test
    void logsDeletionOnlyAfterTheWriteCommits() {
        var id = create.handle(createCommand());
        committedProducts.add(id);
        events.list.clear();
        var transaction = new TransactionTemplate(transactions);
        transaction.executeWithoutResult(status -> {
            delete.handle(id);
            assertTrue(events.list.isEmpty());
            status.setRollbackOnly();
        });
        assertTrue(events.list.isEmpty());
        assertEquals(id, get.handle(id).id());

        delete.handle(id);
        assertWriteEvent("product.deleted", id);
        assertThrows(ProductNotFoundException.class, () -> get.handle(id));
        assertThrows(ProductNotFoundException.class, () -> delete.handle(id));
        assertEquals(1, events.list.size());
    }

    @Test
    void logsSuccessfulLookupAtDebugWithoutLoggingMissingProducts() {
        var id = create.handle(createCommand());
        committedProducts.add(id);
        events.list.clear();
        var lookupLogger = (Logger) LoggerFactory.getLogger(GetProductHandler.class);
        var previousLevel = lookupLogger.getLevel();
        lookupLogger.addAppender(events);
        lookupLogger.setLevel(Level.DEBUG);
        try {
            assertThrows(ProductNotFoundException.class, () -> get.handle(UUID.randomUUID()));
            assertTrue(events.list.isEmpty());

            assertEquals(id, get.handle(id).id());
            assertEquals(1, events.list.size());
            var event = events.list.getFirst();
            assertEquals(Level.DEBUG, event.getLevel());
            assertEquals("Product found", event.getFormattedMessage());
            assertEquals(Map.of("event.action", "product.fetched", "productId", id.toString()), fields(event));
        } finally {
            lookupLogger.detachAppender(events);
            lookupLogger.setLevel(previousLevel);
        }
    }

    @Test
    void logsTheListCountAtDebugWithoutTheFilterValues() {
        var products = list
                .handle(
                        new ListProductsQuery(
                                PageRequest.of(0, 10), "private-filter-" + UUID.randomUUID(), null, null, null
                        )
                );

        assertTrue(products.getContent().isEmpty());
        assertEquals(1, events.list.size());
        var event = events.list.getFirst();
        assertEquals(Level.DEBUG, event.getLevel());
        assertEquals("Products listed", event.getFormattedMessage());
        assertEquals(Map.of("event.action", "product.listed", "page", 0, "resultCount", 0), fields(event));
    }

    @Test
    void suppressesBothEventsWhenPostgresRejectsCommit() {
        var existing = create.handle(createCommand());
        committedProducts.add(existing);
        var rejected = createCommand();
        var transaction = new TransactionTemplate(transactions);
        var rejectedIds = new ArrayList<UUID>();
        events.list.clear();

        var failure = assertThrows(RuntimeException.class, () -> transaction.executeWithoutResult(status -> {
            entityManager.createNativeQuery("""
                    CREATE TEMP TABLE probe_commit (id int UNIQUE DEFERRABLE INITIALLY DEFERRED)
                    ON COMMIT DROP
                    """).executeUpdate();
            entityManager.createNativeQuery("INSERT INTO probe_commit VALUES (1), (1)").executeUpdate();
            rejectedIds.add(create.handle(rejected));
            update.handle(new UpdateProductCommand(existing, 0, "Uncommitted", BigDecimal.TWO));
            entityManager.flush();
            assertTrue(events.list.isEmpty());
        }));
        Throwable cause = failure;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        assertTrue(cause instanceof SQLException);
        assertEquals("23505", ((SQLException) cause).getSQLState());
        assertTrue(events.list.isEmpty());
        assertEquals("Notebook", get.handle(existing).name());
        assertThrows(ProductNotFoundException.class, () -> get.handle(rejectedIds.getFirst()));
    }

    @Test
    void emitsOrderedEventsAfterJoinedCommitAndCountsTheReturnedPage() {
        var request = createCommand();
        var transaction = new TransactionTemplate(transactions);
        var id = transaction.execute(status -> {
            var created = create.handle(request);
            update.handle(new UpdateProductCommand(created, 0, "Updated in same transaction", BigDecimal.TWO));
            assertTrue(events.list.isEmpty());
            return created;
        });
        committedProducts.add(id);
        assertEquals("Updated in same transaction", get.handle(id).name());
        assertEquals(
                List.of(
                        Map.of("event.action", "product.created", "productId", id.toString()),
                        Map.of("event.action", "product.updated", "productId", id.toString())
                ),
                events.list.stream().map(this::fields).toList()
        );
        events.list.clear();
        var query = new ListProductsQuery(PageRequest.of(0, 1), request.sku(), null, null, null);
        listLogger.setLevel(previousListLevel);
        if (!listLogger.isDebugEnabled()) {
            assertEquals(id, list.handle(query).getContent().getFirst().id());
            assertTrue(events.list.isEmpty());
        }
        listLogger.setLevel(Level.DEBUG);
        assertEquals(id, list.handle(query).getContent().getFirst().id());
        assertEquals(1, events.list.size());
        assertEquals(Level.DEBUG, events.list.getFirst().getLevel());
        assertEquals(
                Map.of("event.action", "product.listed", "page", 0, "resultCount", 1),
                fields(events.list.getFirst())
        );
    }

    private CreateProductCommand createCommand() {
        return new CreateProductCommand("LOG-" + UUID.randomUUID(), "Notebook", BigDecimal.ONE);
    }

    private void assertWriteEvent(String action, UUID id) {
        assertEquals(1, events.list.size());
        var event = events.list.getFirst();
        assertEquals(Level.INFO, event.getLevel());
        assertEquals(Map.of("event.action", action, "productId", id.toString()), fields(event));
    }

    private Map<String, Object> fields(ILoggingEvent event) {
        return event.getKeyValuePairs().stream()
                .collect(Collectors.toMap(pair -> pair.key, pair -> pair.value));
    }
}
