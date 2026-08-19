package com.studguard.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "complaints")
@Data
@NoArgsConstructor
@AllArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class Complaint {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "student_name", length = 100)
    private String studentName;
    
    @Column(name = "college_id", nullable = true)
    private Long collegeId;

    @Column(name = "college_name", length = 200)
    private String collegeName;
    
    @Column(name = "department_id")
    private Long departmentId;

    @Column(name = "department_name", length = 150)
    private String departmentName;
    
    @Column(nullable = false)
    private String category;
    
    @Column(nullable = false)
    private String subject;
    
    @Column(nullable = false, length = 1000)
    private String description;
    
    @Enumerated(EnumType.STRING)
    private Priority priority = Priority.MEDIUM;
    
    @Enumerated(EnumType.STRING)
    private Status status = Status.SUBMITTED;
    
    @Column(name = "assigned_to")
    private Long assignedTo;
    
    @Column(name = "assigned_by")
    private Long assignedBy;
    
    @Column(name = "resolution_comment", columnDefinition = "TEXT")
    private String resolutionComment;
    
    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;
    
    @Column(name = "closed_at")
    private LocalDateTime closedAt;
    
    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;
    
    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;
    
    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
    
    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    @JsonIgnore
    @OneToMany(mappedBy = "complaint", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<ComplaintImage> images = new ArrayList<>();
    
    public enum Priority {
        LOW, MEDIUM, HIGH, URGENT
    }
    
    public enum Status {
        SUBMITTED,
        UNDER_REVIEW,
        ASSIGNED,
        IN_PROGRESS,
        RESOLVED,
        REJECTED,
        CLOSED
    }
}