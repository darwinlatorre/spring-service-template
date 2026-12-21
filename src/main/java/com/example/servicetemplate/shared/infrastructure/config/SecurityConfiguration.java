package com.example.servicetemplate.shared.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.CsrfConfigurer;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.savedrequest.NullRequestCache;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.AnyRequestMatcher;

/**
 * Backend for frontend: the application signs users in with the OIDC provider
 * and keeps the tokens in the server session. The SPA only holds the httpOnly
 * session cookie and the readable XSRF-TOKEN cookie.
 */
@Configuration(proxyBeanMethods = false)
public class SecurityConfiguration {
    /**
     * Starts the authorization code flow for the {@code oidc} client registration.
     */
    static final String LOGIN_PATH = "/oauth2/authorization/oidc";

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, ClientRegistrationRepository clientRegistrations)
            throws Exception {
        return http
                .authorizeHttpRequests(
                        requests -> requests
                                .requestMatchers(
                                        "/health",
                                        "/health/**",
                                        "/v3/api-docs",
                                        "/v3/api-docs/**",
                                        "/v3/api-docs.yaml",
                                        "/swagger-ui.html",
                                        "/swagger-ui/**"
                                )
                                .permitAll()
                                .anyRequest()
                                .authenticated()
                )
                .oauth2Login(Customizer.withDefaults())
                // The SPA decides when to start the login, so API calls get a status instead of
                // a redirect. Any other page goes straight to the provider.
                .exceptionHandling(
                        exceptions -> exceptions
                                .defaultAuthenticationEntryPointFor(
                                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                                        PathPatternRequestMatcher.withDefaults().matcher("/api/**")
                                )
                                .defaultAuthenticationEntryPointFor(
                                        new LoginUrlAuthenticationEntryPoint(LOGIN_PATH),
                                        AnyRequestMatcher.INSTANCE
                                )
                )
                // Without a saved request, a completed login always lands on the SPA instead of
                // an API URL.
                .requestCache(cache -> cache.requestCache(new NullRequestCache()))
                // XSRF-TOKEN cookie readable by Angular, which echoes it in the X-XSRF-TOKEN
                // header.
                .csrf(CsrfConfigurer::spa)
                .logout(logout -> logout.logoutSuccessHandler(new SpaOidcLogoutSuccessHandler(clientRegistrations)))
                .build();
    }
}
