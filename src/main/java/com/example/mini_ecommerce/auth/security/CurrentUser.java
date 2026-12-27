package com.example.mini_ecommerce.auth.security;

import com.example.mini_ecommerce.common.exception.BusinessException;
import com.example.mini_ecommerce.common.exception.ErrorCode;
import com.example.mini_ecommerce.user.entity.UserRole;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class CurrentUser {

    private CurrentUser() {
    }

    public static JwtUserPrincipal principal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof JwtUserPrincipal principal)) {
            throw new BusinessException(ErrorCode.AUTH_002, "Chưa đăng nhập hoặc token không hợp lệ");
        }
        return principal;
    }

    public static Long id() {
        return principal().userId();
    }

    public static UserRole role() {
        return principal().role();
    }
}
