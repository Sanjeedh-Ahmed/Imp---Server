package com.example.IMP.auth.service;

import com.example.IMP.auth.dto.LoginRequest;
import com.example.IMP.auth.dto.LoginResponse;
import com.example.IMP.auth.dto.RegisterRequest;
import com.example.IMP.auth.jwt.JwtUtil;
import com.example.IMP.exception.BusinessRuleException;
import com.example.IMP.exception.InvalidCredentialsException;
import com.example.IMP.user.dto.UserResponse;
import com.example.IMP.user.entity.User;
import com.example.IMP.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Authentication use-cases: self-registration and login.
 *
 * <ul>
 *   <li><b>register</b> — hashes the password with BCrypt, then stores the user.
 *       The raw password is never persisted.</li>
 *   <li><b>login</b> — verifies the password with {@code PasswordEncoder.matches()}
 *       and issues a signed JWT.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
@Transactional
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public UserResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BusinessRuleException("Email already in use: " + request.getEmail());
        }

        User user = User.builder()
            .firstName(request.getFirstName())
            .lastName(request.getLastName())
            .email(request.getEmail())
            // Password ↓ BCrypt hash ↓ store hash. The raw value is discarded.
            .passwordHash(passwordEncoder.encode(request.getPassword()))
            .isActive(true)
            .build();

        return UserResponse.from(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        // Generic failure messages on purpose — don't reveal whether the email exists.
        User user = userRepository.findByEmail(request.getEmail())
            .orElseThrow(() -> new InvalidCredentialsException("Invalid email or password"));

        if (user.getPasswordHash() == null
            || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new InvalidCredentialsException("Invalid email or password");
        }

        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new InvalidCredentialsException("Account is deactivated");
        }

        String token = jwtUtil.generateToken(user.getId(), user.getEmail());
        return LoginResponse.builder()
            .token(token)
            .userId(user.getId())
            .email(user.getEmail())
            .build();
    }
}
