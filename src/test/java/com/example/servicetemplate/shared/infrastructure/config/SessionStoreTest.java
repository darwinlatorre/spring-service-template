package com.example.servicetemplate.shared.infrastructure.config;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class SessionStoreTest {
    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void clearSessions() {
        jdbc.update("DELETE FROM spring_session");
    }

    @Test
    void storesTheLoginSessionInTheDatabase() throws Exception {
        var response = startLogin();

        assertThat(response.statusCode()).isEqualTo(302);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM spring_session", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM spring_session_attributes", Integer.class))
                .isPositive();
    }

    @Test
    void keepsTheSessionCookieHardened() throws Exception {
        var sessionCookie = startLogin().headers()
                .allValues("Set-Cookie")
                .stream()
                .filter(cookie -> cookie.startsWith("SESSION="))
                .findFirst();

        assertThat(sessionCookie).hasValueSatisfying(
                cookie -> assertThat(cookie).contains("HttpOnly", "Secure", "SameSite=Lax")
        );
    }

    @Test
    void deletesTheStoredSessionOnLogout() throws Exception {
        var cookies = startLogin().headers().allValues("Set-Cookie");
        var session = cookieValue(cookies, "SESSION");
        var csrf = cookieValue(cookies, "XSRF-TOKEN");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM spring_session", Integer.class)).isEqualTo(1);

        try (var client = HttpClient.newHttpClient()) {
            var logout = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/logout"))
                    .header("Cookie", "SESSION=" + session + "; XSRF-TOKEN=" + csrf)
                    .header("X-XSRF-TOKEN", csrf)
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();
            assertThat(client.send(logout, HttpResponse.BodyHandlers.discarding()).statusCode()).isEqualTo(202);
        }

        assertThat(jdbc.queryForObject("SELECT count(*) FROM spring_session", Integer.class)).isZero();
    }

    private static String cookieValue(List<String> setCookies, String name) {
        return setCookies.stream()
                .filter(cookie -> cookie.startsWith(name + "="))
                .map(cookie -> cookie.substring(name.length() + 1, cookie.indexOf(';')))
                .findFirst()
                .orElseThrow();
    }

    private HttpResponse<Void> startLogin() throws Exception {
        try (var client = HttpClient.newHttpClient()) {
            var request = HttpRequest
                    .newBuilder(URI.create("http://localhost:" + port + SecurityConfiguration.LOGIN_PATH))
                    .build();
            return client.send(request, HttpResponse.BodyHandlers.discarding());
        }
    }
}
