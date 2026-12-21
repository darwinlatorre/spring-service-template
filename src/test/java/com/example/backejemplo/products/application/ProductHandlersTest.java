package com.example.backejemplo.products.application;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.example.backejemplo.products.application.command.create.CreateProductCommand;
import com.example.backejemplo.products.application.command.create.CreateProductHandler;
import com.example.backejemplo.products.application.command.delete.DeleteProductHandler;
import com.example.backejemplo.products.application.command.update.UpdateProductCommand;
import com.example.backejemplo.products.application.command.update.UpdateProductHandler;
import com.example.backejemplo.products.application.exception.ProductNotFoundException;
import com.example.backejemplo.products.application.port.out.ProductRepositoryPort;
import com.example.backejemplo.products.application.query.get.GetProductHandler;
import com.example.backejemplo.products.application.query.list.ListProductsHandler;
import com.example.backejemplo.products.application.query.list.ListProductsQuery;
import com.example.backejemplo.products.application.query.result.ProductResult;
import com.example.backejemplo.products.domain.exception.InvalidProductException;
import com.example.backejemplo.products.domain.model.Product;
import com.example.backejemplo.shared.application.query.result.PageResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProductHandlersTest {
    private final ArrayList<Product> inserted = new ArrayList<>();
    private final ProductRepositoryPort repository = mock(ProductRepositoryPort.class);
    private final CreateProductHandler create = new CreateProductHandler(repository);
    private final UpdateProductHandler update = new UpdateProductHandler(repository);
    private final DeleteProductHandler delete = new DeleteProductHandler(repository);
    private final GetProductHandler get = new GetProductHandler(repository);
    private final ListProductsHandler list = new ListProductsHandler(repository);

    @BeforeEach
    void recordInserts() {
        doAnswer(invocation -> {
            inserted.add(invocation.getArgument(0, Product.class));
            return null;
        }).when(repository).insert(any(Product.class));
    }

    @Test
    void insertsTheProductAndReturnsItsId() {
        UUID id = create.handle(new CreateProductCommand("SKU-1", "Notebook", new BigDecimal("12.50")));

        assertNotNull(id);
        assertEquals(1, inserted.size());
        var product = inserted.getFirst();
        assertEquals(id, product.getId());
        assertEquals("SKU-1", product.getSku());
        assertEquals("Notebook", product.getName());
        assertEquals(new BigDecimal("12.50"), product.getPrice());
    }

    @Test
    void doesNotInsertAnInvalidProduct() {
        var error = assertThrows(
                InvalidProductException.class,
                () -> create.handle(new CreateProductCommand("SKU-1", "Notebook", BigDecimal.valueOf(-1)))
        );

        assertEquals("price", error.getField());
        assertTrue(inserted.isEmpty());
    }

    @Test
    void reportsNotFoundWhenReadingAMissingProduct() {
        var id = UUID.randomUUID();

        assertThrows(ProductNotFoundException.class, () -> get.handle(id));
    }

    @Test
    void listsResultsInRepositoryOrderAndKeepsThePagePosition() {
        var query = new ListProductsQuery(2, 5);
        var first = new Product(UUID.randomUUID(), "SKU-A", "Notebook", BigDecimal.ONE);
        var second = new Product(UUID.randomUUID(), "SKU-B", "Planner", BigDecimal.TWO);
        when(repository.list(query)).thenReturn(new PageResult<>(List.of(first, second), 2, 5, true));

        assertEquals(
                new PageResult<>(List.of(ProductResult.from(first), ProductResult.from(second)), 2, 5, true),
                list.handle(query)
        );
    }

    @Test
    void reportsNotFoundWhenUpdatingAMissingProduct() {
        var command = new UpdateProductCommand(UUID.randomUUID(), "Planner", BigDecimal.ONE);

        assertThrows(ProductNotFoundException.class, () -> update.handle(command));
    }

    @Test
    void reportsNotFoundWhenTheRepositoryCannotUpdateTheProduct() {
        var id = UUID.randomUUID();
        var product = new Product(id, "SKU-1", "Notebook", BigDecimal.ZERO);
        when(repository.findById(id)).thenReturn(Optional.of(product));
        when(repository.update(product)).thenReturn(false);

        assertThrows(
                ProductNotFoundException.class,
                () -> update.handle(new UpdateProductCommand(id, "Planner", BigDecimal.ONE))
        );
    }

    @Test
    void reportsNotFoundWhenDeletingAMissingProduct() {
        var id = UUID.randomUUID();

        assertThrows(ProductNotFoundException.class, () -> delete.handle(id));
    }
}
