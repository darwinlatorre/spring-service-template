package com.example.servicetemplate;

import org.junit.jupiter.api.Test;

import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.core.env.Environment;
import org.springframework.core.env.StandardEnvironment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ApplicationProfilesTest {

    @Test
    void baseKeepsDocumentationOffAndTheSessionCookieSecure() {
        var environment = environment();

        assertEquals("false", environment.getProperty("springdoc.api-docs.enabled"));
        assertEquals("false", environment.getProperty("springdoc.swagger-ui.enabled"));
        assertEquals("true", environment.getProperty("server.servlet.session.cookie.secure"));
        assertFalse(environment.containsProperty("spring.datasource.url"));
    }

    @Test
    void everyProfileAppliesFlywayMigrationsAtStartup() {
        assertEquals("true", environment().getProperty("spring.flyway.enabled"));
        assertEquals(
                "true",
                environment("dev", "DB_USERNAME=dev-user", "DB_PASSWORD=dev-password")
                        .getProperty("spring.flyway.enabled")
        );
        assertEquals("true", environment("prod").getProperty("spring.flyway.enabled"));
    }

    @Test
    void devTargetsTheLocalDatabaseAndEnablesDocumentation() {
        var environment = environment("dev", "DB_USERNAME=dev-user", "DB_PASSWORD=dev-password");

        assertEquals("jdbc:postgresql://127.0.0.1:5434/dev", environment.getProperty("spring.datasource.url"));
        assertEquals("dev-user", environment.getProperty("spring.datasource.username"));
        assertEquals("true", environment.getProperty("springdoc.api-docs.enabled"));
        assertEquals("true", environment.getProperty("springdoc.swagger-ui.enabled"));
        assertEquals("true", environment.getProperty("springdoc.swagger-ui.csrf.enabled"));
        assertEquals("false", environment.getProperty("server.servlet.session.cookie.secure"));
        assertEquals("DEBUG", environment.getProperty("logging.level.com.example.servicetemplate"));
    }

    @Test
    void prodReadsTheDatabaseFromTheEnvironmentAndKeepsBaseSecurity() {
        var environment = environment(
                "prod",
                "DB_URL=jdbc:postgresql://db.internal:5432/app",
                "DB_USERNAME=app",
                "DB_PASSWORD=secret"
        );

        assertEquals("jdbc:postgresql://db.internal:5432/app", environment.getProperty("spring.datasource.url"));
        assertEquals("app", environment.getProperty("spring.datasource.username"));
        assertEquals("false", environment.getProperty("springdoc.api-docs.enabled"));
        assertEquals("true", environment.getProperty("server.servlet.session.cookie.secure"));
    }

    @Test
    void theRetiredLocalProfileNoLongerEnablesAnything() {
        var environment = environment("local");

        assertEquals("false", environment.getProperty("springdoc.api-docs.enabled"));
        assertEquals("true", environment.getProperty("server.servlet.session.cookie.secure"));
    }

    private static Environment environment(String profile, String... properties) {
        var isolated = new StandardEnvironment();
        isolated.getPropertySources().remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
        var builder = new SpringApplicationBuilder(Configuration.class)
                .environment(isolated)
                .web(WebApplicationType.NONE)
                .properties(properties);
        if (profile != null) {
            builder.profiles(profile);
        }
        try (var context = builder.run()) {
            return context.getEnvironment();
        }
    }

    private static Environment environment() {
        return environment(null);
    }

    static class Configuration {
    }
}
