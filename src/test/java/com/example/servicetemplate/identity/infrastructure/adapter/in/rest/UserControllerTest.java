package com.example.servicetemplate.identity.infrastructure.adapter.in.rest;

import com.example.servicetemplate.identity.application.query.get.GetUserHandler;
import com.example.servicetemplate.identity.infrastructure.adapter.out.security.OidcUserAdapter;
import com.example.servicetemplate.shared.infrastructure.adapter.in.web.exception.mapper.ValidationErrorMapper;
import com.example.servicetemplate.shared.infrastructure.config.SecurityConfiguration;
import com.example.servicetemplate.shared.infrastructure.config.TestOidcClientConfiguration;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@Import(
    {
            GetUserHandler.class,
            OidcUserAdapter.class,
            SecurityConfiguration.class,
            TestOidcClientConfiguration.class,
            ValidationErrorMapper.class
    }
)
class UserControllerTest {
    @Autowired
    private MockMvc mvc;

    @Test
    void returnsTheSignedInUserFromTheProviderClaims() throws Exception {
        mvc.perform(
                get("/api/me").with(
                        oidcLogin().clientRegistration(TestOidcClientConfiguration.registration())
                                .idToken(
                                        token -> token.subject("f3b1c2d4")
                                                .claim("preferred_username", "ana")
                                                .claim("email", "ana@example.com")
                                                .claim("name", "Ana Pérez")
                                )
                )
        )
                .andExpect(status().isOk())
                .andExpect(
                        content().json(
                                """
                                        {"id":"f3b1c2d4","username":"ana","email":"ana@example.com","name":"Ana Pérez"}
                                        """,
                                JsonCompareMode.STRICT
                        )
                );
    }

    @Test
    void returnsNullForClaimsTheProviderDidNotSend() throws Exception {
        mvc.perform(
                get("/api/me").with(
                        oidcLogin().clientRegistration(TestOidcClientConfiguration.registration())
                                .idToken(token -> token.subject("f3b1c2d4"))
                )
        )
                .andExpect(status().isOk())
                .andExpect(
                        content().json(
                                """
                                        {"id":"f3b1c2d4","username":null,"email":null,"name":null}
                                        """,
                                JsonCompareMode.STRICT
                        )
                );
    }

    @Test
    void answersAnAnonymousRequestWith401() throws Exception {
        mvc.perform(get("/api/me"))
                .andExpect(status().isUnauthorized());
    }
}
