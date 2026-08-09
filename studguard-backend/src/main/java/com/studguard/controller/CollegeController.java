package com.studguard.controller;

import com.studguard.model.College;
import com.studguard.model.Department;
import com.studguard.repository.CollegeRepository;
import com.studguard.repository.DepartmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/colleges")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
public class CollegeController {
    private final CollegeRepository collegeRepository;
    private final DepartmentRepository departmentRepository;
    
    @GetMapping
    public ResponseEntity<List<College>> getAllColleges() {
        return ResponseEntity.ok(collegeRepository.findAll());
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<College> getCollege(@PathVariable Long id) {
        return collegeRepository.findById(id)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }
    
    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<College> createCollege(@RequestBody College college) {
        college.setIsActive(true);
        return ResponseEntity.ok(collegeRepository.save(college));
    }
    
    @GetMapping("/{collegeId}/departments")
    public ResponseEntity<List<Department>> getDepartments(@PathVariable Long collegeId) {
        return ResponseEntity.ok(departmentRepository.findByCollegeId(collegeId));
    }
    
    @PostMapping("/departments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'COLLEGE_ADMIN')")
    public ResponseEntity<Department> createDepartment(@RequestBody Department department) {
        department.setIsActive(true);
        return ResponseEntity.ok(departmentRepository.save(department));
    }
}