package lk.nsbm.lostfound.reports.service;

import java.util.regex.Pattern;
import lk.nsbm.lostfound.reports.dto.RegisterRequest;
import lk.nsbm.lostfound.reports.dto.LoginRequest;
import lk.nsbm.lostfound.reports.dto.RegisterResponse;
import lk.nsbm.lostfound.reports.dto.LoginResponse;

import lk.nsbm.lostfound.reports.entity.User;
import lk.nsbm.lostfound.reports.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }
    private void validateStudentId(String studentId) {
        if (studentId == null || !studentId.matches("^\\d{5}$")) {
            throw new IllegalArgumentException("Student ID must contain exactly 5 digits");
        }
    }

    private void validateStudentEmail(String studentEmail) {
        if (studentEmail == null ||
                !Pattern.matches("^[A-Za-z0-9._%+-]+@students\\.nsbm\\.ac\\.lk$", studentEmail)) {
            throw new IllegalArgumentException("Please enter a valid NSBM student email");
        }
    }

    private void validatePasswordConfirmation(String password, String confirmPassword) {
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Password cannot be empty");
        }

        if (!password.equals(confirmPassword)) {
            throw new IllegalArgumentException("Passwords do not match");
        }
    }
    private void checkStudentIdExists(String studentId) {
        if (userRepository.existsByStudentId(studentId)) {
            throw new IllegalArgumentException("Student ID is already registered");
        }
    }

    private void checkStudentEmailExists(String studentEmail) {
        if (userRepository.existsByStudentEmail(studentEmail)) {
            throw new IllegalArgumentException("Student email is already registered");
        }
    }
    public RegisterResponse registerUser(RegisterRequest request) {

        validateStudentId(request.getStudentId());
        validateStudentEmail(request.getStudentEmail());

        validatePasswordConfirmation(
                request.getPassword(),
                request.getConfirmPassword()
        );

        checkStudentIdExists(request.getStudentId());
        checkStudentEmailExists(request.getStudentEmail());

        String hashedPassword = passwordEncoder.encode(request.getPassword());

        User user = new User(
                request.getDisplayName(),
                request.getStudentId(),
                request.getStudentEmail(),
                hashedPassword,
                request.isTermsAccepted()
        );

        User savedUser = userRepository.save(user);

        return new RegisterResponse(
                savedUser.getId(),
                savedUser.getDisplayName()
        );
    }
}

