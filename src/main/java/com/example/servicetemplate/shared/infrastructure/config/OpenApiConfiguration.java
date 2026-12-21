package com.example.servicetemplate.shared.infrastructure.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class OpenApiConfiguration {
    @Bean
    OpenAPI openApi() {
        return new OpenAPI().info(
                new Info()
                        .title("Product Catalog API")
                        .version("1")
                        .description("Send API-Version: 1 or omit the header to use the default version.")
        );
    }
}
