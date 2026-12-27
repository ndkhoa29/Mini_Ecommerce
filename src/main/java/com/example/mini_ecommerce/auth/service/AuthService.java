package com.example.mini_ecommerce.auth.service;

import com.example.mini_ecommerce.auth.dto.AuthDtos.AuthResponse;
import com.example.mini_ecommerce.auth.dto.AuthDtos.LoginRequest;
import com.example.mini_ecommerce.auth.dto.AuthDtos.RegisterRequest;
import com.example.mini_ecommerce.auth.security.JwtService;
import com.example.mini_ecommerce.auth.security.LoginAttemptService;
import com.example.mini_ecommerce.common.exception.BusinessException;
import com.example.mini_ecommerce.common.exception.ErrorCode;
import com.example.mini_ecommerce.user.dto.UserDtos.UserResponse;
import com.example.mini_ecommerce.user.entity.User;
import com.example.mini_ecommerce.user.entity.UserRole;
import com.example.mini_ecommerce.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LoginAttemptService loginAttemptService;

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userService.existsByEmail(email)) {
            throw new BusinessException(ErrorCode.AUTH_003, "Email đã được sử dụng");
        }

        String passwordHash = passwordEncoder.encode(request.password());
        String phone = request.phone() != null && !request.phone().isBlank()
                ? request.phone().trim()
                : null;

        User saved = userService.createUser(
                email, passwordHash, request.fullName().trim(), phone, UserRole.USER);
        return UserResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request, String clientIp) {
        String email = request.email().trim().toLowerCase();

        if (loginAttemptService.isBlocked(email, clientIp)) {
            throw new BusinessException(
                    ErrorCode.AUTH_005,
                    "Bạn đã nhập sai quá nhiều lần. Vui lòng thử lại sau."
            );
        }

        User user = userService.findByEmail(email).orElse(null);
        if (user == null || !user.isEnabled() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            loginAttemptService.recordFailure(email, clientIp);
            // Trả lỗi chung AUTH_001 để không lộ email có tồn tại hay không
            throw new BusinessException(ErrorCode.AUTH_001, "Email hoặc mật khẩu không đúng");
        }

        loginAttemptService.recordSuccess(email, clientIp);
        String token = jwtService.generateToken(user.getId(), user.getRole());
        return AuthResponse.bearer(token, jwtService.getExpiresInSeconds());
    }
}
