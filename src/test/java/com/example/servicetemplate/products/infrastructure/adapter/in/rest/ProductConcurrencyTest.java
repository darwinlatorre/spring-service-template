package com.example.servicetemplate.products.infrastructure.adapter.in.rest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.json.JsonAssert;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Two people who change the same product, from the HTTP request to the
 * database.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ProductConcurrencyTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient database;

    @Autowired
    private PlatformTransactionManager transactions;

    private UUID id;

    @BeforeEach
    void createProduct() throws Exception {
        var response = mvc.perform(
                post("/api/products").with(oidcLogin())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"SKU-%s","name":"Original","price":1}
                                """.formatted(UUID.randomUUID()))
        ).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        id = UUID.fromString(JsonPath.read(response, "$.id"));
    }

    @AfterEach
    void removeProduct() {
        database.sql("DELETE FROM products WHERE id = ?").param(id).update();
    }

    @Test
    void rejectsAnOldFormUntilTheProductIsReadAgain() throws Exception {
        save("First", 0).andExpect(status().isNoContent());
        var afterFirst = product();

        expectConcurrentUpdate(save("Second", 0).andReturn().getResponse());
        assertEquals(afterFirst, product());

        save("Second", JsonPath.read(afterFirst, "$.version")).andExpect(status().isNoContent());
        assertEquals("Second", JsonPath.read(product(), "$.name"));
        assertEquals(2, JsonPath.<Integer>read(product(), "$.version"));
    }

    @Test
    void savesOneOfTwoSimultaneousUpdatesAndAnswersTheOtherLikeAnOldForm() throws Exception {
        // Both requests have read the product when the lock ends, so only the database
        // can tell them apart.
        var responses = overlapping(
                "SELECT 1 FROM products WHERE id = ? FOR UPDATE",
                () -> save("First", 0).andReturn().getResponse(),
                () -> save("Second", 0).andReturn().getResponse()
        );

        assertEquals(
                List.of(204, 409),
                responses.stream().map(MockHttpServletResponse::getStatus).sorted().toList()
        );
        var firstWon = responses.getFirst().getStatus() == 204;
        var rejected = responses.get(firstWon ? 1 : 0);
        assertEquals(firstWon ? "First" : "Second", JsonPath.read(product(), "$.name"));
        assertEquals(1, JsonPath.<Integer>read(product(), "$.version"));
        expectConcurrentUpdate(rejected);
        assertEquals(rejected.getContentAsString(), save("Old", 0).andReturn().getResponse().getContentAsString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", ",\"version\":null"})
    void requiresTheVersion(String version) throws Exception {
        var before = product();

        update("{\"name\":\"Changed\",\"price\":2" + version + "}")
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("version"))
                .andExpect(jsonPath("$.errors[0].message").value("must not be null"));

        assertEquals(before, product());
    }

    @Test
    void deletesTheCurrentProductWithoutAVersion() throws Exception {
        save("Changed", 0).andExpect(status().isNoContent());

        remove().andExpect(status().isNoContent());

        save("Restored", 1)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
    }

    @Test
    void rejectsADeletionThatOverlapsAnUpdate() throws Exception {
        var responses = overlapping(
                "UPDATE products SET name = 'Winner', version = version + 1 WHERE id = ? RETURNING 1",
                () -> remove().andReturn().getResponse()
        );

        expectConcurrentUpdate(responses.getFirst());
        assertEquals("Winner", JsonPath.read(product(), "$.name"));
    }

    /**
     * Sends the requests while a transaction holds the product, and commits it once
     * all of them wait to write.
     */
    @SafeVarargs
    private List<MockHttpServletResponse> overlapping(
            String lockingSql,
            Callable<MockHttpServletResponse>... requests) throws Exception {
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var pending = new TransactionTemplate(transactions).execute(status -> {
                database.sql(lockingSql).param(id).query(Integer.class).single();
                var submitted = List.of(requests).stream().map(executor::submit).toList();
                awaitBlockedWrites(requests.length);
                return submitted;
            });
            var responses = new ArrayList<MockHttpServletResponse>();
            for (var response : pending) {
                responses.add(response.get(15, TimeUnit.SECONDS));
            }
            return responses;
        }
    }

    private void awaitBlockedWrites(int expected) {
        var deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (database.sql("SELECT count(*) FROM pg_locks WHERE NOT granted").query(Integer.class)
                .single() < expected) {
            assertTrue(System.nanoTime() < deadline, "The requests did not reach the database");
            Thread.onSpinWait();
        }
    }

    private ResultActions save(String name, int version) throws Exception {
        return update("{\"name\":\"%s\",\"price\":2,\"version\":%d}".formatted(name, version));
    }

    private ResultActions update(String body) throws Exception {
        return mvc.perform(
                put("/api/products/{id}", id).with(oidcLogin())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
        );
    }

    private ResultActions remove() throws Exception {
        return mvc.perform(delete("/api/products/{id}", id).with(oidcLogin()).with(csrf()));
    }

    private String product() throws Exception {
        return mvc.perform(get("/api/products/{id}", id).with(oidcLogin()))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    private void expectConcurrentUpdate(MockHttpServletResponse response) throws Exception {
        assertEquals(409, response.getStatus());
        assertEquals(MediaType.APPLICATION_PROBLEM_JSON_VALUE, response.getContentType());
        JsonAssert.comparator(JsonCompareMode.STRICT).assertIsMatch("""
                {
                  "title": "Conflict",
                  "status": 409,
                  "detail": "The product was changed by another request. Read it again and retry.",
                  "code": "PRODUCT_CONCURRENT_UPDATE"
                }
                """, response.getContentAsString());
    }
}
