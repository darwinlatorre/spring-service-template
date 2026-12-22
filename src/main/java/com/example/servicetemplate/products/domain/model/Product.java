package com.example.servicetemplate.products.domain.model;

import java.math.BigDecimal;
import java.util.UUID;

import com.example.servicetemplate.products.domain.exception.InvalidProductException;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;

@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Product {
    private static final BigDecimal PRICE_LIMIT = new BigDecimal("10000000000");

    @EqualsAndHashCode.Include
    private UUID id;
    private String sku;
    private String name;
    private BigDecimal price;
    /**
     * The saved version this product was read from, or null before the first save.
     */
    private final Long version;

    @Builder
    public Product(UUID id, String sku, String name, BigDecimal price, Long version) {
        this.id = validateId(id);
        this.sku = validateSku(sku);
        this.name = validateName(name);
        this.price = validatePrice(price);
        this.version = version;
    }

    public static Product create(String sku, String name, BigDecimal price) {
        return Product.builder()
                .id(UUID.randomUUID())
                .sku(sku)
                .name(name)
                .price(price)
                .build();
    }

    public void rename(String name) {
        this.name = validateName(name);
    }

    public void changePrice(BigDecimal price) {
        this.price = validatePrice(price);
    }

    private static UUID validateId(UUID id) {
        if (id == null) {
            throw new InvalidProductException("id", "Product ID is required");
        }
        return id;
    }

    private static String validateSku(String sku) {
        return validateText(sku, 64, "sku", "SKU");
    }

    private static String validateName(String name) {
        return validateText(name, 200, "name", "Name");
    }

    private static String validateText(String value, int maxLength, String field, String label) {
        if (value == null || value.isBlank() || value.codePointCount(0, value.length()) > maxLength) {
            throw new InvalidProductException(
                    field,
                    label + " must contain between 1 and " + maxLength + " characters"
            );
        }
        if (value.indexOf('\0') >= 0) {
            throw new InvalidProductException(field, label + " must not contain null characters");
        }
        return value;
    }

    private static BigDecimal validatePrice(BigDecimal value) {
        if (value == null || value.signum() < 0 || value.compareTo(PRICE_LIMIT) >= 0
                || value.stripTrailingZeros().scale() > 2) {
            throw new InvalidProductException(
                    "price",
                    "Price must be between 0 and 9999999999.99 with at most two decimal places"
            );
        }
        return value.setScale(2);
    }
}
