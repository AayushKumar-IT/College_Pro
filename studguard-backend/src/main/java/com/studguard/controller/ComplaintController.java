package com.studguard.controller;

import com.studguard.model.Complaint;
import com.studguard.model.ComplaintImage;
import com.studguard.model.Notification;
import com.studguard.model.User;
import com.studguard.repository.ComplaintImageRepository;
import com.studguard.repository.ComplaintRepository;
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
    private final ComplaintImageRepository complaintImageRepository;
    private final NotificationRepository notificationRepository;
    
    @Value("${app.upload.dir:uploads}")
    private String uploadDir;
    
    @PostMapping
    public ResponseEntity<?> createComplaint(@RequestBody Complaint complaint) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User student = userRepository.findByUsername(auth.getName()).orElseThrow();
        
        if (student.getRole() != User.Role.STUDENT) {
            return ResponseEntity.status(403).body("Only students can create complaints");
        }
        
        complaint.setStudentId(student.getId());
        complaint.setCollegeId(student.getCollegeId());
        complaint.setStatus(Complaint.Status.SUBMITTED);
        complaint.setSubmittedAt(LocalDateTime.now());
        
        Complaint saved = complaintRepository.save(complaint);
        
        // Create notification for admin
        createNotification(
            student.getCollegeId(),
            "New Complaint Submitted",
            "Student " + student.getFullName() + " submitted a new complaint: " + saved.getSubject(),
            "COMPLAINT",
            "/complaints/" + saved.getId(),
            saved.getId()
        );
        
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
        User user = userRepository.findByUsername(auth.getName()).orElseThrow();
        
        List<Complaint> complaints;
        switch (user.getRole()) {
            case STUDENT:
                complaints = complaintRepository.findByStudentId(user.getId());
                break;
            case FACULTY:
                complaints = complaintRepository.findByAssignedTo(user.getId());
                break;
            case COLLEGE_ADMIN:
                complaints = complaintRepository.findByCollegeId(user.getCollegeId());
                break;
            case SUPER_ADMIN:
                complaints = complaintRepository.findAll();
                break;
            default:
                complaints = List.of();
        }
        return ResponseEntity.ok(complaints);
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<?> getComplaint(@PathVariable Long id) {
        return complaintRepository.findById(id)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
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
        
        if (user.getRole() == User.Role.FACULTY && !complaint.getAssignedTo().equals(user.getId())) {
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
    
    @GetMapping("/stats")
    public ResponseEntity<?> getStats() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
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
            total = complaintRepository.countByCollegeId(collegeId);
            pending = complaintRepository.countByCollegeIdAndStatus(collegeId, Complaint.Status.SUBMITTED);
            assigned = complaintRepository.countByCollegeIdAndStatus(collegeId, Complaint.Status.ASSIGNED);
            inProgress = complaintRepository.countByCollegeIdAndStatus(collegeId, Complaint.Status.IN_PROGRESS);
            resolved = complaintRepository.countByCollegeIdAndStatus(collegeId, Complaint.Status.RESOLVED);
            closed = complaintRepository.countByCollegeIdAndStatus(collegeId, Complaint.Status.CLOSED);
            rejected = complaintRepository.countByCollegeIdAndStatus(collegeId, Complaint.Status.REJECTED);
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