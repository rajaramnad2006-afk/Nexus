package com.nexus.user;

import com.nexus.user.AuthDtos.LoginRequest;
import com.nexus.user.AuthDtos.RegisterRequest;
import com.nexus.user.AuthDtos.TokenResponse;
import com.nexus.user.AuthDtos.UpdateAccountRequest;
import com.nexus.user.AuthDtos.UserResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserService service;

    public AuthController(UserService service) { this.service = service; }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return service.register(request);
    }

    @PostMapping("/login")
    TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return service.login(request);
    }

    @GetMapping("/profile")
    UserResponse profile(@AuthenticationPrincipal Jwt jwt) {
        return service.profile(Long.valueOf(jwt.getSubject()));
    }

    @PutMapping("/profile")
    UserResponse update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateAccountRequest request) {
        return service.update(Long.valueOf(jwt.getSubject()), request);
    }
}
