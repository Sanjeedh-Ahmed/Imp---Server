package com.example.IMP.user.service;

import com.example.IMP.common.dto.PagedResponse;
import com.example.IMP.exception.BusinessRuleException;
import com.example.IMP.exception.ResourceNotFoundException;
import com.example.IMP.user.dto.UserCreateRequest;
import com.example.IMP.user.dto.UserResponse;
import com.example.IMP.user.dto.UserUpdateRequest;
import com.example.IMP.user.entity.User;
import com.example.IMP.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UserService {

    private final UserRepository userRepository;

    public UserResponse create(UserCreateRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BusinessRuleException("Email already in use: " + request.getEmail());
        }
        User user = User.builder()
            .firstName(request.getFirstName())
            .lastName(request.getLastName())
            .email(request.getEmail())
            .phoneNumber(request.getPhoneNumber())
            .isActive(true)
            .build();
        return UserResponse.from(userRepository.save(user));
    }

    /** Lists active users only; soft-deleted users are excluded. */
    @Transactional(readOnly = true)
    public PagedResponse<UserResponse> findAll(Pageable pageable) {
        return PagedResponse.from(
            userRepository.findByIsActiveTrue(pageable).map(UserResponse::from)
        );
    }

    @Transactional(readOnly = true)
    public UserResponse findById(Long id) {
        return UserResponse.from(getUserOrThrow(id));
    }

    public UserResponse update(Long id, UserUpdateRequest request) {
        User user = getUserOrThrow(id);
        if (request.getFirstName() != null) user.setFirstName(request.getFirstName());
        if (request.getLastName() != null) user.setLastName(request.getLastName());
        if (request.getEmail() != null && !request.getEmail().equals(user.getEmail())) {
            if (userRepository.existsByEmail(request.getEmail())) {
                throw new BusinessRuleException("Email already in use: " + request.getEmail());
            }
            user.setEmail(request.getEmail());
        }
        if (request.getPhoneNumber() != null) user.setPhoneNumber(request.getPhoneNumber());
        if (request.getIsActive() != null) user.setIsActive(request.getIsActive());
        return UserResponse.from(user);
    }

    public void delete(Long id) {
        User user = getUserOrThrow(id);
        user.setIsActive(false);
    }

    private User getUserOrThrow(Long id) {
        return userRepository.findById(id)
            .orElseThrow(() -> ResourceNotFoundException.of("User", id));
    }
}
