package com.example.servicetemplate.products.infrastructure.adapter.out.persistence;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductJpaEntityTest {
    @Test
    void newEntityHasNeitherVersionNorCreatedAt() {
        var entity = ProductJpaEntity.builder()
                .id(new UUID(0, 1))
                .sku("SKU-1")
                .name("Notebook")
                .price(new BigDecimal("12.50"))
                .build();

        assertNull(entity.getCreatedAt());
        assertNull(entity.getVersion());
        assertTrue(entity.isNew());
    }

    @Test
    void preservesTheOriginalPublicConstructor() {
        var id = new UUID(0, 1);
        var price = new BigDecimal("12.50");

        var entity = new ProductJpaEntity(id, "SKU-1", "Notebook", price);

        assertEquals(id, entity.getId());
        assertEquals("SKU-1", entity.getSku());
        assertEquals("Notebook", entity.getName());
        assertEquals(price, entity.getPrice());
    }

    @Test
    void setsProductFields() {
        var entity = new ProductJpaEntity();
        var id = UUID.randomUUID();
        var price = new BigDecimal("12.50");

        entity.setId(id);
        entity.setSku("SKU-1");
        entity.setName("Notebook");
        entity.setPrice(price);

        assertEquals(id, entity.getId());
        assertEquals("SKU-1", entity.getSku());
        assertEquals("Notebook", entity.getName());
        assertEquals(price, entity.getPrice());
    }

    @Test
    void buildsAnEntityWithTheSuppliedValues() {
        var id = UUID.randomUUID();
        var price = new BigDecimal("12.50");

        var entity = ProductJpaEntity.builder().id(id).sku("SKU-1").name("Notebook").price(price).build();

        assertEquals(id, entity.getId());
        assertEquals("SKU-1", entity.getSku());
        assertEquals("Notebook", entity.getName());
        assertEquals(price, entity.getPrice());
    }
}
