package com.example.servicetemplate.products.infrastructure.adapter.out.persistence;

import java.math.BigDecimal;
import java.util.UUID;

import com.example.servicetemplate.products.domain.model.Product;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ProductPersistenceMapperTest {
    private final ProductPersistenceMapper mapper = new ProductPersistenceMapper();

    @Test
    void returnsNullWhenTheSourceIsNull() {
        assertNull(mapper.toDomain(null));
        assertNull(mapper.toJpaEntity(null));
    }

    @Test
    void mapsJpaEntityToDomainWithoutGeneratingAnId() {
        var id = new UUID(0, 1);
        var price = new BigDecimal("12.50");
        var entity = new ProductJpaEntity(
                id,
                "SKU-1",
                "Notebook",
                price,
                3L
        );

        var product = mapper.toDomain(entity);

        assertEquals(id, product.getId());
        assertEquals("SKU-1", product.getSku());
        assertEquals("Notebook", product.getName());
        assertEquals(price, product.getPrice());
        assertEquals(3L, product.getVersion());
    }

    @Test
    void mapsDomainToJpaEntityWithoutAssigningCreatedAt() {
        var id = new UUID(0, 1);
        var price = new BigDecimal("12.50");
        var product = new Product(id, "SKU-1", "Notebook", price, 3L);

        var entity = mapper.toJpaEntity(product);

        assertEquals(id, entity.getId());
        assertEquals("SKU-1", entity.getSku());
        assertEquals("Notebook", entity.getName());
        assertEquals(price, entity.getPrice());
        assertEquals(3L, entity.getVersion());
        assertNull(entity.getCreatedAt());
    }
}
