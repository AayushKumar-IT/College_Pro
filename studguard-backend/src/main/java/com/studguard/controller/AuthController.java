package com.studguard.controller;

import com.studguard.model.AuthToken;
import com.studguard.model.User;
import com.studguard.repository.AuthTokenRepository;
import com.studguard.repository.UserRepository;
import com.studguard.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.Data;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService;
    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthTokenRepository authTokenRepository;

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );

        final UserDetails userDetails = userDetailsService.loadUserByUsername(request.getUsername());
        final String token = jwtUtil.generateToken(userDetails);

        User user = userRepository.findByUsername(request.getUsername()).orElseThrow();

        Map<String, Object> response = new HashMap<>();
        response.put("token", token);
        response.put("id", user.getId());
        response.put("username", user.getUsername());
        response.put("email", user.getEmail());
        response.put("fullName", user.getFullName());
        response.put("role", user.getRole());
        response.put("collegeId", user.getCollegeId());
        response.put("departmentId", user.getDepartmentId());
        response.put("phone", user.getPhone());

        return ResponseEntity.ok(response);
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
        // Check username
        if (userRepository.existsByUsername(request.getUsername())) {
            return ResponseEntity.badRequest().body(Map.of(
                "error", "Username already exists",
                "field", "username"
            ));
        }

        // Check email
        if (userRepository.existsByEmail(request.getEmail())) {
            return ResponseEntity.badRequest().body(Map.of(
                "error", "Email already registered",
                "field", "email"
            ));
        }

        // Validate role
        User.Role role;
        try {
            role = User.Role.valueOf(request.getRole());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                "error", "Invalid role. Must be: STUDENT, FACULTY, or COLLEGE_ADMIN",
                "field", "role"
            ));
        }

        // Super Admin can NEVER be created through public registration
        if (role == User.Role.SUPER_ADMIN) {
            return ResponseEntity.badRequest().body(Map.of(
                "error", "Super Admin accounts cannot be self-registered",
                "field", "role"
            ));
        }

        AuthToken authToken = null;

        // For FACULTY and COLLEGE_ADMIN roles, check token
        if (role == User.Role.FACULTY || role == User.Role.COLLEGE_ADMIN) {
            if (request.getToken() == null || request.getToken().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "error", "Token required for " + role + " registration",
                    "field", "token"
                ));
            }

            AuthToken.Purpose expectedPurpose = role == User.Role.FACULTY
                ? AuthToken.Purpose.FACULTY_ACCESS
                : AuthToken.Purpose.ADMIN_ACCESS;

            // Validate token AND purpose together — prevents a FACULTY token
            // being used to register as COLLEGE_ADMIN, or vice versa
            authToken = authTokenRepository.findByTokenAndPurpose(request.getToken(), expectedPurpose)
                .orElse(null);

            if (authToken == null) {
                return ResponseEntity.badRequest().body(Map.of(
                    "error", "Invalid token, or token does not match the selected role",
                    "field", "token"
                ));
            }

            if (authToken.getStatus() != AuthToken.Status.ACTIVE) {
                return ResponseEntity.badRequest().body(Map.of(
                    "error", "Token is " + authToken.getStatus(),
                    "field", "token"
                ));
            }

            if (authToken.getExpiresAt().isBefore(LocalDateTime.now())) {
                authToken.setStatus(AuthToken.Status.EXPIRED);
                authTokenRepository.save(authToken);
                return ResponseEntity.badRequest().body(Map.of(
                    "error", "Token has expired",
                    "field", "token"
                ));
            }

            // Mark token as used
            authToken.setStatus(AuthToken.Status.USED);
            authToken.setUsedAt(LocalDateTime.now());
            authTokenRepository.save(authToken);
        }

        // Create user
        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setFullName(request.getFullName());
        user.setRole(role);
        user.setCollegeId(request.getCollegeId());
        user.setDepartmentId(request.getDepartmentId());
        user.setPhone(request.getPhone());
        user.setIsActive(true);

        User savedUser = userRepository.save(user);

        // Link the already-validated token to the newly created user
        if (authToken != null) {
            authToken.setUserId(savedUser.getId());
            authTokenRepository.save(authToken);
        }

        return ResponseEntity.ok(Map.of(
            "message", "User registered successfully",
            "username", user.getUsername(),
            "role", user.getRole()
        ));
    }

    @PostMapping("/verify-token")
    public ResponseEntity<?> verifyToken(@RequestBody Map<String, String> request) {
        String token = request.get("token");
        if (token == null || token.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of(
                "valid", false,
                "message", "Token is required"
            ));
        }

        AuthToken authToken = authTokenRepository.findByToken(token).orElse(null);

        if (authToken == null) {
            return ResponseEntity.ok(Map.of(
                "valid", false,
                "message", "Invalid token"
            ));
        }

        if (authToken.getStatus() != AuthToken.Status.ACTIVE) {
            return ResponseEntity.ok(Map.of(
                "valid", false,
                "message", "Token is " + authToken.getStatus()
            ));
        }

        if (authToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            return ResponseEntity.ok(Map.of(
                "valid", false,
                "message", "Token has expired"
            ));
        }

        return ResponseEntity.ok(Map.of(
            "valid", true,
            "message", "Token is valid",
            "purpose", authToken.getPurpose()
        ));
    }

    @GetMapping("/check-username")
    public ResponseEntity<?> checkUsername(@RequestParam String username) {
        boolean exists = userRepository.existsByUsername(username);
        return ResponseEntity.ok(Map.of("exists", exists));
    }

    @GetMapping("/check-email")
    public ResponseEntity<?> checkEmail(@RequestParam String email) {
        boolean exists = userRepository.existsByEmail(email);
        return ResponseEntity.ok(Map.of("exists", exists));
    }

    @Data
    public static class LoginRequest {
        private String username;
        private String password;
    }

    @Data
    public static class RegisterRequest {
        private String username;
        private String email;
        private String password;
        private String fullName;
        private String role;
        private Long collegeId;
        private Long departmentId;
        private String phone;
        private String token;
    }
}