package com.example.servicetemplate.products.infrastructure.adapter.in.rest;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import com.example.servicetemplate.products.infrastructure.adapter.in.rest.dto.res.CreateProductRes;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import org.springframework.http.MediaType;

/**
 * The documented responses of the product operations, composed so the
 * controller declares each status with one annotation.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class ProductOpenApiResponses {
    @Target(ElementType.TYPE)
    @Retention(RetentionPolicy.RUNTIME)
    @ApiResponse(
            responseCode = "400",
            description = "Invalid request or unsupported API version.",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE)
    )
    @interface BadRequest {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @ApiResponse(
            responseCode = "201",
            description = "Product created.",
            headers = @Header(
                    name = "Location",
                    description = "URL of the new product.",
                    schema = @Schema(type = "string", format = "uri")
            ),
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = CreateProductRes.class)
            )
    )
    @interface Created {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @ApiResponse(responseCode = "200", description = "Product found.")
    @interface Found {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @ApiResponse(responseCode = "200", description = "Page of matching products.")
    @interface Listed {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @ApiResponse(responseCode = "204", description = "Product updated.", content = @Content)
    @interface Updated {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @ApiResponse(responseCode = "204", description = "Product deleted.", content = @Content)
    @interface Deleted {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @ApiResponse(
            responseCode = "404",
            description = "No active product matches the ID.",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE)
    )
    @interface NotFound {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @ApiResponse(
            responseCode = "409",
            description = "SKU already reserved.",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE)
    )
    @interface DuplicateSku {
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @ApiResponse(
            responseCode = "409",
            description = "Another request changed the product first. Read it again and retry.",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE)
    )
    @interface ConcurrentUpdate {
    }
}
