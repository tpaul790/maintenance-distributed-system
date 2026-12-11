package com.maintenance.auth.service;

import com.maintenance.auth.entity.Role;
import com.maintenance.auth.entity.User;
import com.maintenance.auth.exception.NotATenantException;
import com.maintenance.auth.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Locale;

@Service
public class TenantAccountService {

    static final String PASSWORD_CHARS =
            "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789!$%^";
    static final int PASSWORD_LENGTH = 8;

    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public TenantAccountService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User findOrCreateTenant(String rawEmail) {
        String email = rawEmail.trim().toLowerCase(Locale.ROOT);
        User existing = userRepository.findByEmailIgnoreCase(email).orElse(null);
        if (existing != null) {
            if (existing.getRole() != Role.TENANT) {
                throw new NotATenantException();
            }
            return existing;
        }

        String password = generatePassword();
        User created = userRepository.save(new User(email, passwordEncoder.encode(password), Role.TENANT));
        System.out.println("(temp) - onboarded " + maskEmail(email) + " / " + password);
        return created;
    }

    static String generatePassword() {
        StringBuilder sb = new StringBuilder(PASSWORD_LENGTH);
        for (int i = 0; i < PASSWORD_LENGTH; i++) {
            sb.append(PASSWORD_CHARS.charAt(RANDOM.nextInt(PASSWORD_CHARS.length())));
        }
        return sb.toString();
    }

    static String maskEmail(String email) {
        String user = email.substring(0, email.indexOf('@'));
        String maskedUser = user.length() <= 3
                ? user.charAt(0) + "*".repeat(user.length() - 1)
                : user.substring(0, 2) + "*".repeat(user.length() - 3) + user.charAt(user.length() - 1);
        return maskedUser + "@**********";
    }
}
