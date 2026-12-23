package com.example.servicetemplate.products.infrastructure.adapter.in.rest;

import java.math.BigDecimal;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.example.servicetemplate.products.application.command.create.CreateProductCommand;
import com.example.servicetemplate.products.application.port.in.CreateProductUseCase;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Paging, sorting, and filter text from the HTTP request to the database. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProductListApiTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private CreateProductUseCase createProduct;

    @Test
    void returnsThePageWithItsTotals() throws Exception {
        var id = created("A", "Notebook", "12.50");

        list("")
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {
                          "content": [{"id": "%s", "sku": "A", "name": "Notebook", "price": 12.50, "version": 0}],
                          "page": {"size": 20, "number": 0, "totalElements": 1, "totalPages": 1}
                        }
                        """.formatted(id), JsonCompareMode.STRICT));
    }

    @ParameterizedTest
    @CsvSource({"0, A B", "1, C D", "2, E", "3, ''"})
    void reportsTheSameTotalsOnEveryPage(int page, String skus) throws Exception {
        for (var sku : List.of("E", "C", "A", "D", "B")) {
            created(sku, "Notebook", "1");
        }

        var response = list("size=2&page=" + page)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.number").value(page))
                .andExpect(jsonPath("$.page.size").value(2))
                .andExpect(jsonPath("$.page.totalElements").value(5))
                .andExpect(jsonPath("$.page.totalPages").value(3));

        assertEquals(skus.isEmpty() ? List.of() : List.of(skus.split(" ")), values(response, "sku"));
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                    "'' | A B C",
                    "sort=sku,desc | C B A",
                    "sort=name | C A B",
                    "sort=price,desc&sort=sku,desc | A C B",
                    "sort=price&sort=name,desc | B C A"
            }
    )
    void sortsByTheAllowedProperties(String query, String skus) throws Exception {
        created("A", "Notebook", "3");
        created("B", "Planner", "2");
        created("C", "Eraser", "2");

        var listed = values(list(query).andExpect(status().isOk()), "sku");

        assertEquals(List.of(skus.split(" ")), listed);
    }

    @ParameterizedTest
    @ValueSource(strings = {"name", "price,desc"})
    void ordersEqualProductsByIdAcrossPages(String sort) throws Exception {
        for (var i = 0; i < 12; i++) {
            created("SKU-" + i, "Notebook", "1");
        }

        var ids = new ArrayList<String>();
        for (var page = 0; page < 3; page++) {
            ids.addAll(values(list("size=5&page=" + page + "&sort=" + sort).andExpect(status().isOk()), "id"));
        }

        assertEquals(12, ids.size());
        assertEquals(ids.stream().sorted().distinct().toList(), ids);
    }

    @ParameterizedTest
    @CsvSource({"size=0, 0, 20", "size=101, 0, 100", "size=many, 0, 20", "page=-1, 0, 20"})
    void adjustsAnInvalidPageRequest(String query, int page, int size) throws Exception {
        list(query)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.number").value(page))
                .andExpect(jsonPath("$.page.size").value(size));
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                    "sort=version | sort | Sort by sku, name, or price",
                    "sort=name&sort=deleted,desc | sort | Sort by sku, name, or price",
                    "sort=price,sideways | sort | Sort by sku, name, or price",
                    "page=2147483647&size=100 | page | Page is too large"
            }
    )
    void rejectsAnUnknownSortAndAPageBeyondTheDatabaseLimit(String query, String field, String message)
            throws Exception {
        expectInvalidField(list(query), field, message);
    }

    @Test
    void acceptsTheLastPageTheDatabaseCanReach() throws Exception {
        list("page=21474836&size=100")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"sku, SKU", "name, Name"})
    void rejectsNullCharactersInTheFilters(String filter, String label) throws Exception {
        expectInvalidField(list(filter + "=note%00book"), filter, label + " must not contain null characters");
    }

    @ParameterizedTest
    @CsvSource({"sku, SKU", "name, Name"})
    void rejectsNullCharactersInANewProduct(String field, String label) throws Exception {
        var body = """
                {"sku":"SKU-1","name":"Notebook","price":1}
                """.replace("\"" + field + "\":\"", "\"" + field + "\":\"\\u0000");

        expectInvalidField(
                mvc.perform(
                        post("/api/products").with(oidcLogin())
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body)
                ),
                field,
                label + " must not contain null characters"
        );
        list("").andExpect(jsonPath("$.content").isEmpty());
    }

    @Test
    void rejectsNullCharactersInAnUpdate() throws Exception {
        var id = created("A", "Notebook", "1");

        expectInvalidField(
                mvc.perform(
                        put("/api/products/{id}", id).with(oidcLogin())
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"name\":\"Plan\\u0000ner\",\"price\":1,\"version\":0}")
                ),
                "name",
                "Name must not contain null characters"
        );
        list("").andExpect(jsonPath("$.content[0].name").value("Notebook"));
    }

    @Test
    void sendsTheSearchTextAsABoundParameter() throws Exception {
        created("WOOL-A", "It's 100% wool!", "1");
        created("WOOL-B", "It's 100 wool", "1");
        var statements = new ListAppender<ILoggingEvent>();
        var logger = (Logger) LoggerFactory.getLogger("org.hibernate.SQL");
        var previousLevel = logger.getLevel();
        statements.start();
        logger.addAppender(statements);
        logger.setLevel(Level.DEBUG);
        try {
            assertEquals(
                    List.of("WOOL-A"),
                    values(list("sku=WOOL-A&name=IT'S%20100%25%20WOOL!").andExpect(status().isOk()), "sku")
            );
        } finally {
            logger.setLevel(previousLevel);
            logger.detachAppender(statements);
        }

        assertFalse(statements.list.isEmpty());
        assertTrue(
                statements.list.stream().noneMatch(event -> event.getFormattedMessage().toLowerCase().contains("wool")),
                () -> "The search text is part of the SQL: " + statements.list
        );
    }

    private UUID created(String sku, String name, String price) {
        return createProduct.handle(new CreateProductCommand(sku, name, new BigDecimal(price)));
    }

    private ResultActions list(String query) throws Exception {
        return mvc.perform(get(URI.create("/api/products?" + query)).with(oidcLogin()));
    }

    private static List<String> values(ResultActions response, String property) throws Exception {
        return JsonPath.read(response.andReturn().getResponse().getContentAsString(), "$.content[*]." + property);
    }

    private static void expectInvalidField(ResultActions response, String field, String message) throws Exception {
        response.andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Invalid request content."))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value(field))
                .andExpect(jsonPath("$.errors[0].message").value(message));
    }
}
