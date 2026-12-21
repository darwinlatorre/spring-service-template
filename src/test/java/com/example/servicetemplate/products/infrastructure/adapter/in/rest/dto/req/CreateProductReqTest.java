package com.example.servicetemplate.products.infrastructure.adapter.in.rest.dto.req;

import java.math.BigDecimal;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.validation.Validation;

import com.example.servicetemplate.products.application.command.create.CreateProductCommand;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CreateProductReqTest {
    @Test
    void mapsAllRequestFieldsToTheCreateCommand() {
        var price = new BigDecimal("12.50");
        var request = new CreateProductReq(
                "SKU-1",
                "Notebook",
                price
        );
        var expected = new CreateProductCommand(
                "SKU-1",
                "Notebook",
                price
        );

        assertEquals(expected, request.toCommand());
    }

    @Test
    void rejectsMissingOrBlankFields() {
        assertEquals(Set.of("sku", "name", "price"), invalidFields(new CreateProductReq(" ", null, null)));
    }

    @Test
    void rejectsTextAndPricesOutsideTheAllowedLimits() {
        assertEquals(
                Set.of("sku", "name", "price"),
                invalidFields(new CreateProductReq("S".repeat(65), "N".repeat(201), new BigDecimal("-0.01")))
        );
        assertEquals(Set.of("price"), invalidFields(new CreateProductReq("SKU", "Notebook", new BigDecimal("1.001"))));
        assertEquals(
                Set.of("price"),
                invalidFields(new CreateProductReq("SKU", "Notebook", new BigDecimal("10000000000")))
        );
    }

    @Test
    void acceptsPricesAtTheBoundaries() {
        assertEquals(Set.of(), invalidFields(new CreateProductReq("SKU", "Notebook", BigDecimal.ZERO)));
        assertEquals(
                Set.of(),
                invalidFields(new CreateProductReq("S".repeat(64), "N".repeat(200), new BigDecimal("9999999999.99")))
        );
    }

    private static Set<String> invalidFields(CreateProductReq request) {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            return factory.getValidator().validate(request).stream()
                    .map(violation -> violation.getPropertyPath().toString())
                    .collect(Collectors.toSet());
        }
    }
}
