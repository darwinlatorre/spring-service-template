package com.example.servicetemplate.identity.application.port.out;

import java.util.Optional;

import com.example.servicetemplate.identity.application.query.result.User;

public interface UserPort {
    Optional<User> current();
}
