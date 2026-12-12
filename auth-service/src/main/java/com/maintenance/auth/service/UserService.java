package com.maintenance.auth.service;

import com.maintenance.auth.dto.UpdatePasswordRequest;
import com.maintenance.auth.dto.UpdateUserRequest;
import com.maintenance.auth.entity.User;
import com.maintenance.auth.exception.InvalidPasswordException;
import com.maintenance.auth.exception.UnauthenticatedException;
import com.maintenance.auth.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Service
public class UserService {

    private static final int BCRYPT_MAX_BYTES = 72;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public User getUser(UUID userId) {
        return userRepository.findById(userId).orElseThrow(UnauthenticatedException::new);
    }

    @Transactional
    public User update(UUID userId, UpdateUserRequest request) {
        User user = getUser(userId);
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        return user;
    }

    @Transactional
    public void updatePassword(UUID userId, UpdatePasswordRequest request) {
        User user = getUser(userId);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new InvalidPasswordException("Current password is incorrect");
        }
        if (request.newPassword().equals(request.currentPassword())) {
            throw new InvalidPasswordException("New password must be different from the current one");
        }
        if (request.newPassword().getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            throw new InvalidPasswordException("New password is too long");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
    }
}
