package com.example.backejemplo.identity.application.query.get;

import com.example.backejemplo.identity.application.port.in.GetUserUseCase;
import com.example.backejemplo.identity.application.port.out.UserPort;
import com.example.backejemplo.identity.application.query.result.User;
import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GetUserHandler implements GetUserUseCase {
    private final UserPort userPort;

    @Override
    public User handle() {
        // The security chain only lets signed-in requests reach this use case.
        return userPort.current()
                .orElseThrow(() -> new IllegalStateException("No signed-in user in the current request"));
    }
}
