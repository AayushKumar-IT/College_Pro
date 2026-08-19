package com.studguard.controller;

import com.studguard.model.Complaint;
import com.studguard.model.ComplaintImage;
import com.studguard.model.Department;
import com.studguard.model.Notification;
import com.studguard.model.User;
import com.studguard.repository.ComplaintImageRepository;
import com.studguard.repository.ComplaintRepository;
import com.studguard.repository.DepartmentRepository;
import com.studguard.repository.NotificationRepository;
import com.studguard.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/complaints")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
public class ComplaintController {
    private final ComplaintRepository complaintRepository;
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final ComplaintImageRepository complaintImageRepository;
    private final NotificationRepository notificationRepository;
    
    @Value("${app.upload.dir:uploads}")
    private String uploadDir;
    
    @PostMapping
    public ResponseEntity<?> createComplaint(@RequestBody Complaint complaint) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User currentUser = null;

        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
            currentUser = userRepository
                    .findByUsername(auth.getName())
                    .or(() -> userRepository.findByEmail(auth.getName()))
                    .orElse(null);
        }

        if (currentUser != null) {
            complaint.setStudentId(currentUser.getId());
            if (complaint.getStudentName() == null || complaint.getStudentName().trim().isEmpty()) {
                complaint.setStudentName(currentUser.getFullName());
            }
            if (complaint.getCollegeId() == null) {
                complaint.setCollegeId(currentUser.getCollegeId());
            }
            if (complaint.getCollegeName() == null || complaint.getCollegeName().trim().isEmpty()) {
                complaint.setCollegeName(currentUser.getCollegeName());
            }
            if (currentUser.getDepartment() != null && (complaint.getDepartmentName() == null || complaint.getDepartmentName().trim().isEmpty())) {
                complaint.setDepartmentName(currentUser.getDepartment());
            }
        } else {
            // Fallback for user if no session is attached
            if (complaint.getStudentId() == null) {
                User fallback = userRepository.findAll().stream().findFirst().orElse(null);
                if (fallback != null) {
                    complaint.setStudentId(fallback.getId());
                    if (complaint.getStudentName() == null) complaint.setStudentName(fallback.getFullName());
                    if (complaint.getCollegeName() == null) complaint.setCollegeName(fallback.getCollegeName());
                } else {
                    complaint.setStudentId(1L);
                    if (complaint.getStudentName() == null) complaint.setStudentName("Student");
                }
            }
        }

        if (complaint.getDepartmentId() != null) {
            departmentRepository.findById(complaint.getDepartmentId()).ifPresent(dept -> {
                complaint.setDepartmentName(dept.getName());
            });
        }

        if (complaint.getPriority() == null) {
            complaint.setPriority(Complaint.Priority.MEDIUM);
        }
        complaint.setStatus(Complaint.Status.SUBMITTED);
        complaint.setSubmittedAt(LocalDateTime.now());

        Complaint saved = complaintRepository.save(complaint);

        // Safe notification trigger
        try {
            Long notifUserId = (currentUser != null) ? currentUser.getId() : saved.getStudentId();
            if (notifUserId != null) {
                createNotification(
                    notifUserId,
                    "Complaint Submitted Successfully",
                    "Your complaint #" + saved.getId() + " ('" + saved.getSubject() + "') has been submitted.",
                    "COMPLAINT",
                    "/complaints/" + saved.getId(),
                    saved.getId()
                );
            }
        } catch (Exception e) {
            System.err.println("Notification error: " + e.getMessage());
        }

        return ResponseEntity.ok(saved);
    }

    @PostMapping("/{id}/images")
    public ResponseEntity<?> uploadImages(
            @PathVariable Long id,
            @RequestParam("images") MultipartFile[] files) {
        
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User user = userRepository.findByUsername(auth.getName()).orElseThrow();
        
        Complaint complaint = complaintRepository.findById(id).orElse(null);
        if (complaint == null) {
            return ResponseEntity.notFound().build();
        }
        
        // Check authorization
        if (user.getRole() == User.Role.STUDENT && !complaint.getStudentId().equals(user.getId())) {
            return ResponseEntity.status(403).body("Unauthorized");
        }
        
        // Check existing images count
        long existingImages = complaintImageRepository.countByComplaintId(id);
        if (existingImages + files.length > 4) {
            return ResponseEntity.badRequest().body("Maximum 4 images allowed");
        }
        
        List<ComplaintImage> savedImages = new ArrayList<>();
        
        for (MultipartFile file : files) {
            // Validate file
            if (file.isEmpty()) continue;
            
            String contentType = file.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                return ResponseEntity.badRequest().body("Only image files are allowed: " + file.getOriginalFilename());
            }
            
            if (file.getSize() > 5 * 1024 * 1024) {
                return ResponseEntity.badRequest().body("File too large: " + file.getOriginalFilename());
            }
            
            try {
                // Create upload directory
                Path uploadPath = Paths.get(uploadDir, "complaints", id.toString());
                if (!Files.exists(uploadPath)) {
                    Files.createDirectories(uploadPath);
                }
                
                // Generate unique filename
                String filename = UUID.randomUUID().toString() + "_" + file.getOriginalFilename();
                Path filePath = uploadPath.resolve(filename);
                
                // Save file
                Files.write(filePath, file.getBytes());
                
                // Save to database
                ComplaintImage image = new ComplaintImage();
                image.setComplaintId(id);
                image.setImageUrl("/uploads/complaints/" + id + "/" + filename);
                image.setImageName(file.getOriginalFilename());
                image.setFileSize(file.getSize());
                image.setContentType(contentType);
                image.setIsActive(true);
                
                savedImages.add(complaintImageRepository.save(image));
                
            } catch (IOException e) {
                return ResponseEntity.internalServerError().body("Failed to upload image: " + e.getMessage());
            }
        }
        
        return ResponseEntity.ok(Map.of(
            "message", "Images uploaded successfully",
            "count", savedImages.size(),
            "images", savedImages
        ));
    }
    
    @GetMapping("/{id}/images")
    public ResponseEntity<?> getImages(@PathVariable Long id) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User user = userRepository.findByUsername(auth.getName()).orElseThrow();
        
        Complaint complaint = complaintRepository.findById(id).orElse(null);
        if (complaint == null) {
            return ResponseEntity.notFound().build();
        }
        
        // Authorization check
        if (user.getRole() == User.Role.STUDENT && !complaint.getStudentId().equals(user.getId())) {
            return ResponseEntity.status(403).body("Unauthorized");
        }
        
        List<ComplaintImage> images = complaintImageRepository.findByComplaintIdAndIsActiveTrue(id);
        return ResponseEntity.ok(images);
    }
    
    @DeleteMapping("/{complaintId}/images/{imageId}")
    public ResponseEntity<?> deleteImage(@PathVariable Long complaintId, @PathVariable Long imageId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User user = userRepository.findByUsername(auth.getName()).orElseThrow();
        
        Complaint complaint = complaintRepository.findById(complaintId).orElse(null);
        if (complaint == null) {
            return ResponseEntity.notFound().build();
        }
        
        if (user.getRole() == User.Role.STUDENT && !complaint.getStudentId().equals(user.getId())) {
            return ResponseEntity.status(403).body("Unauthorized");
        }
        
        ComplaintImage image = complaintImageRepository.findById(imageId).orElse(null);
        if (image == null || !image.getComplaintId().equals(complaintId)) {
            return ResponseEntity.notFound().build();
        }
        
        image.setIsActive(false);
        complaintImageRepository.save(image);
        
        try {
            String filePath = uploadDir + image.getImageUrl().replace("/uploads", "");
            Files.deleteIfExists(Paths.get(filePath));
        } catch (IOException e) {
            // Log error but continue
        }
        
        return ResponseEntity.ok(Map.of("message", "Image deleted successfully"));
    }
    
    @GetMapping
    public ResponseEntity<?> getComplaints() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User user = null;
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
            user = userRepository.findByUsername(auth.getName())
                    .or(() -> userRepository.findByEmail(auth.getName()))
                    .orElse(null);
        }

        if (user == null) {
            return ResponseEntity.ok(complaintRepository.findAllByOrderByCreatedAtDesc());
        }
        
        List<Complaint> complaints;
        if (user.getRole() == null) {
            complaints = complaintRepository.findAllByOrderByCreatedAtDesc();
        } else {
            switch (user.getRole()) {
                case STUDENT:
                    complaints = complaintRepository.findByStudentIdOrderByCreatedAtDesc(user.getId());
                    break;
                case FACULTY:
                    List<Complaint> assigned = complaintRepository.findByAssignedTo(user.getId());
                    List<Complaint> myOwn = complaintRepository.findByStudentIdOrderByCreatedAtDesc(user.getId());
                    Set<Complaint> set = new LinkedHashSet<>(assigned);
                    set.addAll(myOwn);
                    complaints = new ArrayList<>(set);
                    break;
                case COLLEGE_ADMIN:
                    if (user.getCollegeId() != null) {
                        complaints = complaintRepository.findByCollegeId(user.getCollegeId());
                    } else if (user.getCollegeName() != null && !user.getCollegeName().trim().isEmpty()) {
                        complaints = complaintRepository.findByCollegeName(user.getCollegeName().trim());
                    } else {
                        complaints = complaintRepository.findAllByOrderByCreatedAtDesc();
                    }
                    break;
                case SUPER_ADMIN:
                default:
                    complaints = complaintRepository.findAllByOrderByCreatedAtDesc();
                    break;
            }
        }
        return ResponseEntity.ok(complaints);
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<?> getComplaint(@PathVariable Long id) {
        return complaintRepository.findById(id)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateComplaint(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User user = userRepository.findByUsername(auth.getName()).orElseThrow();
        
        Complaint complaint = complaintRepository.findById(id).orElse(null);
        if (complaint == null) {
            return ResponseEntity.notFound().build();
        }
        
        // Authorization check: student can only edit own complaint, admin/faculty as permitted
        if (user.getRole() == User.Role.STUDENT && !complaint.getStudentId().equals(user.getId())) {
            return ResponseEntity.status(403).body(Map.of("error", "Unauthorized"));
        }
        
        if (request.containsKey("category")) {
            complaint.setCategory((String) request.get("category"));
        }
        if (request.containsKey("subject")) {
            complaint.setSubject((String) request.get("subject"));
        }
        if (request.containsKey("description")) {
            complaint.setDescription((String) request.get("description"));
        }
        if (request.containsKey("priority")) {
            try {
                complaint.setPriority(Complaint.Priority.valueOf((String) request.get("priority")));
            } catch (Exception ignored) {}
        }
        if (request.containsKey("status") && user.getRole() != User.Role.STUDENT) {
            try {
                complaint.setStatus(Complaint.Status.valueOf((String) request.get("status")));
            } catch (Exception ignored) {}
        }
        
        Complaint updated = complaintRepository.save(complaint);
        return ResponseEntity.ok(updated);
    }
    
    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateStatus(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User user = userRepository.findByUsername(auth.getName()).orElseThrow();
        
        Complaint complaint = complaintRepository.findById(id).orElse(null);
        if (complaint == null) {
            return ResponseEntity.notFound().build();
        }
        
        // Authorization checks
        if (user.getRole() == User.Role.STUDENT) {
            return ResponseEntity.status(403).body("Students cannot update complaint status");
        }
        
        if (user.getRole() == User.Role.FACULTY && 
            (complaint.getAssignedTo() == null || !complaint.getAssignedTo().equals(user.getId()))) {
            return ResponseEntity.status(403).body("Not assigned to you");
        }
        
        String statusStr = (String) request.get("status");
        Complaint.Status newStatus;
        try {
            newStatus = Complaint.Status.valueOf(statusStr);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("Invalid status");
        }
        
        Complaint.Status oldStatus = complaint.getStatus();
        complaint.setStatus(newStatus);
        
        if (newStatus == Complaint.Status.RESOLVED) {
            complaint.setResolvedAt(LocalDateTime.now());
        } else if (newStatus == Complaint.Status.CLOSED) {
            complaint.setClosedAt(LocalDateTime.now());
        } else if (newStatus == Complaint.Status.UNDER_REVIEW) {
            complaint.setReviewedAt(LocalDateTime.now());
        }
        
        if (request.containsKey("resolutionComment")) {
            complaint.setResolutionComment((String) request.get("resolutionComment"));
        }
        
        Complaint updated = complaintRepository.save(complaint);
        
        // Create notification for student
        createNotification(
            complaint.getStudentId(),
            "Complaint Status Updated",
            "Your complaint '" + complaint.getSubject() + "' status changed from " + oldStatus + " to " + newStatus,
            "STATUS_UPDATE",
            "/complaints/" + complaint.getId(),
            complaint.getId()
        );
        
        return ResponseEntity.ok(updated);
    }
    
    /**
     * Assign a complaint to a faculty member.
     * Only COLLEGE_ADMIN or SUPER_ADMIN can assign.
     */
    @PutMapping("/{id}/assign")
    public ResponseEntity<?> assignComplaint(
            @PathVariable Long id,
            @RequestBody Map<String, Object> request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User admin = null;
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
            admin = userRepository.findByUsername(auth.getName())
                    .or(() -> userRepository.findByEmail(auth.getName()))
                    .orElse(null);
        }

        if (admin == null ||
                (admin.getRole() != User.Role.COLLEGE_ADMIN && admin.getRole() != User.Role.SUPER_ADMIN)) {
            return ResponseEntity.status(403).body(Map.of("error", "Only admins can assign complaints"));
        }

        Complaint complaint = complaintRepository.findById(id).orElse(null);
        if (complaint == null) {
            return ResponseEntity.notFound().build();
        }

        Object facultyIdObj = request.get("facultyId");
        if (facultyIdObj == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "facultyId is required"));
        }

        Long facultyId = Long.parseLong(facultyIdObj.toString());
        User faculty = userRepository.findById(facultyId).orElse(null);
        if (faculty == null || faculty.getRole() != User.Role.FACULTY) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid faculty member"));
        }

        complaint.setAssignedTo(facultyId);
        complaint.setAssignedBy(admin.getId());
        complaint.setStatus(Complaint.Status.ASSIGNED);
        Complaint updated = complaintRepository.save(complaint);

        // Notify faculty
        try {
            createNotification(
                facultyId,
                "Complaint Assigned to You",
                "Complaint #" + complaint.getId() + " ('" + complaint.getSubject() + "') has been assigned to you.",
                "ASSIGNMENT",
                "/complaints/" + complaint.getId(),
                complaint.getId()
            );
        } catch (Exception e) {
            System.err.println("Notification error: " + e.getMessage());
        }

        return ResponseEntity.ok(Map.of(
            "message", "Complaint assigned successfully",
            "complaintId", updated.getId(),
            "assignedTo", facultyId,
            "status", updated.getStatus().name()
        ));
    }

    /**
     * Get all faculty members belonging to the same college as the logged-in admin.
     * Used by College Admin to populate the assign dropdown.
     */
    @GetMapping("/faculty")
    public ResponseEntity<?> getFacultyForAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User admin = null;
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
            admin = userRepository.findByUsername(auth.getName())
                    .or(() -> userRepository.findByEmail(auth.getName()))
                    .orElse(null);
        }

        if (admin == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }

        List<User> faculty;
        if (admin.getRole() == User.Role.SUPER_ADMIN) {
            faculty = userRepository.findByRole(User.Role.FACULTY);
        } else if (admin.getRole() == User.Role.COLLEGE_ADMIN) {
            // Match by college name since college admins register with college_name, not college_id FK
            String collegeName = admin.getCollegeName();
            if (collegeName != null && !collegeName.trim().isEmpty()) {
                faculty = userRepository.findByRoleAndCollegeName(User.Role.FACULTY, collegeName.trim());
            } else {
                faculty = userRepository.findByRole(User.Role.FACULTY);
            }
        } else {
            return ResponseEntity.status(403).body(Map.of("error", "Access denied"));
        }

        // Return only safe fields — no passwords
        List<Map<String, Object>> result = faculty.stream().map(f -> {
            Map<String, Object> m = new java.util.HashMap<>();
            m.put("id", f.getId());
            m.put("fullName", f.getFullName());
            m.put("email", f.getEmail());
            m.put("department", f.getDepartment());
            m.put("collegeName", f.getCollegeName());
            m.put("designation", f.getDesignation());
            m.put("employeeId", f.getEmployeeId());
            return m;
        }).collect(java.util.stream.Collectors.toList());

        return ResponseEntity.ok(result);
    }

    @GetMapping("/stats")
    public ResponseEntity<?> getStats() {        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User user = userRepository.findByUsername(auth.getName()).orElseThrow();
        
        Map<String, Object> stats = new HashMap<>();
        long total, pending, assigned, inProgress, resolved, closed, rejected;
        
        if (user.getRole() == User.Role.SUPER_ADMIN) {
            total = complaintRepository.count();
            pending = complaintRepository.countByStatus(Complaint.Status.SUBMITTED);
            assigned = complaintRepository.countByStatus(Complaint.Status.ASSIGNED);
            inProgress = complaintRepository.countByStatus(Complaint.Status.IN_PROGRESS);
            resolved = complaintRepository.countByStatus(Complaint.Status.RESOLVED);
            closed = complaintRepository.countByStatus(Complaint.Status.CLOSED);
            rejected = complaintRepository.countByStatus(Complaint.Status.REJECTED);
        } else {
            Long collegeId = user.getCollegeId();
            String collegeName = user.getCollegeName();
            if (collegeId != null) {
                total = complaintRepository.countByCollegeId(collegeId);
                pending = complaintRepository.countByCollegeIdAndStatus(collegeId, Complaint.Status.SUBMITTED);
                assigned = complaintRepository.countByCollegeIdAndStatus(collegeId, Complaint.Status.ASSIGNED);
                inProgress = complaintRepository.countByCollegeIdAndStatus(collegeId, Complaint.Status.IN_PROGRESS);
                resolved = complaintRepository.countByCollegeIdAndStatus(collegeId, Complaint.Status.RESOLVED);
                closed = complaintRepository.countByCollegeIdAndStatus(collegeId, Complaint.Status.CLOSED);
                rejected = complaintRepository.countByCollegeIdAndStatus(collegeId, Complaint.Status.REJECTED);
            } else if (collegeName != null && !collegeName.trim().isEmpty()) {
                total = complaintRepository.countByCollegeName(collegeName.trim());
                pending = complaintRepository.countByCollegeNameAndStatus(collegeName.trim(), Complaint.Status.SUBMITTED);
                assigned = complaintRepository.countByCollegeNameAndStatus(collegeName.trim(), Complaint.Status.ASSIGNED);
                inProgress = complaintRepository.countByCollegeNameAndStatus(collegeName.trim(), Complaint.Status.IN_PROGRESS);
                resolved = complaintRepository.countByCollegeNameAndStatus(collegeName.trim(), Complaint.Status.RESOLVED);
                closed = complaintRepository.countByCollegeNameAndStatus(collegeName.trim(), Complaint.Status.CLOSED);
                rejected = complaintRepository.countByCollegeNameAndStatus(collegeName.trim(), Complaint.Status.REJECTED);
            } else {
                total = complaintRepository.count();
                pending = complaintRepository.countByStatus(Complaint.Status.SUBMITTED);
                assigned = complaintRepository.countByStatus(Complaint.Status.ASSIGNED);
                inProgress = complaintRepository.countByStatus(Complaint.Status.IN_PROGRESS);
                resolved = complaintRepository.countByStatus(Complaint.Status.RESOLVED);
                closed = complaintRepository.countByStatus(Complaint.Status.CLOSED);
                rejected = complaintRepository.countByStatus(Complaint.Status.REJECTED);
            }
        }
        
        stats.put("total", total);
        stats.put("pending", pending);
        stats.put("assigned", assigned);
        stats.put("inProgress", inProgress);
        stats.put("resolved", resolved);
        stats.put("closed", closed);
        stats.put("rejected", rejected);
        
        return ResponseEntity.ok(stats);
    }
    
    private void createNotification(Long userId, String title, String message, String type, String link, Long complaintId) {
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setType(type);
        notification.setLink(link);
        notification.setComplaintId(complaintId);
        notification.setIsRead(false);
        notification.setActionRequired(true);
        notificationRepository.save(notification);
    }

}