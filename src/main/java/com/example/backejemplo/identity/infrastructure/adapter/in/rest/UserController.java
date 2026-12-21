package com.example.backejemplo.identity.infrastructure.adapter.in.rest;

import com.example.backejemplo.identity.application.port.in.GetUserUseCase;
import com.example.backejemplo.identity.infrastructure.adapter.in.rest.dto.res.UserRes;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
class UserController {
    private final GetUserUseCase getUser;

    @GetMapping(version = "1")
    UserRes me() {
        return UserRes.from(getUser.handle());
    }
}
