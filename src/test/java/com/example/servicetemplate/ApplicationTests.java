package com.example.servicetemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import jakarta.persistence.EntityManager;

import com.example.servicetemplate.products.application.command.create.CreateProductCommand;
import com.example.servicetemplate.products.application.command.update.UpdateProductCommand;
import com.example.servicetemplate.products.application.exception.DuplicateProductSkuException;
import com.example.servicetemplate.products.application.exception.ProductNotFoundException;
import com.example.servicetemplate.products.application.exception.StaleProductVersionException;
import com.example.servicetemplate.products.application.port.in.CreateProductUseCase;
import com.example.servicetemplate.products.application.port.in.DeleteProductUseCase;
import com.example.servicetemplate.products.application.port.in.GetProductUseCase;
import com.example.servicetemplate.products.application.port.in.ListProductsUseCase;
import com.example.servicetemplate.products.application.port.in.UpdateProductUseCase;
import com.example.servicetemplate.products.application.port.out.ProductRepositoryPort;
import com.example.servicetemplate.products.application.query.list.ListProductsQuery;
import com.example.servicetemplate.products.application.query.result.ProductResult;
import com.example.servicetemplate.products.domain.model.Product;
import com.example.servicetemplate.products.infrastructure.adapter.out.persistence.ProductJpaEntity;
import com.example.servicetemplate.products.infrastructure.adapter.out.persistence.repository.ProductJpaRepository;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ApplicationTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    CreateProductUseCase createProduct;

    @Autowired
    GetProductUseCase getProduct;

    @Autowired
    ListProductsUseCase listProducts;

    @Autowired
    UpdateProductUseCase updateProduct;

    @Autowired
    DeleteProductUseCase deleteProduct;

    @Autowired
    EntityManager entities;

    @Autowired
    ProductJpaRepository productJpaRepository;

    @Autowired
    ProductRepositoryPort repository;

    @Autowired
    PlatformTransactionManager transactions;

    @Test
    void doesNotEchoAClientRequestId() throws Exception {
        mvc.perform(
                get("/api/products")
                        .with(oidcLogin())
                        .header("X-Request-Id", "6a673a0b-dead-47a5-9f01-021b17ffd033")
        )
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist("X-Request-Id"));
    }

    @Test
    @Transactional
    void createsProductThroughThePersistenceAdapter() {
        var sku = "SKU-" + UUID.randomUUID();
        var price = new BigDecimal("12.50");
        var id = createProduct.handle(new CreateProductCommand(sku, "Notebook", price));
        entities.flush();
        entities.clear();

        var stored = productJpaRepository.findById(id).orElseThrow();
        assertEquals(id, stored.getId());
        assertEquals(sku, stored.getSku());
        assertEquals("Notebook", stored.getName());
        assertEquals(price, stored.getPrice());
        assertNotNull(stored.getCreatedAt());
        assertNotNull(stored.getVersion());
    }

    @Test
    @Transactional
    void readsAndListsActiveProductsInPages() {
        var price = new BigDecimal("12.50");
        var first = createProduct.handle(new CreateProductCommand("SKU-A", "Notebook", price));
        var second = createProduct.handle(new CreateProductCommand("SKU-B", "Planner", price));
        entities.flush();
        entities.clear();

        var found = getProduct.handle(first);
        assertEquals(first, found.id());
        assertEquals("SKU-A", found.sku());
        assertEquals("Notebook", found.name());
        assertEquals(price, found.price());
        assertThrows(ProductNotFoundException.class, () -> getProduct.handle(UUID.randomUUID()));
        var firstPage = listProducts.handle(query(0, 1, null, null, null, null));
        var secondPage = listProducts.handle(query(1, 1, null, null, null, null));
        var emptyPage = listProducts.handle(query(2, 1, null, null, null, null));
        assertEquals(first, firstPage.getContent().getFirst().id());
        assertTrue(firstPage.hasNext());
        assertEquals(second, secondPage.getContent().getFirst().id());
        assertFalse(secondPage.hasNext());
        assertTrue(emptyPage.getContent().isEmpty());
        assertFalse(emptyPage.hasNext());
    }

    @Test
    @Transactional
    void filtersActiveProductsBeforePaging() {
        var lower = createProduct
                .handle(new CreateProductCommand("FILTER-A", "Notebook 100%", new BigDecimal("10.00")));
        var upper = createProduct
                .handle(new CreateProductCommand("FILTER-B", "Notebook 100X", new BigDecimal("15.00")));
        var below = createProduct.handle(new CreateProductCommand("FILTER-C", "Notebook 50%", new BigDecimal("9.99")));
        var deleted = createProduct
                .handle(new CreateProductCommand("FILTER-D", "Notebook 100%", new BigDecimal("12.00")));
        var other = createProduct.handle(new CreateProductCommand("FILTER-E", "Planner", new BigDecimal("15.00")));
        deleteProduct.handle(deleted);
        entities.flush();
        entities.clear();

        var min = new BigDecimal("10.00");
        var max = new BigDecimal("15.00");
        assertEquals(List.of(upper), ids(query(0, 20, "FILTER-B", null, null, null)));
        assertEquals(List.of(), ids(query(0, 20, "FILTER", null, null, null)));
        assertEquals(
                List.of(lower, upper, below),
                ids(query(0, 20, null, "noteBOOK", null, null))
        );
        assertEquals(List.of(lower), ids(query(0, 20, null, "100%", null, null)));
        assertEquals(List.of(lower, upper, other), ids(query(0, 20, null, null, min, max)));
        assertEquals(List.of(lower, upper, other), ids(query(0, 20, null, null, min, null)));
        assertEquals(List.of(lower, below), ids(query(0, 20, null, null, null, min)));
        assertEquals(List.of(upper), ids(query(1, 1, null, "Notebook", min, max)));
        assertEquals(List.of(), ids(query(0, 20, "FILTER-B", "Planner", min, max)));
    }

    private static ListProductsQuery query(
            int page,
            int size,
            String sku,
            String name,
            BigDecimal minPrice,
            BigDecimal maxPrice) {
        return new ListProductsQuery(
                PageRequest.of(page, size, Sort.by("sku")),
                sku,
                name,
                minPrice,
                maxPrice
        );
    }

    private List<UUID> ids(ListProductsQuery query) {
        return listProducts.handle(query).getContent().stream().map(ProductResult::id).toList();
    }

    @Test
    void updatesNameAndPriceWithoutReplacingTheStoredProduct() {
        var sku = "SKU-UPDATE-" + UUID.randomUUID();
        var id = createProduct.handle(new CreateProductCommand(sku, "Before", BigDecimal.ZERO));
        var factory = entities.getEntityManagerFactory();
        try {
            var before = productJpaRepository.findById(id).orElseThrow();
            var price = new BigDecimal("15.50");
            updateProduct.handle(new UpdateProductCommand(id, 0, "After", price));
            assertThrows(
                    ProductNotFoundException.class,
                    () -> updateProduct.handle(new UpdateProductCommand(UUID.randomUUID(), 0, "Missing", price))
            );

            var stored = productJpaRepository.findById(id).orElseThrow();
            assertEquals("After", stored.getName());
            assertEquals(price, stored.getPrice());
            assertEquals(sku, stored.getSku());
            assertEquals(before.getCreatedAt(), stored.getCreatedAt());
            assertEquals(before.getVersion() + 1, stored.getVersion());
        } finally {
            factory.runInTransaction(em -> em.remove(em.find(ProductJpaEntity.class, id)));
        }
    }

    @Test
    void softDeletesWithoutRemovingTheRowOrLeavingItVisible() {
        var sku = "SKU-DELETE-" + UUID.randomUUID();
        var id = createProduct.handle(new CreateProductCommand(sku, "Notebook", BigDecimal.ZERO));
        var factory = entities.getEntityManagerFactory();
        try {
            var before = productJpaRepository.findById(id).orElseThrow();
            deleteProduct.handle(id);
            assertThrows(ProductNotFoundException.class, () -> deleteProduct.handle(id));
            assertThrows(ProductNotFoundException.class, () -> getProduct.handle(id));
            assertTrue(
                    listProducts.handle(query(0, 20, null, null, null, null)).getContent().stream()
                            .noneMatch(product -> product.id().equals(id))
            );
            assertThrows(
                    ProductNotFoundException.class,
                    () -> updateProduct.handle(new UpdateProductCommand(id, 1, "Changed", BigDecimal.ONE))
            );
            assertThrows(
                    DuplicateProductSkuException.class,
                    () -> createProduct.handle(new CreateProductCommand(sku, "Duplicate", BigDecimal.ZERO))
            );

            var stored = productJpaRepository.findById(id).orElseThrow();
            assertTrue(stored.isDeleted());
            assertEquals(sku, stored.getSku());
            assertEquals("Notebook", stored.getName());
            assertEquals(before.getCreatedAt(), stored.getCreatedAt());
            assertEquals(before.getVersion() + 1, stored.getVersion());
        } finally {
            factory.runInTransaction(em -> em.remove(em.find(ProductJpaEntity.class, id)));
        }
    }

    @Test
    void rejectsAProductReadBeforeAnotherRequestChangedIt() {
        var id = createProduct
                .handle(new CreateProductCommand("SKU-READ-" + UUID.randomUUID(), "Original", BigDecimal.ZERO));
        var factory = entities.getEntityManagerFactory();
        try {
            var beforeUpdate = repository.findById(id).orElseThrow();
            updateProduct.handle(new UpdateProductCommand(id, 0, "Winner", BigDecimal.ONE));
            beforeUpdate.rename("Stale");
            assertThrows(StaleProductVersionException.class, () -> repository.update(beforeUpdate));
            assertEquals("Winner", productJpaRepository.findById(id).orElseThrow().getName());

            var beforeDelete = repository.findById(id).orElseThrow();
            deleteProduct.handle(id);
            beforeDelete.rename("Restored");
            assertThrows(StaleProductVersionException.class, () -> repository.update(beforeDelete));
            var stored = productJpaRepository.findById(id).orElseThrow();
            assertTrue(stored.isDeleted());
            assertEquals("Winner", stored.getName());
        } finally {
            factory.runInTransaction(em -> em.remove(em.find(ProductJpaEntity.class, id)));
        }
    }

    @Test
    void rejectsAnUpdateThatOverlapsAnotherOne() {
        var id = createProduct
                .handle(new CreateProductCommand("SKU-OVERLAP-" + UUID.randomUUID(), "Original", BigDecimal.ZERO));
        var other = new TransactionTemplate(transactions);
        other.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        try {
            assertThrows(
                    StaleProductVersionException.class,
                    () -> new TransactionTemplate(transactions).executeWithoutResult(status -> {
                        var product = repository.findById(id).orElseThrow();
                        other.executeWithoutResult(
                                inner -> updateProduct.handle(new UpdateProductCommand(id, 0, "Winner", BigDecimal.ONE))
                        );
                        product.rename("Stale");
                        repository.update(product);
                    })
            );
            assertEquals("Winner", getProduct.handle(id).name());
        } finally {
            entities.getEntityManagerFactory()
                    .runInTransaction(em -> em.remove(em.find(ProductJpaEntity.class, id)));
        }
    }

    @Test
    void rejectsAnActiveDuplicateSkuWithoutChangingTheStoredProduct() {
        var sku = "SKU-DUPLICATE-" + UUID.randomUUID();
        var id = createProduct.handle(new CreateProductCommand(sku, "Original", BigDecimal.ZERO));
        var factory = entities.getEntityManagerFactory();
        try {
            assertThrows(
                    DuplicateProductSkuException.class,
                    () -> createProduct.handle(new CreateProductCommand(sku, "Duplicate", BigDecimal.ONE))
            );
            var stored = productJpaRepository.findById(id).orElseThrow();
            assertEquals("Original", stored.getName());
            assertEquals(BigDecimal.ZERO.setScale(2), stored.getPrice());
            assertEquals(List.of(id), ids(query(0, 20, sku, null, null, null)));
        } finally {
            factory.runInTransaction(em -> em.remove(em.find(ProductJpaEntity.class, id)));
        }
    }

    @Test
    void commitsExactlyOneProductWhenTwoCreationsRaceForTheSameSku() throws Exception {
        var sku = "SKU-RACE-" + UUID.randomUUID();
        var start = new CyclicBarrier(2);
        var query = query(0, 20, sku, null, null, null);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var first = executor.submit(() -> tryCreateAfterBarrier(start, sku, "First"));
            var second = executor.submit(() -> tryCreateAfterBarrier(start, sku, "Second"));
            var firstCreated = first.get(15, TimeUnit.SECONDS);
            var secondCreated = second.get(15, TimeUnit.SECONDS);

            assertTrue(firstCreated ^ secondCreated);
            var stored = listProducts.handle(query).getContent();
            assertEquals(1, stored.size());
            assertEquals(firstCreated ? "First" : "Second", stored.getFirst().name());
        } finally {
            entities.getEntityManagerFactory().runInTransaction(
                    em -> ids(query)
                            .forEach(id -> em.remove(em.find(ProductJpaEntity.class, id)))
            );
        }
    }

    private boolean tryCreateAfterBarrier(CyclicBarrier start, String sku, String name) throws Exception {
        start.await(5, TimeUnit.SECONDS);
        try {
            createProduct.handle(new CreateProductCommand(sku, name, BigDecimal.ZERO));
            return true;
        } catch (DuplicateProductSkuException exception) {
            return false;
        }
    }

    @Test
    @Transactional
    void rejectsAnInsertWithAnExistingId() {
        var id = UUID.randomUUID();
        var price = new BigDecimal("12.50");
        repository.insert(new Product(id, "SKU-" + id, "Notebook", price, null));
        entities.flush();
        entities.clear();

        assertThrows(DataIntegrityViolationException.class, () -> {
            repository.insert(new Product(id, "DUP-" + id, "Planner", price, null));
            productJpaRepository.flush();
        });
    }
}
