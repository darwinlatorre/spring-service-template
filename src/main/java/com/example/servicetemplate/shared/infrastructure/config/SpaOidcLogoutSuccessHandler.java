package com.example.servicetemplate.shared.infrastructure.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.oidc.web.logout.OidcClientInitiatedLogoutSuccessHandler;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;

/**
 * Ends the provider session after the local logout. The SPA logs out with an
 * XHR, which cannot follow a redirect to another origin, so the provider's
 * end-session URL is returned in {@code Location} with {@code 202 Accepted} for
 * the SPA to navigate to.
 */
final class SpaOidcLogoutSuccessHandler extends OidcClientInitiatedLogoutSuccessHandler {
    SpaOidcLogoutSuccessHandler(ClientRegistrationRepository clientRegistrations) {
        super(clientRegistrations);
        setPostLogoutRedirectUri("{baseUrl}");
    }

    @Override
    public void onLogoutSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication) {
        response.setStatus(HttpStatus.ACCEPTED.value());
        response.setHeader(HttpHeaders.LOCATION, determineTargetUrl(request, response, authentication));
    }
}
