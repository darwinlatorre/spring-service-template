package com.example.servicetemplate.identity.infrastructure.adapter.in.rest.dto.res;

import com.example.servicetemplate.identity.application.query.result.User;

public record UserRes(
        String id,
        String username,
        String email,
        String name
) {
    public static UserRes from(User user) {
        return new UserRes(user.id(), user.username(), user.email(), user.name());
    }
}
