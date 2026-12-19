package com.jobquench.controller;

import com.jobquench.dto.AuthDtos.*;
import com.jobquench.dto.MessageResponse;
import com.jobquench.service.AuthService;
import com.jobquench.service.GoogleTokenVerifier;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;
    private final GoogleTokenVerifier google;

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/google/config")
    public GoogleConfig googleConfig() {
        return new GoogleConfig(google.isEnabled(), google.clientId());
    }

    @PostMapping("/google")
    public ResponseEntity<?> googleLogin(@Valid @RequestBody GoogleLoginRequest request) {
        var identity = google.verify(request.credential());
        try {
            return ResponseEntity.ok(authService.loginWithGoogle(identity));
        } catch (AuthService.GoogleSignupRequiredException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new GoogleSignupHint(
                    "No JobQuench account uses " + e.email + " yet. Create one first, then you can sign in with Google.", e.email, e.fullName));
        }
    }

    @PostMapping("/logout")
    public MessageResponse logout(@RequestHeader(value = "Authorization", required = false) String authorization) {
        authService.logout(authorization);
        return new MessageResponse("Logged out");
    }

    @PostMapping("/forgot-password")
    public MessageResponse forgot(@Valid @RequestBody ForgotPasswordRequest request) {
        return authService.forgotPassword(request.email());
    }

    @PostMapping("/reset-password")
    public MessageResponse reset(@Valid @RequestBody ResetPasswordRequest request) {
        return authService.resetPassword(request);
    }

    @PostMapping("/change-password")
    public MessageResponse change(@Valid @RequestBody ChangePasswordRequest request) {
        return authService.changePassword(request);
    }

    @GetMapping("/activate")
    public MessageResponse activate(@RequestParam String token) {
        return authService.activate(token);
    }

    @GetMapping("/me")
    public UserSummary me() {
        return authService.me();
    }

    @PutMapping("/me")
    public UserSummary updateMe(@Valid @RequestBody UpdateAccountRequest request) {
        return authService.updateAccount(request);
    }
}
