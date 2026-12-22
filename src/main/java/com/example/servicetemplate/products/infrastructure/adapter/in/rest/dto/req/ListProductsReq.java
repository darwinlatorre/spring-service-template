package com.example.servicetemplate.products.infrastructure.adapter.in.rest.dto.req;

import java.math.BigDecimal;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;

import com.example.servicetemplate.products.application.query.list.ListProductsQuery;
import io.swagger.v3.oas.annotations.media.Schema;

import org.springframework.data.domain.Pageable;

public record ListProductsReq(
        @Schema(description = "Exact SKU match.", example = "SKU-NOTEBOOK")
        String sku,
        @Schema(description = "Case-insensitive literal substring of the name.", example = "note")
        String name,
        @PositiveOrZero
        @Digits(integer = 10, fraction = 2)
        @Schema(description = "Inclusive minimum price.", example = "5.00")
        BigDecimal minPrice,
        @PositiveOrZero
        @Digits(integer = 10, fraction = 2)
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

    public ListProductsQuery toQuery(Pageable pageable) {
        return new ListProductsQuery(
                pageable,
                sku,
                name,
                minPrice,
                maxPrice
        );
    }
}
