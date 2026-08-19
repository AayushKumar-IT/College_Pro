package com.studguard.model;

import jakarta.persistence.*;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;


@Entity
@Table(name = "users")
@Data
@NoArgsConstructor
@AllArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class User {


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    /*
     * IMPORTANT
     *
     * Spring Security currently uses username
     * as the authentication identity.
     *
     * For STUDENT / FACULTY / COLLEGE_ADMIN:
     *
     * username = College ID
     *
     * Example:
     *
     * 2300671
     *
     * For SUPER_ADMIN:
     *
     * username = generated internal value
     * based on email.
     */
    @Column(
        unique = true,
        nullable = false,
        length = 100
    )
    private String username;


    @Column(
        unique = true,
        nullable = false,
        length = 100
    )
    private String email;


    @Column(nullable = false)
    private String password;


    @Column(
        name = "full_name",
        nullable = false,
        length = 100
    )
    private String fullName;


    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;


    /*
     * Existing numeric college database ID.
     *
     * We are no longer using this field during
     * public registration.
     */
    @Column(name = "college_id")
    private Long collegeId;


    /*
     * NEW
     *
     * College name typed manually by the user.
     */
    @Column(
        name = "college_name",
        length = 200
    )
    private String collegeName;


    /*
     * NEW
     *
     * Department typed manually by the user.
     */
    @Column(
        name = "department",
        length = 150
    )
    private String department;


    /*
     * Existing numeric department ID.
     *
     * Kept for compatibility with the rest
     * of the existing application.
     */
    @Column(name = "department_id")
    private Long departmentId;

    /*
     * Employee / Faculty ID.
     * Required for FACULTY registration.
     * Example: FAC-102, EXAM-021
     */
    @Column(name = "employee_id", length = 50, unique = true)
    private String employeeId;

    /*
     * Designation of the faculty/staff member.
     * Free-text field — not a fixed enum.
     * Examples: Assistant Professor, Hostel Warden, Librarian
     */
    @Column(name = "designation", length = 150)
    private String designation;


    @Column(length = 20)
    private String phone;


    @Column(name = "is_active")
    private Boolean isActive = true;


    @CreatedDate
    @Column(
        name = "created_at",
        updatable = false
    )
    private LocalDateTime createdAt;


    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;


    public enum Role {

        STUDENT,

        FACULTY,

        COLLEGE_ADMIN,

        SUPER_ADMIN
    }
}