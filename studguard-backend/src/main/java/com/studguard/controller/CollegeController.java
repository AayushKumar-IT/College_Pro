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
        return ResponseEntity.ok(collegeRepository.findByIsActiveTrue());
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
    
    @GetMapping("/departments")
    public ResponseEntity<List<Department>> getAllDepartments() {
        List<Department> departments = departmentRepository.findAll();
        if (departments.isEmpty()) {
            // Seed common default departments if table is empty
            seedDefaultDepartments();
            departments = departmentRepository.findAll();
        }
        return ResponseEntity.ok(departments);
    }
    
    @GetMapping("/{collegeId}/departments")
    public ResponseEntity<List<Department>> getDepartments(
        @PathVariable Long collegeId) {

        List<Department> departments = departmentRepository.findByCollegeIdIsNull();
        if (departments.isEmpty()) {
            seedDefaultDepartments();
            departments = departmentRepository.findByCollegeIdIsNull();
        }
        return ResponseEntity.ok(departments);
    }

    private void seedDefaultDepartments() {
        // 18 common departments as specified in the project requirements
        String[][] defaults = {
            {"B.Tech (Computer Science - Design)", "BTECH-CSD"},
            {"B.Tech (Computer Science - Artificial Intelligence)", "BTECH-CSAI"},
            {"B.Tech (Computer Science - Data Science)", "BTECH-CSDS"},
            {"B.Tech (Artificial Intelligence & Data Science)", "BTECH-AIDS"},
            {"Artificial Intelligence And Machine Learning", "AIML"},
            {"Internet Of Things (IoT)", "IOT"},
            {"Information Technology", "IT"},
            {"Computer Science & Engineering (CSE)", "CSE"},
            {"B.Tech (CSE - Cyber Security)", "BTECH-CS-CYBER"},
            {"Applied Sciences", "APPLIED-SCI"},
            {"Master of Computer Applications (MCA)", "MCA"},
            {"Master of Business Administration (MBA)", "MBA"},
            {"Master of Technology (M.Tech)", "MTECH"},
            {"Electronics & Communication Engineering", "ECE"},
            {"Civil Engineering", "CIVIL"},
            {"Mechanical Engineering", "MECH"},
            {"Electrical Engineering", "EE"},
            {"B.Tech (Lateral Entry- Second Year)", "BTECH-LE"}
        };
        for (String[] dept : defaults) {
            if (!departmentRepository.existsByCode(dept[1])) {
                Department d = new Department();
                d.setName(dept[0]);
                d.setCode(dept[1]);
                d.setCollegeId(null);
                d.setIsActive(true);
                departmentRepository.save(d);
            }
        }
    }
    
    @PostMapping("/departments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'COLLEGE_ADMIN')")
    public ResponseEntity<Department> createDepartment(
        @RequestBody Department department) {

    if (departmentRepository.existsByCode(department.getCode())) {
        return ResponseEntity.badRequest().build();
    }

    // All departments are common to all colleges
    department.setCollegeId(null);
    department.setIsActive(true);

    return ResponseEntity.ok(
        departmentRepository.save(department));
    }

    @PostMapping("/departments/add-missing")
    public ResponseEntity<Department> addMissingDepartment(
        @RequestBody Department department) {

    if (department.getName() == null ||
            department.getName().trim().isEmpty()) {
        return ResponseEntity.badRequest().build();
    }

    String name = department.getName().trim();

    // Check for duplicate name (case-insensitive)
    boolean nameExists = departmentRepository.findAll().stream()
        .anyMatch(d -> d.getName().equalsIgnoreCase(name));
    if (nameExists) {
        return ResponseEntity.status(409).build();
    }

    // Generate a code from the department name
    String code = name
            .toUpperCase()
            .replaceAll("[^A-Z0-9]+", "-")
            .replaceAll("^-|-$", "");

    // Make sure code is unique
    String baseCode = code;
    int counter = 1;

    while (departmentRepository.existsByCode(code)) {
        code = baseCode + "-" + counter++;
    }

    Department newDepartment = new Department();

    newDepartment.setName(name);
    newDepartment.setCode(code);
    newDepartment.setCollegeId(null);
    newDepartment.setHodId(null);
    newDepartment.setIsActive(true);

    return ResponseEntity.ok(
        departmentRepository.save(newDepartment));
    }
}