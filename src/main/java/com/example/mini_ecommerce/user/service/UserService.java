package com.example.mini_ecommerce.user.service;

import com.example.mini_ecommerce.common.exception.BusinessException;
import com.example.mini_ecommerce.common.exception.ErrorCode;
import com.example.mini_ecommerce.user.dto.UserDtos.UpdateProfileRequest;
import com.example.mini_ecommerce.user.dto.UserDtos.UserResponse;
import com.example.mini_ecommerce.user.entity.User;
import com.example.mini_ecommerce.user.entity.UserRole;
import com.example.mini_ecommerce.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public UserResponse getProfile(Long userId) {
        return UserResponse.from(getEntityById(userId));
    }

    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = getEntityById(userId);
        user.setFullName(request.fullName().trim());
        user.setPhone(request.phone() != null && !request.phone().isBlank() ? request.phone().trim() : null);
        return UserResponse.from(user);
    }

    @Transactional(readOnly = true)
    public User getEntityById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_002, "Không tìm thấy người dùng"));
    }

    @Transactional(readOnly = true)
    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email);
    }

    @Transactional(readOnly = true)
    public boolean existsByEmail(String email) {
        return userRepository.existsByEmailIgnoreCase(email);
    }

    @Transactional
    public User createUser(String email, String passwordHash, String fullName, String phone, UserRole role) {
        return userRepository.save(new User(email, passwordHash, fullName, phone, role));
    }
}
