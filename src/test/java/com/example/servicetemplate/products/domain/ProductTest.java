package com.example.servicetemplate.products.domain;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.UUID;

import com.example.servicetemplate.products.domain.exception.InvalidProductException;
import com.example.servicetemplate.products.domain.model.Product;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProductTest {
    @Test
    void createsNewProductsWithDistinctIds() {
        var price = new BigDecimal("12.50");
        var product = Product.create("SKU-1", "Notebook", price);
        var another = Product.create("SKU-1", "Notebook", price);

        assertNotNull(product.getId());
        assertNotEquals(product.getId(), another.getId());
        assertEquals("SKU-1", product.getSku());
        assertEquals("Notebook", product.getName());
        assertEquals(price, product.getPrice());
        assertNull(product.getVersion());
    }

    @Test
    void factoryUsesTheSameValidationAsTheConstructor() {
        assertInvalid("sku", () -> Product.create(" ", null, null));
        assertInvalid("name", () -> Product.create("SKU-1", null, null));
        assertInvalid("price", () -> Product.create("SKU-1", "Notebook", new BigDecimal("-0.01")));
    }

    @Test
    void supportsConstructorBuilderAndAccessors() {
        var id = UUID.randomUUID();
        var price = new BigDecimal("12.50");
        var built = Product.builder().id(id).sku("SKU-1").name("Notebook").price(price).version(3L).build();
        var constructed = new Product(id, "SKU-1", "Notebook", price, 3L);

        for (var value : new Product[]{built, constructed}) {
            assertEquals(id, value.getId());
            assertEquals("SKU-1", value.getSku());
            assertEquals("Notebook", value.getName());
            assertEquals(price, value.getPrice());
            assertEquals(3L, value.getVersion());
        }
    }

    @Test
    void validatesFieldsInOrder() {
        var id = UUID.randomUUID();
        assertInvalid("id", () -> new Product(null, null, null, null, null));
        assertInvalid("sku", () -> new Product(id, " ", null, null, null));
        assertInvalid("sku", () -> new Product(id, "SKU\0", null, null, null));
        assertInvalid("sku", () -> new Product(id, "x".repeat(65), "Notebook", BigDecimal.ONE, null));
        assertInvalid("name", () -> new Product(id, "SKU-1", null, null, null));
        assertInvalid("price", () -> new Product(id, "SKU-1", "Notebook", null, null));
        assertInvalid("id", () -> Product.builder().build());
        assertInvalid("price", () -> Product.builder().id(id).sku("SKU-1").name("Notebook").build());
    }

    @Test
    void changesStateOnlyThroughIntentionMethods() {
        var publicMethods = Arrays.stream(Product.class.getMethods()).map(Method::getName).toList();

        assertTrue(publicMethods.stream().noneMatch(name -> name.startsWith("set")));
        assertFalse(publicMethods.contains("validate"));
        assertTrue(publicMethods.containsAll(java.util.List.of("rename", "changePrice")));
    }

    @Test
    void renamesWithoutAcceptingInvalidNames() {
        var product = new Product(UUID.randomUUID(), "SKU-1", "Notebook", BigDecimal.ONE, null);
        product.rename("Planner");
        assertInvalid("name", () -> product.rename(" "));
        assertInvalid("name", () -> product.rename(null));
        assertInvalid("name", () -> product.rename("Plan\0ner"));
        assertInvalid("name", () -> product.rename("x".repeat(201)));
        assertEquals("Planner", product.getName());
    }

    @Test
    void changesPriceWithoutAcceptingInvalidAmounts() {
        var product = new Product(UUID.randomUUID(), "SKU-1", "Notebook", BigDecimal.ONE, null);
        product.changePrice(BigDecimal.ZERO);
        assertInvalid("price", () -> product.changePrice(null));
        assertInvalid("price", () -> product.changePrice(new BigDecimal("-0.01")));
        assertInvalid("price", () -> product.changePrice(new BigDecimal("0.001")));
        assertInvalid("price", () -> product.changePrice(new BigDecimal("10000000000")));
        assertEquals(0, product.getPrice().compareTo(BigDecimal.ZERO));
    }

    private static void assertInvalid(String field, org.junit.jupiter.api.function.Executable action) {
        var error = assertThrows(InvalidProductException.class, action);
        assertEquals(field, error.getField());
    }

    @Test
    void usesOnlyIdForEqualityAndHashCode() {
        var id = UUID.randomUUID();
        var product = new Product(id, "SKU-1", "Notebook", BigDecimal.ONE, null);
        var sameId = new Product(id, "SKU-2", "Pen", BigDecimal.TEN, null);
        var differentId = new Product(UUID.randomUUID(), "SKU-1", "Notebook", BigDecimal.ONE, null);

        assertEquals(product, sameId);
        assertEquals(product.hashCode(), sameId.hashCode());
        assertNotEquals(product, differentId);
    }
}
