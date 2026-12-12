package com.maintenance.auth.controller;

import com.maintenance.auth.dto.UpdatePasswordRequest;
import com.maintenance.auth.dto.UpdateUserRequest;
import com.maintenance.auth.dto.UserResponse;
import com.maintenance.auth.exception.UnauthenticatedException;
import com.maintenance.auth.security.JwtService;
import com.maintenance.auth.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/auth/me")
public class UserController {

    private static final String TOKEN_COOKIE = "${app.cookie.name}";

    private final UserService userService;
    private final JwtService jwtService;

    public UserController(UserService userService, JwtService jwtService) {
        this.userService = userService;
        this.jwtService = jwtService;
    }

    @GetMapping
    public UserResponse me(@CookieValue(name = TOKEN_COOKIE, required = false) String token) {
        return UserResponse.from(userService.getUser(currentUserId(token)));
    }

    @PutMapping
    public UserResponse update(@CookieValue(name = TOKEN_COOKIE, required = false) String token,
                               @Valid @RequestBody UpdateUserRequest request) {
        return UserResponse.from(userService.update(currentUserId(token), request));
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updatePassword(@CookieValue(name = TOKEN_COOKIE, required = false) String token,
                               @Valid @RequestBody UpdatePasswordRequest request) {
        userService.updatePassword(currentUserId(token), request);
    }

    private UUID currentUserId(String token) {
        return jwtService.parseUserId(token).orElseThrow(UnauthenticatedException::new);
    }
}
