package com.example.backejemplo.identity.application.port.out;

import java.util.Optional;

import com.example.backejemplo.identity.application.query.result.User;

public interface UserPort {
    Optional<User> current();
}
