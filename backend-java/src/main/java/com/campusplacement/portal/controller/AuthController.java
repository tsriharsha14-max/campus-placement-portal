package com.campusplacement.portal.controller;

import com.campusplacement.portal.dto.*;
import com.campusplacement.portal.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest r) { return authService.register(r); }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest r) { return authService.login(r); }

    @PostMapping("/logout")
    public Object logout() { return java.util.Map.of("ok", true); }

    @PostMapping("/change-password")
    public Object change(@Valid @RequestBody ChangePasswordRequest r, Authentication a) {
        authService.changePassword(a.getName(), r);
        return java.util.Map.of("ok", true);
    }

    @PostMapping("/reset-password")
    public Object reset(@Valid @RequestBody ResetPasswordRequest r) {
        authService.resetPassword(r);
        return java.util.Map.of("ok", true, "message", "Password has been reset");
    }
}
