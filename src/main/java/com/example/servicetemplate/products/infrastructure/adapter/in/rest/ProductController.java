package com.example.servicetemplate.products.infrastructure.adapter.in.rest;

import java.util.UUID;

import jakarta.validation.Valid;

import com.example.servicetemplate.products.application.port.in.CreateProductUseCase;
import com.example.servicetemplate.products.application.port.in.DeleteProductUseCase;
import com.example.servicetemplate.products.application.port.in.GetProductUseCase;
import com.example.servicetemplate.products.application.port.in.ListProductsUseCase;
import com.example.servicetemplate.products.application.port.in.UpdateProductUseCase;
import com.example.servicetemplate.products.infrastructure.adapter.in.rest.dto.req.CreateProductReq;
import com.example.servicetemplate.products.infrastructure.adapter.in.rest.dto.req.ListProductsReq;
import com.example.servicetemplate.products.infrastructure.adapter.in.rest.dto.req.UpdateProductReq;
import com.example.servicetemplate.products.infrastructure.adapter.in.rest.dto.res.CreateProductRes;
import com.example.servicetemplate.products.infrastructure.adapter.in.rest.dto.res.GetProductRes;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Tag(
        name = "Products",
        description = "Manage the product catalog. Deleted products are hidden but retain their SKU."
)
@ProductOpenApiResponses.BadRequest
class ProductController {
    private final CreateProductUseCase createProduct;
    private final GetProductUseCase getProduct;
    private final ListProductsUseCase listProducts;
    private final UpdateProductUseCase updateProduct;
    private final DeleteProductUseCase deleteProduct;

    @Operation(summary = "Create a product")
    @ProductOpenApiResponses.Created
    @ProductOpenApiResponses.DuplicateSku
    @PostMapping(version = "1")
    ResponseEntity<CreateProductRes> create(@Valid @RequestBody CreateProductReq request) {
        var id = createProduct.handle(request.toCommand());
        var location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .pathSegment(id.toString())
                .build()
                .toUri();
        return ResponseEntity.created(location).body(CreateProductRes.from(id));
    }

    @Operation(summary = "Get an active product by ID")
    @ProductOpenApiResponses.Found
    @ProductOpenApiResponses.NotFound
    @GetMapping(path = "/{id}", version = "1")
    GetProductRes findById(@PathVariable("id") UUID id) {
        return GetProductRes.from(getProduct.handle(id));
    }

    @Operation(
            summary = "Filter, sort, and page the active products",
            description = "Sort by sku, name, or price, for example sort=price,desc. The size is at most 100."
    )
    @ProductOpenApiResponses.Listed
    @GetMapping(version = "1")
    PagedModel<GetProductRes> list(
            @ParameterObject @Valid @ModelAttribute ListProductsReq request,
            @ParameterObject @PageableDefault(size = 20, sort = "sku") Pageable pageable) {
        return new PagedModel<>(listProducts.handle(request.toQuery(pageable)).map(GetProductRes::from));
    }

    @Operation(summary = "Update a product's name and price")
    @ProductOpenApiResponses.Updated
    @ProductOpenApiResponses.NotFound
    @ProductOpenApiResponses.ConcurrentUpdate
    @PutMapping(path = "/{id}", version = "1")
    ResponseEntity<Void> update(@PathVariable("id") UUID id, @Valid @RequestBody UpdateProductReq request) {
        updateProduct.handle(request.toCommand(id));
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Soft-delete a product without releasing its SKU")
    @ProductOpenApiResponses.Deleted
    @ProductOpenApiResponses.NotFound
    @ProductOpenApiResponses.ConcurrentUpdate
    @DeleteMapping(path = "/{id}", version = "1")
    ResponseEntity<Void> delete(@PathVariable("id") UUID id) {
        deleteProduct.handle(id);
        return ResponseEntity.noContent().build();
    }
}
