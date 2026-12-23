package com.example.servicetemplate.products.application;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.example.servicetemplate.products.application.command.create.CreateProductCommand;
import com.example.servicetemplate.products.application.command.create.CreateProductHandler;
import com.example.servicetemplate.products.application.command.delete.DeleteProductHandler;
import com.example.servicetemplate.products.application.command.update.UpdateProductCommand;
import com.example.servicetemplate.products.application.command.update.UpdateProductHandler;
import com.example.servicetemplate.products.application.exception.ProductNotFoundException;
import com.example.servicetemplate.products.application.port.out.ProductRepositoryPort;
import com.example.servicetemplate.products.application.query.get.GetProductHandler;
import com.example.servicetemplate.products.application.query.list.ListProductsHandler;
import com.example.servicetemplate.products.application.query.list.ListProductsQuery;
import com.example.servicetemplate.products.application.query.result.ProductResult;
import com.example.servicetemplate.products.domain.exception.InvalidProductException;
import com.example.servicetemplate.products.domain.model.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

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
    void listsResultsInRepositoryOrderAndKeepsThePage() {
        var query = new ListProductsQuery(PageRequest.of(2, 5), null, null, null, null);
        var first = new Product(UUID.randomUUID(), "SKU-A", "Notebook", BigDecimal.ONE, 0L);
        var second = new Product(UUID.randomUUID(), "SKU-B", "Planner", BigDecimal.TWO, 0L);
        when(repository.list(query)).thenReturn(new PageImpl<>(List.of(first, second), query.pageable(), 17));

        assertEquals(
                new PageImpl<>(List.of(ProductResult.from(first), ProductResult.from(second)), query.pageable(), 17),
                list.handle(query)
        );
    }

    @Test
    void reportsNotFoundWhenUpdatingAMissingProduct() {
        var command = new UpdateProductCommand(UUID.randomUUID(), 0, "Planner", BigDecimal.ONE);

        assertThrows(ProductNotFoundException.class, () -> update.handle(command));
    }

    @Test
    void reportsNotFoundWhenDeletingAMissingProduct() {
        var id = UUID.randomUUID();

        assertThrows(ProductNotFoundException.class, () -> delete.handle(id));
    }
}
