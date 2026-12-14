package com.aracservis.controller;

import com.aracservis.model.BaseUser;
import com.aracservis.service.AuthService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, String> body) {
        return authService.login(body.get("email"), body.get("password"));
    }

    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody Map<String, String> body) {
        return authService.registerCustomer(
                body.get("fullName"),
                body.get("email"),
                body.get("password"),
                body.get("phone"),
                body.get("address")
        );
    }

    @PostMapping("/logout")
    public Map<String, String> logout(@RequestHeader(value = "X-Auth-Token", required = false) String token) {
        authService.logout(token);
        return Map.of("message", "Oturum başarıyla sonlandırıldı.");
    }

    @GetMapping("/me")
    public BaseUser me(@RequestHeader(value = "X-Auth-Token", required = false) String token) {
        return authService.requireUser(token);
    }

    @PutMapping("/profile")
    public BaseUser updateProfile(@RequestHeader(value = "X-Auth-Token", required = false) String token,
                                  @RequestBody Map<String, String> body) {
        BaseUser current = authService.requireUser(token);
        return authService.updateProfile(
                current,
                body.get("fullName"),
                body.get("phone"),
                body.get("address"),
                body.get("specialization"),
                body.get("department"),
                body.get("newPassword")
        );
    }
}
