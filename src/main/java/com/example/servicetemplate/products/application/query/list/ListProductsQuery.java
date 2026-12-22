package com.example.servicetemplate.products.application.query.list;

import java.math.BigDecimal;
import java.util.Set;

import com.example.servicetemplate.products.application.exception.InvalidProductQueryException;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/** Null turns a filter off. */
public record ListProductsQuery(
        Pageable pageable,
        String sku,
        String name,
        BigDecimal minPrice,
        BigDecimal maxPrice
) {
    private static final Set<String> SORTABLE = Set.of("sku", "name", "price");

    public ListProductsQuery {
        if (!pageable.getSort().stream().map(Sort.Order::getProperty).allMatch(SORTABLE::contains)) {
            throw new InvalidProductQueryException("sort", "Sort by sku, name, or price");
        }
        // The database driver counts the skipped rows with an int.
        if (pageable.getOffset() > Integer.MAX_VALUE) {
            throw new InvalidProductQueryException("page", "Page is too large");
        }
        rejectNullCharacters(sku, "sku", "SKU");
        rejectNullCharacters(name, "name", "Name");
    }

    /** PostgreSQL cannot store or compare them. */
    private static void rejectNullCharacters(String value, String field, String label) {
        if (value != null && value.indexOf('\0') >= 0) {
            throw new InvalidProductQueryException(field, label + " must not contain null characters");
        }
    }
}
