package com.example.servicetemplate.identity.application.query.result;

/**
 * The signed-in user as the application sees it, independent of the identity
 * provider.
 *
 * @param id
 *            the provider's stable subject identifier
 * @param username
 *            the login name, or {@code null} when the provider does not send
 *            one
 * @param email
 *            the email address, or {@code null} when the provider does not send
 *            one
 * @param name
 *            the display name, or {@code null} when the provider does not send
 *            one
 */
public record User(
        String id,
        String username,
        String email,
        String name
) {
}
