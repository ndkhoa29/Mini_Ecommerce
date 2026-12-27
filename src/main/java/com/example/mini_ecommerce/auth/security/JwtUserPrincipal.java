package com.example.mini_ecommerce.auth.security;

import com.example.mini_ecommerce.user.entity.UserRole;

public record JwtUserPrincipal(Long userId, UserRole role) {
}
