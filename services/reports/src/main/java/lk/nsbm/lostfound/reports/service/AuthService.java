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
import lk.nsbm.lostfound.reports.config.JwtService;

import lk.nsbm.lostfound.reports.exception.ValidationException;
import lk.nsbm.lostfound.reports.exception.ConflictException;
import lk.nsbm.lostfound.reports.exception.InvalidCredentialsException;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }
    private void validateStudentId(String studentId) {
        if (studentId == null || !studentId.matches("^\\d{5}$")) {
            throw new ValidationException("Student ID must contain exactly 5 digits");
        }
    }

    private void validateStudentEmail(String studentEmail) {
        if (studentEmail == null ||
                !Pattern.matches("^[A-Za-z0-9._%+-]+@students\\.nsbm\\.ac\\.lk$", studentEmail)) {
            throw new ValidationException("Please enter a valid NSBM student email");
        }
    }

    private void validatePasswordConfirmation(String password, String confirmPassword) {
        if (password == null || password.isBlank()) {
            throw new ValidationException("Password cannot be empty");
        }

        if (password.length() < 8) {
            throw new ValidationException("Password must be at least 8 characters");
        }

        if (!password.equals(confirmPassword)) {
            throw new ValidationException("Passwords do not match");
        }
    }
    private void checkStudentIdExists(String studentId) {
        if (userRepository.existsByStudentId(studentId)) {
            throw new ConflictException("Student ID is already registered");
        }
    }

    private void checkStudentEmailExists(String studentEmail) {
        if (userRepository.existsByStudentEmail(studentEmail)) {
            throw new ConflictException("Student email is already registered");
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

    public LoginResponse loginUser(LoginRequest request) {

        User user = userRepository
                .findByStudentId(request.getStudentId())
                .orElseThrow(() ->
                        new InvalidCredentialsException("Invalid student ID or password"));

        if (!passwordEncoder.matches(
                request.getPassword(),
                user.getPasswordHash())) {

            throw new InvalidCredentialsException("Invalid student ID or password");
        }

        return new LoginResponse(
                jwtService.generateToken(user),
                "Bearer",
                new LoginResponse.UserInfo(
                        user.getId(),
                        user.getDisplayName()
                )
        );
    }
}

