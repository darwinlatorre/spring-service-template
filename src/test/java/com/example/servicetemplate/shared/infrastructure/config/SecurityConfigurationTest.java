package com.example.servicetemplate.shared.infrastructure.config;

import java.util.List;
import java.util.UUID;

import jakarta.servlet.http.Cookie;

import com.example.servicetemplate.identity.application.port.in.GetUserUseCase;
import com.example.servicetemplate.products.application.port.in.CreateProductUseCase;
import com.example.servicetemplate.products.application.port.in.DeleteProductUseCase;
import com.example.servicetemplate.products.application.port.in.GetProductUseCase;
import com.example.servicetemplate.products.application.port.in.ListProductsUseCase;
import com.example.servicetemplate.products.application.port.in.UpdateProductUseCase;
import com.example.servicetemplate.shared.application.query.result.PageResult;
import com.example.servicetemplate.shared.infrastructure.adapter.in.web.exception.mapper.ValidationErrorMapper;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest
@Import({SecurityConfiguration.class, TestOidcClientConfiguration.class, ValidationErrorMapper.class})
class SecurityConfigurationTest {
    private static final String NEW_PRODUCT = "{\"sku\":\"SKU-1\",\"name\":\"Notebook\",\"price\":12.50}";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CreateProductUseCase createProduct;

    @MockitoBean
    private GetProductUseCase getProduct;

    @MockitoBean
    private ListProductsUseCase listProducts;

    @MockitoBean
    private UpdateProductUseCase updateProduct;

    @MockitoBean
    private DeleteProductUseCase deleteProduct;

    @MockitoBean
    private GetUserUseCase getUser;

    @Test
    void answersAnAnonymousApiRequestWith401InsteadOfARedirect() throws Exception {
        mvc.perform(get("/api/products"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist(HttpHeaders.LOCATION))
                .andExpect(request().sessionAttributeDoesNotExist("SPRING_SECURITY_SAVED_REQUEST"));
        verifyNoInteractions(listProducts);
    }

    @Test
    void sendsAnAnonymousPageRequestToTheProviderLogin() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string(HttpHeaders.LOCATION, endsWith("/oauth2/authorization/oidc")));
    }

    @Test
    void startsTheAuthorizationCodeFlowAtTheProvider() throws Exception {
        mvc.perform(get("/oauth2/authorization/oidc"))
                .andExpect(status().is3xxRedirection())
                .andExpect(
                        header().string(
                                HttpHeaders.LOCATION,
                                allOf(
                                        startsWith(
                                                TestOidcClientConfiguration.registration()
                                                        .getProviderDetails()
                                                        .getAuthorizationUri()
                                        ),
                                        containsString("response_type=code"),
                                        containsString("client_id=service-template")
                                )
                        )
                );
    }

    @Test
    void servesASignedInSessionAndIssuesAReadableXsrfCookie() throws Exception {
        when(listProducts.handle(any())).thenReturn(new PageResult<>(List.of(), 0, 20, false));

        var cookie = mvc.perform(get("/api/products").with(signedIn()))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getCookie("XSRF-TOKEN");

        assertNotNull(cookie);
        assertFalse(cookie.isHttpOnly());
    }

    @Test
    void rejectsASignedInWriteWithoutTheCsrfHeader() throws Exception {
        mvc.perform(writeProduct().with(signedIn()))
                .andExpect(status().isForbidden());
        verifyNoInteractions(createProduct);
    }

    @Test
    void acceptsASignedInWriteThatEchoesTheXsrfCookieAsAngularDoes() throws Exception {
        when(createProduct.handle(any())).thenReturn(UUID.randomUUID());
        var xsrf = xsrfCookie();

        mvc.perform(writeProduct().with(signedIn()).cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue()))
                .andExpect(status().isCreated());
    }

    @Test
    void answersAWriteAfterTheSessionExpiredWith401() throws Exception {
        var xsrf = xsrfCookie();

        mvc.perform(writeProduct().cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue()))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist(HttpHeaders.LOCATION));
        verifyNoInteractions(createProduct);
    }

    @Test
    void logsOutLocallyAndReturnsTheProviderEndSessionUrl() throws Exception {
        var xsrf = xsrfCookie();

        mvc.perform(post("/logout").with(signedIn()).cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue()))
                .andExpect(status().isAccepted())
                .andExpect(
                        header().string(
                                HttpHeaders.LOCATION,
                                allOf(
                                        startsWith(TestOidcClientConfiguration.END_SESSION_ENDPOINT),
                                        containsString("id_token_hint=id-token"),
                                        containsString("post_logout_redirect_uri=http://localhost")
                                )
                        )
                );
    }

    @Test
    void rejectsALogoutWithoutTheCsrfHeader() throws Exception {
        mvc.perform(post("/logout").with(signedIn()))
                .andExpect(status().isForbidden());
    }

    @Test
    void leavesApiDocumentationPathsOpen() throws Exception {
        // Springdoc is not part of this slice: a 404 instead of a 401 or a redirect
        // proves the path is public.
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isNotFound());
    }

    private static RequestPostProcessor signedIn() {
        return oidcLogin().clientRegistration(TestOidcClientConfiguration.registration());
    }

    private static MockHttpServletRequestBuilder writeProduct() {
        return post("/api/products").contentType(MediaType.APPLICATION_JSON).content(NEW_PRODUCT);
    }

    private Cookie xsrfCookie() throws Exception {
        when(listProducts.handle(any())).thenReturn(new PageResult<>(List.of(), 0, 20, false));
        var cookie = mvc.perform(get("/api/products").with(signedIn()))
                .andReturn()
                .getResponse()
                .getCookie("XSRF-TOKEN");
        assertNotNull(cookie, "the server must issue the XSRF-TOKEN cookie before the first write");
        return cookie;
    }
}
