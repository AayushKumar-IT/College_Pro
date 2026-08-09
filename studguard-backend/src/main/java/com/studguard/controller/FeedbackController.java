package com.studguard.controller;

import com.studguard.model.Feedback;
import com.studguard.repository.FeedbackRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/feedback")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
public class FeedbackController {
    private final FeedbackRepository feedbackRepository;
    
    @PostMapping
    public ResponseEntity<Feedback> submitFeedback(@Valid @RequestBody Feedback feedback) {
        return ResponseEntity.ok(feedbackRepository.save(feedback));
    }
    
    @GetMapping("/complaint/{complaintId}")
    public ResponseEntity<Feedback> getFeedbackByComplaint(@PathVariable Long complaintId) {
        return feedbackRepository.findByComplaintId(complaintId)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }
}