package com.leap.sdi.controller;

import com.leap.sdi.dto.request.LoginRequest;
import com.leap.sdi.dto.response.LoginResponse;
import com.leap.sdi.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Auth (LLD §8): {@code POST /auth/login} — email-only seeded login → role-scoped JWT. Public. */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request.email());
    }
}
