package lk.nsbm.lostfound.reports.controller;

import jakarta.validation.Valid;

import lk.nsbm.lostfound.reports.dto.ForgotPasswordRequest;
import lk.nsbm.lostfound.reports.dto.ForgotPasswordResponse;
import lk.nsbm.lostfound.reports.dto.RegisterRequest;
import lk.nsbm.lostfound.reports.dto.RegisterResponse;
import lk.nsbm.lostfound.reports.dto.ResetPasswordRequest;
import lk.nsbm.lostfound.reports.dto.ResetPasswordResponse;
import lk.nsbm.lostfound.reports.dto.VerifyResetOtpRequest;
import lk.nsbm.lostfound.reports.dto.VerifyResetOtpResponse;
import lk.nsbm.lostfound.reports.service.AuthService;
import lk.nsbm.lostfound.reports.service.PasswordResetService;
import lk.nsbm.lostfound.reports.dto.LoginRequest;
import lk.nsbm.lostfound.reports.dto.LoginResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final PasswordResetService passwordResetService;

    public AuthController(
            AuthService authService,
            PasswordResetService passwordResetService) {

        this.authService = authService;
        this.passwordResetService = passwordResetService;
    }

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(
            @Valid @RequestBody RegisterRequest request) {

        RegisterResponse response = authService.registerUser(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request) {

        LoginResponse response = authService.loginUser(request);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<ForgotPasswordResponse> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {

        ForgotPasswordResponse response =
                passwordResetService.requestPasswordReset(request);

        return ResponseEntity.ok(response);
    }
    @PostMapping("/verify-reset-otp")
    public ResponseEntity<VerifyResetOtpResponse> verifyResetOtp(
            @Valid @RequestBody VerifyResetOtpRequest request) {

        VerifyResetOtpResponse response =
                passwordResetService.verifyResetOtp(request);

        return ResponseEntity.ok(response);
    }
    @PostMapping("/reset-password")
    public ResponseEntity<ResetPasswordResponse> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {

        ResetPasswordResponse response =
                passwordResetService.resetPassword(request);

        return ResponseEntity.ok(response);
    }
}
