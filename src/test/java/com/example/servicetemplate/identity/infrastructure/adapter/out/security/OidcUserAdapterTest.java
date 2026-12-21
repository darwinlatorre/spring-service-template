package com.example.servicetemplate.identity.infrastructure.adapter.out.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.assertTrue;

class OidcUserAdapterTest {
    private final OidcUserAdapter adapter = new OidcUserAdapter();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void findsNoUserWithoutAnAuthentication() {
        assertTrue(adapter.current().isEmpty());
    }

    @Test
    void findsNoUserWhenThePrincipalIsNotAnOidcUser() {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("ana", "secret"));

        assertTrue(adapter.current().isEmpty());
    }
}
