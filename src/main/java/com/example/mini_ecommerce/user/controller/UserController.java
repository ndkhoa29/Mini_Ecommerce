package com.example.mini_ecommerce.user.controller;

import com.example.mini_ecommerce.auth.security.CurrentUser;
import com.example.mini_ecommerce.user.dto.UserDtos.UpdateProfileRequest;
import com.example.mini_ecommerce.user.dto.UserDtos.UserResponse;
import com.example.mini_ecommerce.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public UserResponse getMe() {
        return userService.getProfile(CurrentUser.id());
    }

    @PutMapping("/me")
    public UserResponse updateMe(@Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateProfile(CurrentUser.id(), request);
    }
}
