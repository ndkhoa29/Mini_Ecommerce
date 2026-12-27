package com.example.mini_ecommerce.auth.controller;

import com.example.mini_ecommerce.auth.dto.AuthDtos.AuthResponse;
import com.example.mini_ecommerce.auth.dto.AuthDtos.LoginRequest;
import com.example.mini_ecommerce.auth.dto.AuthDtos.RegisterRequest;
import com.example.mini_ecommerce.auth.service.AuthService;
import com.example.mini_ecommerce.user.dto.UserDtos.UserResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest
    ) {
        return authService.login(request, httpRequest.getRemoteAddr());
    }
}
