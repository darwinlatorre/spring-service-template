package com.example.servicetemplate.products.infrastructure.adapter.in.rest;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"springdoc.api-docs.enabled=true", "springdoc.swagger-ui.enabled=true"})
@AutoConfigureMockMvc
class ProductOpenApiTest {
    @Autowired
    private MockMvc mvc;

    @Test
    void publishesTheProductContractAndSwaggerUiWhenEnabled() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Product Catalog API"))
                .andExpect(jsonPath("$.info.version").value("1"))
                .andExpect(
                        jsonPath("$.info.description")
                                .value("Send API-Version: 1 or omit the header to use the default version.")
                )
                .andExpect(
                        jsonPath("$.tags[?(@.name == 'Products')].description")
                                .value(
                                        hasItems(
                                                "Manage the product catalog. Deleted products are hidden but retain their SKU."
                                        )
                                )
                )
                .andExpect(
                        jsonPath("$.paths['/api/products'].post.responses['400'].content['application/problem+json']")
                                .exists()
                )
                .andExpect(
                        jsonPath("$.paths['/api/products'].get.responses['400'].content['application/problem+json']")
                                .exists()
                )
                .andExpect(
                        jsonPath(
                                "$.paths['/api/products/{id}'].get.responses['400'].content['application/problem+json']"
                        ).exists()
                )
                .andExpect(
                        jsonPath(
                                "$.paths['/api/products/{id}'].put.responses['400'].content['application/problem+json']"
                        ).exists()
                )
                .andExpect(
                        jsonPath(
                                "$.paths['/api/products/{id}'].delete.responses['400'].content['application/problem+json']"
                        ).exists()
                )
                .andExpect(jsonPath("$.paths['/api/products'].post.responses['404']").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/products'].get.responses['404']").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/products'].post.responses['201'].headers.Location").exists())
                .andExpect(
                        jsonPath("$.paths['/api/products'].post.responses['409'].content['application/problem+json']")
                                .exists()
                )
                .andExpect(
                        jsonPath(
                                "$.paths['/api/products'].get.parameters[*].name",
                                hasItems("page", "size", "sort", "sku", "name", "minPrice", "maxPrice")
                        )
                )
                .andExpect(
                        jsonPath(
                                "$.paths['/api/products'].get.responses['200'].content[*].schema['$ref']",
                                hasItems("#/components/schemas/PagedModelGetProductRes")
                        )
                )
                .andExpect(
                        jsonPath("$.components.schemas.PagedModelGetProductRes.properties.content.type").value("array")
                )
                .andExpect(
                        jsonPath("$.components.schemas.PageMetadata.properties.keys()")
                                .value(hasItems("size", "number", "totalElements", "totalPages"))
                )
                .andExpect(
                        jsonPath(
                                "$.paths['/api/products/{id}'].get.responses['404'].content['application/problem+json']"
                        )
                                .exists()
                )
                .andExpect(
                        jsonPath(
                                "$.paths['/api/products/{id}'].put.responses['404'].content['application/problem+json']"
                        ).exists()
                )
                .andExpect(
                        jsonPath(
                                "$.paths['/api/products/{id}'].delete.responses['404'].content['application/problem+json']"
                        ).exists()
                )
                .andExpect(
                        jsonPath(
                                "$.paths['/api/products/{id}'].put.responses['409'].content['application/problem+json']"
                        ).exists()
                )
                .andExpect(
                        jsonPath(
                                "$.paths['/api/products/{id}'].delete.responses['409'].content['application/problem+json']"
                        ).exists()
                )
                .andExpect(jsonPath("$.components.schemas.UpdateProductReq.required", hasItems("version")))
                .andExpect(jsonPath("$.components.schemas.GetProductRes.properties.version").exists())
                .andExpect(jsonPath("$.paths['/api/products/{id}'].put.responses['204'].content").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/products/{id}'].delete.responses['204'].content").doesNotExist());

        mvc.perform(get("/v3/api-docs.yaml"))
                .andExpect(status().isOk());
        mvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection());
    }
}
