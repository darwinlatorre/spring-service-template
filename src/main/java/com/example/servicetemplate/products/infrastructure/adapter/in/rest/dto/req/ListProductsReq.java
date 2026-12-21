package com.example.servicetemplate.products.infrastructure.adapter.in.rest.dto.req;

import java.math.BigDecimal;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import com.example.servicetemplate.products.application.query.list.ListProductsQuery;
import io.swagger.v3.oas.annotations.media.Schema;

public record ListProductsReq(
        @Min(0)
        @Schema(description = "Zero-based page index.", defaultValue = "0")
        Integer page,
        @Min(1)
        @Max(100)
        @Schema(description = "Maximum number of products on this page.", defaultValue = "20")
        Integer size,
        @Schema(description = "Exact SKU match.", example = "SKU-NOTEBOOK")
        String sku,
        @Schema(description = "Case-insensitive literal substring of the name.", example = "note")
        String name,
        @Schema(description = "Inclusive minimum price.", example = "5.00")
        BigDecimal minPrice,
        @Schema(
                description = "Inclusive maximum price. Must be at least minPrice when both are supplied.",
                example = "25.00"
        )
        BigDecimal maxPrice
) {
    @AssertTrue(message = "minPrice must be less than or equal to maxPrice")
    @Schema(hidden = true)
    public boolean isPriceRangeValid() {
        return minPrice == null || maxPrice == null || minPrice.compareTo(maxPrice) <= 0;
    }

    public ListProductsQuery toQuery() {
        return new ListProductsQuery(
                page == null ? 0 : page,
                size == null ? 20 : size,
                sku,
                name,
                minPrice,
                maxPrice
        );
    }
}
