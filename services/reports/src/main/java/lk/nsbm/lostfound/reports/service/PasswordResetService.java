package lk.nsbm.lostfound.reports.service;

import org.springframework.transaction.annotation.Transactional;
import lk.nsbm.lostfound.reports.repository.PasswordResetRepository;
import lk.nsbm.lostfound.reports.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import lk.nsbm.lostfound.reports.dto.ForgotPasswordRequest;
import lk.nsbm.lostfound.reports.dto.ForgotPasswordResponse;
import lk.nsbm.lostfound.reports.entity.PasswordResetToken;
import lk.nsbm.lostfound.reports.entity.User;
import lk.nsbm.lostfound.reports.dto.VerifyResetOtpRequest;
import lk.nsbm.lostfound.reports.dto.VerifyResetOtpResponse;
import lk.nsbm.lostfound.reports.dto.ResetPasswordRequest;
import lk.nsbm.lostfound.reports.dto.ResetPasswordResponse;

@Service
public class PasswordResetService {

    private final PasswordResetRepository passwordResetRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom secureRandom = new SecureRandom();
    private static final int OTP_EXPIRY_MINUTES = 10;
    private static final int RESET_TOKEN_EXPIRY_MINUTES = 5;
    private final EmailService emailService;

    public PasswordResetService(
            PasswordResetRepository passwordResetRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            EmailService emailService) {

        this.passwordResetRepository = passwordResetRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }

    private User findUserByStudentId(String studentId) {
        return userRepository.findByStudentId(studentId)
                .orElse(null);
    }

    private String generateOtp() {
        int otp = 100000 + secureRandom.nextInt(900000);
        return String.valueOf(otp);
    }

    private LocalDateTime calculateOtpExpiry() {
        return LocalDateTime.now().plusMinutes(OTP_EXPIRY_MINUTES);
    }

    private String hashOtp(String otp) {
        return passwordEncoder.encode(otp);
    }

    private String generateResetToken() {
        byte[] tokenBytes = new byte[32];
        secureRandom.nextBytes(tokenBytes);

        return java.util.Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(tokenBytes);
    }

    private String hashResetToken(String resetToken) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(resetToken.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm is unavailable", e);
        }
    }

    private LocalDateTime calculateResetTokenExpiry() {
        return LocalDateTime.now().plusMinutes(RESET_TOKEN_EXPIRY_MINUTES);
    }

    @Transactional
    public ForgotPasswordResponse requestPasswordReset(ForgotPasswordRequest request) {

        User user = findUserByStudentId(request.getStudentId());

        // Return a generic response if the account doesn't exist
        if (user == null) {
            return new ForgotPasswordResponse(
                    "If an account exists, a password reset OTP will be sent."
            );
        }

        // Generate a new OTP
        String otp = generateOtp();

        // Remove previous reset requests for this user
        passwordResetRepository.deleteByUserId(user.getId());

        // Hash the OTP before saving it
        String otpHash = hashOtp(otp);

        // Create a reset token record
        PasswordResetToken resetToken = new PasswordResetToken(
                user.getId(),
                otpHash,
                calculateOtpExpiry()
        );

        // Save the record in the database
        passwordResetRepository.save(resetToken);

        // Send the original OTP to the registered email
        emailService.sendOtpEmail(user.getStudentEmail(), otp);

        return new ForgotPasswordResponse(
                "If an account exists, a password reset OTP will be sent."
        );
    }
    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public VerifyResetOtpResponse verifyResetOtp(VerifyResetOtpRequest request) {
        User user = findUserByStudentId(request.getStudentId());

        if (user == null) {
            throw new IllegalArgumentException("Invalid or expired OTP.");
        }
        PasswordResetToken resetToken = passwordResetRepository
                .findTopByUserIdOrderByCreatedAtDesc(user.getId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Invalid or expired OTP."));
        // Check whether the OTP has expired
        if (resetToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Invalid or expired OTP.");
        }
        // Check whether the OTP has already been verified
        if (resetToken.isVerified()) {
            throw new IllegalArgumentException("OTP has already been used.");
        }
        // Limit incorrect OTP attempts
        if (resetToken.getAttempts() >= 5) {
            throw new IllegalArgumentException("Too many incorrect attempts.");
        }
        // Compare submitted OTP with the stored hash
        if (!passwordEncoder.matches(request.getOtp(), resetToken.getOtpHash())) {

            resetToken.setAttempts(resetToken.getAttempts() + 1);
            passwordResetRepository.save(resetToken);

            throw new IllegalArgumentException("Invalid or expired OTP.");
        }
        // Generate a temporary reset token
        String rawResetToken = generateResetToken();

// Hash the reset token before storing it
        String resetTokenHash = hashResetToken(rawResetToken);

// Save the hashed reset token
        resetToken.setResetTokenHash(resetTokenHash);

// Set the reset token expiry (5 minutes)
        resetToken.setResetTokenExpiresAt(calculateResetTokenExpiry());

// Mark the OTP as verified
        resetToken.setVerified(true);

// Save the updated record
        passwordResetRepository.save(resetToken);
        return new VerifyResetOtpResponse(
                rawResetToken,
                "OTP verified successfully."
        );
    }

    @Transactional
    public ResetPasswordResponse resetPassword(ResetPasswordRequest request) {
        // Check whether the new password and confirmation match
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new IllegalArgumentException("Passwords do not match.");
        }
        if (request.getResetToken() == null ||
                request.getResetToken().isBlank()) {
            throw new IllegalArgumentException("Invalid or expired reset token.");
        }
        // Hash the reset token received from the frontend
        String resetTokenHash = hashResetToken(request.getResetToken());
        // Find the reset record using the hashed token
        PasswordResetToken resetToken = passwordResetRepository
                .findByResetTokenHash(resetTokenHash)
                .orElseThrow(() ->
                        new IllegalArgumentException("Invalid or expired reset token."));
        // Ensure the OTP was successfully verified
        if (!resetToken.isVerified()) {
            throw new IllegalArgumentException("Invalid or expired reset token.");
        }
        // Check whether the reset token has expired
        if (resetToken.getResetTokenExpiresAt() == null ||
                resetToken.getResetTokenExpiresAt().isBefore(LocalDateTime.now())) {

            throw new IllegalArgumentException("Invalid or expired reset token.");
        }
        // Find the account associated with this reset request
        User user = userRepository.findById(resetToken.getUserId())
                .orElseThrow(() ->
                        new IllegalArgumentException("User account not found."));
        // Hash the new password
        String newPasswordHash = passwordEncoder.encode(request.getNewPassword());

// Update the user's password hash
        user.setPasswordHash(newPasswordHash);

// Save the updated user
        userRepository.save(user);
        // Invalidate the reset token after successful use
        resetToken.setResetTokenHash(null);
        resetToken.setResetTokenExpiresAt(null);
        resetToken.setVerified(false);

// Save the updated reset record
        passwordResetRepository.save(resetToken);
        return new ResetPasswordResponse(
                "Your password has been reset successfully."
        );
    }
}
