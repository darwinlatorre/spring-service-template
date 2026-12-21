package com.example.servicetemplate.identity.infrastructure.adapter.out.security;

import java.util.Optional;

import com.example.servicetemplate.identity.application.port.out.UserPort;
import com.example.servicetemplate.identity.application.query.result.User;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Component;

/**
 * The only class that reads identity provider claims. Switching providers
 * changes this mapping and nothing else.
 */
@Component
public class OidcUserAdapter implements UserPort {
    @Override
    public Optional<User> current() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof OidcUser user)) {
            return Optional.empty();
        }
        return Optional.of(
                new User(
                        user.getSubject(),
                        user.getPreferredUsername(),
                        user.getEmail(),
                        user.getFullName()
                )
        );
    }
}
