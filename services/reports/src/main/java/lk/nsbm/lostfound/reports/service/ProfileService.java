package lk.nsbm.lostfound.reports.service;

import java.util.Map;
import java.util.regex.Pattern;

import lk.nsbm.lostfound.reports.dto.ChangePasswordRequest;
import lk.nsbm.lostfound.reports.dto.ProfileResponse;
import lk.nsbm.lostfound.reports.dto.UpdateProfileRequest;
import lk.nsbm.lostfound.reports.entity.User;
import lk.nsbm.lostfound.reports.exception.ConflictException;
import lk.nsbm.lostfound.reports.exception.ValidationException;
import lk.nsbm.lostfound.reports.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lets a signed-in student change their own name, email and password. */
@Service
public class ProfileService {

    static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_NAME_LENGTH = 150;
    private static final Pattern STUDENT_EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+-]+@students\\.nsbm\\.ac\\.lk$");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public ProfileService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public ProfileResponse get(String userId) {
        return toResponse(load(userId));
    }

    @Transactional
    public ProfileResponse update(String userId, UpdateProfileRequest request) {
        User user = load(userId);

        String name = request.getDisplayName() == null ? null : request.getDisplayName().trim();
        String email = request.getStudentEmail() == null ? null : request.getStudentEmail().trim();

        if (name == null && email == null) {
            throw new ValidationException("Send a name or an email to update.");
        }

        if (name != null) {
            if (name.isEmpty()) {
                throw new ValidationException("Name cannot be empty.");
            }
            if (name.length() > MAX_NAME_LENGTH) {
                throw new ValidationException("Name must be " + MAX_NAME_LENGTH + " characters or fewer.");
            }
            user.setDisplayName(name);
        }

        if (email != null) {
            if (!STUDENT_EMAIL.matcher(email).matches()) {
                throw new ValidationException("Please enter a valid NSBM student email (name@students.nsbm.ac.lk).");
            }
            boolean takenByAnother = userRepository.findByStudentEmail(email)
                    .map(other -> !other.getId().equals(user.getId()))
                    .orElse(false);
            if (takenByAnother) {
                throw new ConflictException("That email is already used by another account.");
            }
            user.setStudentEmail(email);
        }

        return toResponse(userRepository.save(user));
    }

    @Transactional
    public Map<String, String> changePassword(String userId, ChangePasswordRequest request) {
        User user = load(userId);

        String current = request.getCurrentPassword();
        String next = request.getNewPassword();

        if (current == null || current.isEmpty()) {
            throw new ValidationException("Enter your current password.");
        }
        // 400, not 401: a wrong current password must not look like an expired session.
        if (!passwordEncoder.matches(current, user.getPasswordHash())) {
            throw new ValidationException("Your current password is not correct.");
        }
        if (next == null || next.length() < MIN_PASSWORD_LENGTH) {
            throw new ValidationException("The new password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
        }
        if (!next.equals(request.getConfirmPassword())) {
            throw new ValidationException("The new passwords do not match.");
        }
        if (passwordEncoder.matches(next, user.getPasswordHash())) {
            throw new ValidationException("Choose a password you have not used just now.");
        }

        user.setPasswordHash(passwordEncoder.encode(next));
        userRepository.save(user);
        return Map.of("message", "Password changed.");
    }

    private User load(String userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ValidationException("Account not found. Please sign in again."));
    }

    private ProfileResponse toResponse(User user) {
        return new ProfileResponse(user.getId(), user.getDisplayName(), user.getStudentId(), user.getStudentEmail());
    }
}
