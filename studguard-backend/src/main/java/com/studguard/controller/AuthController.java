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



    // =========================================================
    // LOGIN
    // =========================================================

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @Valid @RequestBody LoginRequest request) {

        String input = request.getUsername().trim();

        User user = userRepository.findByUsername(input)
                .or(() -> userRepository.findByEmail(input))
                .orElse(null);

        if (user == null) {
            return ResponseEntity
                .status(401)
                .body(Map.of("error", "Invalid credentials. User not found."));
        }

        try {
            authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                    user.getUsername(),
                    request.getPassword()
                )
            );
        } catch (Exception e) {
            return ResponseEntity
                .status(401)
                .body(Map.of("error", "Invalid credentials. Incorrect password."));
        }

        final UserDetails userDetails =
            userDetailsService.loadUserByUsername(
                user.getUsername()
            );

        final String token =
            jwtUtil.generateToken(userDetails);

        Map<String, Object> response =
            new HashMap<>();

        response.put(
            "token",
            token
        );

        response.put(
            "id",
            user.getId()
        );

        response.put(
            "collegeId",
            (user.getRole() == User.Role.SUPER_ADMIN ||
             user.getRole() == User.Role.COLLEGE_ADMIN)
                ? null
                : user.getUsername()
        );

        response.put(
            "username",
            user.getUsername()
        );

        response.put(
            "email",
            user.getEmail()
        );

        response.put(
            "fullName",
            user.getFullName()
        );

        response.put(
            "role",
            user.getRole()
        );

        response.put(
            "collegeDatabaseId",
            user.getCollegeId()
        );

        response.put(
            "collegeName",
            user.getCollegeName()
        );

        response.put(
            "department",
            user.getDepartment()
        );

        response.put(
            "departmentId",
            user.getDepartmentId()
        );

        response.put(
            "phone",
            user.getPhone()
        );

        response.put(
            "designation",
            user.getDesignation()
        );

        response.put(
            "employeeId",
            user.getEmployeeId()
        );

        return ResponseEntity.ok(
            response
        );
    }



    // =========================================================
    // REGISTER
    // =========================================================

    @PostMapping("/register")
    public ResponseEntity<?> register(
            @Valid @RequestBody RegisterRequest request) {


        /*
         * Validate role first.
         */
        User.Role role;

        try {

            role =
                User.Role.valueOf(
                    request.getRole()
                );

        } catch (
            IllegalArgumentException |
            NullPointerException e
        ) {

            return ResponseEntity
                .badRequest()
                .body(
                    Map.of(
                        "error",
                        "Invalid role",
                        "field",
                        "role"
                    )
                );
        }



        // =====================================================
        // SUPER ADMIN
        // =====================================================

        if (
            role == User.Role.SUPER_ADMIN
        ) {

            /*
             * Only ONE Super Admin may be created
             * through the public registration page.
             *
             * This preserves the existing project behavior
             * where the first user can register as
             * SUPER_ADMIN.
             */
            boolean superAdminExists =
                userRepository
                    .findAll()
                    .stream()
                    .anyMatch(
                        user ->
                            user.getRole()
                                == User.Role.SUPER_ADMIN
                    );


            if (superAdminExists) {

                return ResponseEntity
                    .badRequest()
                    .body(
                        Map.of(
                            "error",
                            "A Super Admin account already exists",
                            "field",
                            "role"
                        )
                    );
            }


            /*
             * Super Admin does NOT need:
             *
             * College ID
             * College Name
             * Department
             * Registration Token
             */


            if (
                request.getEmail() == null ||
                request.getEmail().trim().isEmpty()
            ) {

                return ResponseEntity
                    .badRequest()
                    .body(
                        Map.of(
                            "error",
                            "Email is required",
                            "field",
                            "email"
                        )
                    );
            }


            /*
             * Check duplicate email.
             */
            if (
                userRepository.existsByEmail(
                    request.getEmail()
                )
            ) {

                return ResponseEntity
                    .badRequest()
                    .body(
                        Map.of(
                            "error",
                            "Email already registered",
                            "field",
                            "email"
                        )
                    );
            }


            /*
             * Create the Super Admin.
             *
             * User.username is still required by the
             * existing Spring Security model.
             *
             * Therefore generate an internal username
             * from the email.
             *
             * Example:
             *
             * admin@gmail.com
             *
             * becomes:
             *
             * SUPER_ADMIN_admin_gmail_com
             */
            String internalUsername =
                "SUPER_ADMIN_" +
                request
                    .getEmail()
                    .trim()
                    .toLowerCase()
                    .replaceAll(
                        "[^a-zA-Z0-9]",
                        "_"
                    );


            /*
             * Make absolutely sure the generated
             * username is unique.
             */
            String finalUsername =
                internalUsername;

            int counter = 1;


            while (
                userRepository
                    .existsByUsername(finalUsername)
            ) {

                finalUsername =
                    internalUsername +
                    "_" +
                    counter;

                counter++;
            }


            /*
             * Create Super Admin.
             */
            User user =
                new User();


            user.setUsername(
                finalUsername
            );


            user.setEmail(
                request
                    .getEmail()
                    .trim()
            );


            user.setPassword(
                passwordEncoder.encode(
                    request.getPassword()
                )
            );


            user.setFullName(
                request
                    .getFullName()
                    .trim()
            );


            user.setRole(
                User.Role.SUPER_ADMIN
            );


            /*
             * No college information.
             */
            user.setCollegeId(null);

            user.setCollegeName(null);

            user.setDepartment(null);

            user.setDepartmentId(null);


            user.setPhone(
                request.getPhone()
            );


            user.setIsActive(true);


            userRepository.save(user);


            return ResponseEntity.ok(
                Map.of(
                    "message",
                    "Super Admin registered successfully",

                    "role",
                    User.Role.SUPER_ADMIN
                )
            );
        }



        // =====================================================
        // NORMAL USERS
        // STUDENT / FACULTY / COLLEGE_ADMIN
        // =====================================================


        /*
         * College ID is required for STUDENT and FACULTY.
         * COLLEGE_ADMIN does not have a numeric College ID —
         * they are identified by email and manage the whole college.
         */
        boolean needsCollegeId = (role == User.Role.STUDENT || role == User.Role.FACULTY);

        if (needsCollegeId) {

            if (
                request.getCollegeId() == null ||
                request.getCollegeId().trim().isEmpty()
            ) {
                return ResponseEntity
                    .badRequest()
                    .body(Map.of("error", "College ID is required", "field", "collegeId"));
            }

            if (!request.getCollegeId().trim().matches("\\d+")) {
                return ResponseEntity
                    .badRequest()
                    .body(Map.of("error", "College ID must contain numbers only", "field", "collegeId"));
            }

            if (userRepository.existsByUsername(request.getCollegeId().trim())) {
                return ResponseEntity
                    .badRequest()
                    .body(Map.of("error", "College ID already registered", "field", "collegeId"));
            }
        }



        /*
         * Check duplicate email.
         */
        if (
            request.getEmail() == null ||
            request.getEmail().trim().isEmpty()
        ) {

            return ResponseEntity
                .badRequest()
                .body(
                    Map.of(
                        "error",
                        "Email is required",
                        "field",
                        "email"
                    )
                );
        }


        if (
            userRepository.existsByEmail(
                request.getEmail()
            )
        ) {

            return ResponseEntity
                .badRequest()
                .body(
                    Map.of(
                        "error",
                        "Email already registered",
                        "field",
                        "email"
                    )
                );
        }



        /*
         * College Name required.
         */
        if (
            request.getCollegeName() == null ||
            request
                .getCollegeName()
                .trim()
                .isEmpty()
        ) {

            return ResponseEntity
                .badRequest()
                .body(
                    Map.of(
                        "error",
                        "College name is required",
                        "field",
                        "collegeName"
                    )
                );
        }



        /*
         * Faculty requires department.
         * Student also requires department.
         */
        if (
            (role == User.Role.FACULTY || role == User.Role.STUDENT) &&
            (
                request.getDepartment() == null ||
                request
                    .getDepartment()
                    .trim()
                    .isEmpty()
            )
        ) {

            return ResponseEntity
                .badRequest()
                .body(
                    Map.of(
                        "error",
                        "Department is required",
                        "field",
                        "department"
                    )
                );
        }

        /*
         * Faculty requires Employee ID and Designation.
         */
        if (role == User.Role.FACULTY) {

            if (request.getEmployeeId() == null || request.getEmployeeId().trim().isEmpty()) {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", "Employee/Faculty ID is required", "field", "employeeId"));
            }

            if (userRepository.existsByEmployeeId(request.getEmployeeId().trim())) {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", "Employee ID already registered", "field", "employeeId"));
            }

            if (request.getDesignation() == null || request.getDesignation().trim().isEmpty()) {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", "Designation is required", "field", "designation"));
            }
        }



        // =====================================================
        // REGISTRATION TOKEN
        // =====================================================

        AuthToken authToken = null;


        /*
         * Faculty and College Admin require
         * the existing registration token system.
         */
        if (
            role == User.Role.FACULTY ||
            role == User.Role.COLLEGE_ADMIN
        ) {


            if (
                request.getToken() == null ||
                request
                    .getToken()
                    .trim()
                    .isEmpty()
            ) {

                return ResponseEntity
                    .badRequest()
                    .body(
                        Map.of(
                            "error",
                            "Token required for " +
                            role +
                            " registration",
                            "field",
                            "token"
                        )
                    );
            }


            AuthToken.Purpose expectedPurpose;


            if (
                role == User.Role.FACULTY
            ) {

                expectedPurpose =
                    AuthToken.Purpose.FACULTY_ACCESS;

            } else {

                expectedPurpose =
                    AuthToken.Purpose.ADMIN_ACCESS;
            }


            /*
             * Validate token AND purpose.
             */
            authToken =
                authTokenRepository
                    .findByTokenAndPurpose(
                        request
                            .getToken()
                            .trim(),
                        expectedPurpose
                    )
                    .orElse(null);


            if (
                authToken == null
            ) {

                return ResponseEntity
                    .badRequest()
                    .body(
                        Map.of(
                            "error",
                            "Invalid token, or token does not match the selected role",
                            "field",
                            "token"
                        )
                    );
            }


            /*
             * Check token status.
             */
            if (
                authToken.getStatus() !=
                AuthToken.Status.ACTIVE
            ) {

                return ResponseEntity
                    .badRequest()
                    .body(
                        Map.of(
                            "error",
                            "Token is " +
                            authToken.getStatus(),
                            "field",
                            "token"
                        )
                    );
            }


            /*
             * Check expiry.
             */
            if (
                authToken
                    .getExpiresAt()
                    .isBefore(
                        LocalDateTime.now()
                    )
            ) {

                authToken.setStatus(
                    AuthToken.Status.EXPIRED
                );

                authTokenRepository.save(
                    authToken
                );


                return ResponseEntity
                    .badRequest()
                    .body(
                        Map.of(
                            "error",
                            "Token has expired",
                            "field",
                            "token"
                        )
                    );
            }
        }



        // =====================================================
        // CREATE NORMAL USER
        // =====================================================

        User user =
            new User();


        /*
         * College ID becomes the internal username
         * for STUDENT and FACULTY.
         *
         * For COLLEGE_ADMIN, generate an internal
         * username from their email since they have
         * no numeric College ID.
         */
        String internalUsername;
        if (needsCollegeId) {
            internalUsername = request.getCollegeId().trim();
        } else {
            // COLLEGE_ADMIN — derive username from email
            String base = "ADMIN_" + request.getEmail().trim().toLowerCase()
                    .replaceAll("[^a-zA-Z0-9]", "_");
            internalUsername = base;
            int counter = 1;
            while (userRepository.existsByUsername(internalUsername)) {
                internalUsername = base + "_" + counter++;
            }
        }

        user.setUsername(internalUsername);


        user.setEmail(
            request
                .getEmail()
                .trim()
        );


        user.setPassword(
            passwordEncoder.encode(
                request.getPassword()
            )
        );


        user.setFullName(
            request
                .getFullName()
                .trim()
        );


        user.setRole(role);


        /*
         * We no longer use numeric college ID
         * from the registration form.
         */
        user.setCollegeId(null);


        /*
         * Store manually entered college name.
         */
        user.setCollegeName(
            request
                .getCollegeName()
                .trim()
        );


        /*
         * Store manually entered department.
         */
        user.setDepartment(
            request.getDepartment() == null
                ? null
                : request
                    .getDepartment()
                    .trim()
        );


        /*
         * Numeric department ID is no longer
         * used by this registration form.
         */
        user.setDepartmentId(null);


        user.setPhone(
            request.getPhone()
        );


        /*
         * Employee ID and Designation — stored for FACULTY only.
         */
        if (role == User.Role.FACULTY) {
            user.setEmployeeId(
                request.getEmployeeId() != null ? request.getEmployeeId().trim() : null
            );
            user.setDesignation(
                request.getDesignation() != null ? request.getDesignation().trim() : null
            );
        }


        user.setIsActive(true);


        User savedUser =
            userRepository.save(user);



        // =====================================================
        // MARK TOKEN AS USED
        // =====================================================

        if (
            authToken != null
        ) {

            authToken.setStatus(
                AuthToken.Status.USED
            );


            authToken.setUsedAt(
                LocalDateTime.now()
            );


            authToken.setUserId(
                savedUser.getId()
            );


            authTokenRepository.save(
                authToken
            );
        }



        // =====================================================
        // RESPONSE
        // =====================================================

        return ResponseEntity.ok(
            Map.of(
                "message",
                "User registered successfully",

                "username",
                user.getUsername(),

                "role",
                user.getRole()
            )
        );
    }



    // =========================================================
    // VERIFY TOKEN
    // =========================================================

    @PostMapping("/verify-token")
    public ResponseEntity<?> verifyToken(
            @RequestBody Map<String, String> request) {


        String token =
            request.get("token");


        if (
            token == null ||
            token.trim().isEmpty()
        ) {

            return ResponseEntity
                .badRequest()
                .body(
                    Map.of(
                        "valid",
                        false,

                        "message",
                        "Token is required"
                    )
                );
        }


        AuthToken authToken =
            authTokenRepository
                .findByToken(token)
                .orElse(null);


        if (
            authToken == null
        ) {

            return ResponseEntity.ok(
                Map.of(
                    "valid",
                    false,

                    "message",
                    "Invalid token"
                )
            );
        }


        if (
            authToken.getStatus() !=
            AuthToken.Status.ACTIVE
        ) {

            return ResponseEntity.ok(
                Map.of(
                    "valid",
                    false,

                    "message",
                    "Token is " +
                    authToken.getStatus()
                )
            );
        }


        if (
            authToken
                .getExpiresAt()
                .isBefore(
                    LocalDateTime.now()
                )
        ) {

            return ResponseEntity.ok(
                Map.of(
                    "valid",
                    false,

                    "message",
                    "Token has expired"
                )
            );
        }


        return ResponseEntity.ok(
            Map.of(
                "valid",
                true,

                "message",
                "Token is valid",

                "purpose",
                authToken.getPurpose()
            )
        );
    }



    // =========================================================
    // CHECK USERNAME
    // =========================================================

    @GetMapping("/check-username")
    public ResponseEntity<?> checkUsername(
            @RequestParam String username) {

        boolean exists =
            userRepository
                .existsByUsername(username);

        return ResponseEntity.ok(
            Map.of(
                "exists",
                exists
            )
        );
    }



    // =========================================================
    // CHECK EMAIL
    // =========================================================

    @GetMapping("/check-email")
    public ResponseEntity<?> checkEmail(
            @RequestParam String email) {

        boolean exists =
            userRepository
                .existsByEmail(email);

        return ResponseEntity.ok(
            Map.of(
                "exists",
                exists
            )
        );
    }



    // =========================================================
    // LOGIN REQUEST
    // =========================================================

    @Data
    public static class LoginRequest {

        /*
         * Existing Spring Security field.
         *
         * For normal users:
         * username = College ID
         *
         * For Super Admin:
         * username = generated internal username
         */
        private String username;

        private String password;
    }



    // =========================================================
    // REGISTER REQUEST
    // =========================================================

    @Data
    public static class RegisterRequest {

        /*
         * Normal users:
         *
         * 2300671
         *
         * Super Admin:
         *
         * null
         */
        private String collegeId;


        private String email;


        private String password;


        private String fullName;


        private String role;


        /*
         * Manually typed college name.
         *
         * null for Super Admin.
         */
        private String collegeName;


        /*
         * Manually typed department.
         *
         * null for Super Admin.
         */
        private String department;


        private String phone;


        /*
         * Required only for:
         *
         * FACULTY
         * COLLEGE_ADMIN
         */
        private String token;

        /*
         * Employee/Faculty ID — required for FACULTY.
         * Example: FAC-102, EXAM-021
         */
        private String employeeId;

        /*
         * Designation — free text, required for FACULTY.
         * Example: Assistant Professor, Hostel Warden
         */
        private String designation;
    }
}