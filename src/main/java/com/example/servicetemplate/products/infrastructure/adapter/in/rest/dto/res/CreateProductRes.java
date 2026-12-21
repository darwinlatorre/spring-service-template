package com.example.servicetemplate.products.infrastructure.adapter.in.rest.dto.res;

import java.util.UUID;

public record CreateProductRes(
        UUID id
) {
    public static CreateProductRes from(UUID id) {
        return new CreateProductRes(id);
    }
}
