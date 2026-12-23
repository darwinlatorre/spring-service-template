package com.example.servicetemplate.products.infrastructure.adapter.in.rest;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import jakarta.servlet.ServletException;

import com.example.servicetemplate.products.application.command.create.CreateProductCommand;
import com.example.servicetemplate.products.application.command.update.UpdateProductCommand;
import com.example.servicetemplate.products.application.exception.DuplicateProductSkuException;
import com.example.servicetemplate.products.application.exception.ProductNotFoundException;
import com.example.servicetemplate.products.application.exception.StaleProductVersionException;
import com.example.servicetemplate.products.application.port.in.CreateProductUseCase;
import com.example.servicetemplate.products.application.port.in.DeleteProductUseCase;
import com.example.servicetemplate.products.application.port.in.GetProductUseCase;
import com.example.servicetemplate.products.application.port.in.ListProductsUseCase;
import com.example.servicetemplate.products.application.port.in.UpdateProductUseCase;
import com.example.servicetemplate.products.application.query.list.ListProductsQuery;
import com.example.servicetemplate.products.application.query.result.ProductResult;
import com.example.servicetemplate.products.domain.exception.InvalidProductException;
import com.example.servicetemplate.shared.infrastructure.adapter.in.web.exception.mapper.ValidationErrorMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(ValidationErrorMapper.class)
class ProductControllerTest {
    private static final UUID PRODUCT_ID = UUID.fromString("6a673a0b-dead-47a5-9f01-021b17ffd033");
    private static final ProductResult PRODUCT = new ProductResult(
            PRODUCT_ID,
            "SKU-1",
            "Notebook",
            new BigDecimal("12.50"),
            3
    );

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CreateProductUseCase createProduct;

    @MockitoBean
    private GetProductUseCase getProduct;

    @MockitoBean
    private ListProductsUseCase listProducts;

    @MockitoBean
    private UpdateProductUseCase updateProduct;

    @MockitoBean
    private DeleteProductUseCase deleteProduct;

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = "1")
    void createsProductAndReturnsOnlyItsId(String version) throws Exception {
        var id = UUID.fromString("6a673a0b-dead-47a5-9f01-021b17ffd033");
        var command = new CreateProductCommand(
                "SKU-1",
                "Notebook",
                new BigDecimal("12.50")
        );
        when(createProduct.handle(command)).thenReturn(id);

        var request = post("https://catalog.example:8443/shop/api/products?source=client")
                .contextPath("/shop")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"sku":"SKU-1","name":"Notebook","price":12.50}
                        """);
        if (version != null) {
            request.header("API-Version", version);
        }

        mvc.perform(request)
                .andExpect(status().isCreated())
                .andExpect(
                        header().string(HttpHeaders.LOCATION, "https://catalog.example:8443/shop/api/products/" + id)
                )
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().string("{\"id\":\"" + id + "\"}"));

        verify(createProduct).handle(command);
    }

    @Test
    void rejectsAnUnsupportedVersionWithoutCallingTheUseCase() throws Exception {
        when(createProduct.handle(any())).thenReturn(UUID.fromString("6a673a0b-dead-47a5-9f01-021b17ffd033"));

        mvc.perform(
                post("/api/products")
                        .header("API-Version", "2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"SKU-1","name":"Notebook","price":12.50}
                                """)
        )
                .andExpect(status().isBadRequest());

        verifyNoUseCaseInteractions();
    }

    @Test
    void returnsProblemDetailsForInvalidBodyFieldsWithoutCallingTheUseCase() throws Exception {
        mvc.perform(
                post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"","name":"Notebook","price":-1}
                                """)
        )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.type").doesNotExist())
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.detail").value("Invalid request content."))
                .andExpect(jsonPath("$.errors[*].field", containsInAnyOrder("sku", "price")))
                .andExpect(jsonPath("$.errors[0].message").isNotEmpty())
                .andExpect(jsonPath("$.errors[1].message").isNotEmpty());

        verifyNoUseCaseInteractions();
    }

    @Test
    void returnsProblemDetailsForAnUnreadableBodyWithoutValidationErrors() throws Exception {
        mvc.perform(
                post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\":")
        )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.detail").value("Failed to read request"))
                .andExpect(jsonPath("$.code").doesNotExist())
                .andExpect(jsonPath("$.errors").doesNotExist());
        verifyNoUseCaseInteractions();
    }

    @Test
    void returnsProblemDetailsForAnInvalidPathArgumentWithoutValidationErrors() throws Exception {
        mvc.perform(get("/api/products/not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("Failed to convert 'id' with value: 'not-a-uuid'"))
                .andExpect(jsonPath("$.errors").doesNotExist());
        verifyNoUseCaseInteractions();
    }

    @Test
    void usesSpringMvcConversionForAnAbbreviatedUuid() throws Exception {
        var id = UUID.fromString("00000001-0001-0001-0001-000000000001");
        when(getProduct.handle(id)).thenThrow(new ProductNotFoundException(id));

        mvc.perform(get("/api/products/1-1-1-1-1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
        verify(getProduct).handle(id);
    }

    @Test
    void returnsDefaultProblemDetailsAndAllowHeaderForAnUnsupportedMethod() throws Exception {
        mvc.perform(patch("/api/products/{id}", PRODUCT_ID))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string(HttpHeaders.ALLOW, containsString("GET")))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.title").value("Method Not Allowed"));
        verifyNoUseCaseInteractions();
    }

    @Test
    void mapsProductNotFoundExceptionWithItsCodeAndDefaultTitle() throws Exception {
        when(getProduct.handle(PRODUCT_ID)).thenThrow(new ProductNotFoundException(PRODUCT_ID));

        mvc.perform(get("/api/products/{id}", PRODUCT_ID))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.detail").value("Product with ID " + PRODUCT_ID + " was not found."))
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
    }

    @Test
    void getsAnActiveProduct() throws Exception {
        when(getProduct.handle(PRODUCT_ID)).thenReturn(PRODUCT);

        mvc.perform(get("/api/products/{id}", PRODUCT_ID).header("API-Version", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(PRODUCT_ID.toString()))
                .andExpect(jsonPath("$.sku").value("SKU-1"))
                .andExpect(jsonPath("$.name").value("Notebook"))
                .andExpect(jsonPath("$.price").value(12.5))
                .andExpect(jsonPath("$.version").value(3));
    }

    @Test
    void returnsConflictForADuplicateSkuWithoutLeakingPersistenceDetails() throws Exception {
        when(createProduct.handle(any())).thenThrow(
                new DuplicateProductSkuException(
                        new IllegalStateException("Internal database details")
                )
        );

        mvc.perform(
                post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"SKU-1","name":"Notebook","price":12.50}
                                """)
        )
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Conflict"))
                .andExpect(jsonPath("$.detail").value("A product with this SKU already exists."))
                .andExpect(jsonPath("$.code").value("DUPLICATE_PRODUCT_SKU"))
                .andExpect(jsonPath("$.errors").doesNotExist());
    }

    @Test
    void returnsNotFoundForAnInactiveOrMissingProduct() throws Exception {
        when(getProduct.handle(PRODUCT_ID)).thenThrow(new ProductNotFoundException(PRODUCT_ID));

        mvc.perform(get("/api/products/{id}", PRODUCT_ID))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
        verify(getProduct).handle(PRODUCT_ID);
    }

    @Test
    void listsTheRequestedPageAndDefaultsToTheFirstPage() throws Exception {
        var third = unfiltered(PageRequest.of(2, 5, Sort.by("sku")));
        var first = unfiltered(PageRequest.of(0, 20, Sort.by("sku")));
        when(listProducts.handle(third)).thenReturn(new PageImpl<>(List.of(PRODUCT), third.pageable(), 11));
        when(listProducts.handle(first)).thenReturn(new PageImpl<>(List.of(), first.pageable(), 0));

        mvc.perform(get("/api/products").param("page", "2").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(PRODUCT_ID.toString()))
                .andExpect(jsonPath("$.page.number").value(2))
                .andExpect(jsonPath("$.page.size").value(5))
                .andExpect(jsonPath("$.page.totalElements").value(11))
                .andExpect(jsonPath("$.page.totalPages").value(3));
        mvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"content":[],"page":{"size":20,"number":0,"totalElements":0,"totalPages":0}}
                        """, JsonCompareMode.STRICT));
        verify(listProducts).handle(first);
    }

    @Test
    void passesOptionalFiltersPaginationAndSortToTheUseCase() throws Exception {
        var query = new ListProductsQuery(
                PageRequest.of(1, 10, Sort.by(Sort.Order.desc("price"), Sort.Order.asc("name"))),
                "SKU-1",
                "Note",
                new BigDecimal("10.00"),
                new BigDecimal("15.00")
        );
        when(listProducts.handle(query)).thenReturn(new PageImpl<>(List.of(PRODUCT), query.pageable(), 11));

        mvc.perform(
                get("/api/products")
                        .param("page", "1")
                        .param("size", "10")
                        .param("sort", "price,desc", "name")
                        .param("sku", "SKU-1")
                        .param("name", "Note")
                        .param("minPrice", "10.00")
                        .param("maxPrice", "15.00")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(PRODUCT_ID.toString()))
                .andExpect(jsonPath("$.page.totalElements").value(11));
        verify(listProducts).handle(query);
    }

    @Test
    void rejectsAnInvertedPriceRange() throws Exception {
        mvc.perform(get("/api/products").param("minPrice", "20").param("maxPrice", "10"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[0].field").value("priceRangeValid"))
                .andExpect(jsonPath("$.errors[0].message").value("minPrice must be less than or equal to maxPrice"));
        verifyNoUseCaseInteractions();
    }

    @ParameterizedTest
    @ValueSource(strings = {"1e999999", "-1", "0.001"})
    void rejectsAPriceFilterThatNoProductCanHave(String price) throws Exception {
        for (var field : List.of("minPrice", "maxPrice")) {
            mvc.perform(get("/api/products").param(field, price))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.errors[0].field").value(field));
        }
        verifyNoUseCaseInteractions();
    }

    @Test
    void doesNotEchoARejectedFieldBindingValue() throws Exception {
        var rejected = "synthetic-price-marker";
        mvc.perform(get("/api/products").param("minPrice", rejected))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Invalid request content."))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[0].field").value("minPrice"))
                .andExpect(jsonPath("$.errors[0].message").value("Invalid value."))
                .andExpect(content().string(not(containsString(rejected))));
        verifyNoUseCaseInteractions();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void updatesNameAndPriceOrReturnsNotFound(boolean updated) throws Exception {
        var command = new UpdateProductCommand(
                PRODUCT_ID,
                3,
                "Planner",
                new BigDecimal("15.50")
        );
        if (!updated) {
            doThrow(new ProductNotFoundException(PRODUCT_ID)).when(updateProduct).handle(command);
        }

        var response = mvc.perform(
                put("/api/products/{id}", PRODUCT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Planner","price":15.50,"version":3}
                                """)
        )
                .andExpect(status().is(updated ? HttpStatus.NO_CONTENT.value() : HttpStatus.NOT_FOUND.value()));
        if (updated) {
            response.andExpect(content().string(""));
        } else {
            response.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
        }
        verify(updateProduct).handle(command);
    }

    @Test
    void rejectsAnInvalidUpdateBeforeCallingTheUseCase() throws Exception {
        mvc.perform(
                put("/api/products/{id}", PRODUCT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","price":-1,"version":3}
                                """)
        )
                .andExpect(status().isBadRequest());
        verifyNoUseCaseInteractions();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void deletesAnActiveProductOrReturnsNotFound(boolean deleted) throws Exception {
        if (!deleted) {
            doThrow(new ProductNotFoundException(PRODUCT_ID)).when(deleteProduct).handle(PRODUCT_ID);
        }

        var response = mvc.perform(delete("/api/products/{id}", PRODUCT_ID))
                .andExpect(status().is(deleted ? HttpStatus.NO_CONTENT.value() : HttpStatus.NOT_FOUND.value()));
        if (deleted) {
            response.andExpect(content().string(""));
        } else {
            response.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
        }
        verify(deleteProduct).handle(PRODUCT_ID);
    }

    @Test
    void returnsConflictWhenAConcurrentUpdateWins() throws Exception {
        doThrow(new StaleProductVersionException(PRODUCT_ID))
                .when(updateProduct)
                .handle(any());

        mvc.perform(
                put("/api/products/{id}", PRODUCT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Planner","price":15.00,"version":3}
                                """)
        )
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Conflict"))
                .andExpect(
                        jsonPath("$.detail")
                                .value("The product was changed by another request. Read it again and retry.")
                )
                .andExpect(jsonPath("$.code").value("PRODUCT_CONCURRENT_UPDATE"));
    }

    @Test
    void reportsADomainRuleViolationAsAValidationError() throws Exception {
        when(createProduct.handle(any())).thenThrow(new InvalidProductException("price", "Price is not allowed"));

        mvc.perform(
                post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"SKU-1","name":"Notebook","price":12.50}
                                """)
        )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.detail").value("Invalid request content."))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("price"))
                .andExpect(jsonPath("$.errors[0].message").value("Price is not allowed"));
    }

    @Test
    void hidesUnexpectedFailuresBehindAGenericProblem() throws Exception {
        when(getProduct.handle(PRODUCT_ID)).thenThrow(new IllegalStateException("secret internal detail"));

        mvc.perform(get("/api/products/{id}", PRODUCT_ID))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Internal Server Error"))
                .andExpect(jsonPath("$.detail").value("An unexpected error occurred."))
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(content().string(not(containsString("secret internal detail"))));
    }

    @Test
    void leavesAccessDecisionsToSpringSecurity() {
        when(getProduct.handle(PRODUCT_ID)).thenThrow(new AccessDeniedException("Denied"));

        var failure = assertThrows(
                ServletException.class,
                () -> mvc.perform(get("/api/products/{id}", PRODUCT_ID))
        );
        assertInstanceOf(AccessDeniedException.class, failure.getCause());
    }

    private static ListProductsQuery unfiltered(Pageable pageable) {
        return new ListProductsQuery(pageable, null, null, null, null);
    }

    private void verifyNoUseCaseInteractions() {
        verifyNoInteractions(createProduct, getProduct, listProducts, updateProduct, deleteProduct);
    }
}
