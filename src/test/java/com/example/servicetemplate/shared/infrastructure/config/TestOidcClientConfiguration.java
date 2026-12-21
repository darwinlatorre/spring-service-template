package com.example.servicetemplate.shared.infrastructure.config;

import java.util.Map;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;

/**
 * An in-memory provider with explicit endpoints, so tests never run OIDC
 * discovery against a real server.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestOidcClientConfiguration {
    public static final String PROVIDER = "http://localhost:8081/realms/service-template";
    public static final String END_SESSION_ENDPOINT = PROVIDER + "/protocol/openid-connect/logout";

    public static ClientRegistration registration() {
        return ClientRegistration.withRegistrationId("oidc")
                .clientId("service-template")
                .clientSecret("test-only-secret")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
                .scope("openid", "profile", "email")
                .authorizationUri(PROVIDER + "/protocol/openid-connect/auth")
                .tokenUri(PROVIDER + "/protocol/openid-connect/token")
                .jwkSetUri(PROVIDER + "/protocol/openid-connect/certs")
                .userInfoUri(PROVIDER + "/protocol/openid-connect/userinfo")
                .userNameAttributeName("sub")
                .issuerUri(PROVIDER)
                .providerConfigurationMetadata(Map.of("end_session_endpoint", END_SESSION_ENDPOINT))
                .build();
    }

    @Bean
    ClientRegistrationRepository clientRegistrationRepository() {
        return new InMemoryClientRegistrationRepository(registration());
    }
}
