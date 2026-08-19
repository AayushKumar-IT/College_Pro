package com.studguard.repository;

import com.studguard.model.Complaint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ComplaintRepository extends JpaRepository<Complaint, Long> {
    List<Complaint> findByStudentId(Long studentId);
    List<Complaint> findByStudentIdOrderByCreatedAtDesc(Long studentId);
    List<Complaint> findByCollegeId(Long collegeId);
    List<Complaint> findByCollegeName(String collegeName);
    List<Complaint> findByAssignedTo(Long assignedTo);
    List<Complaint> findByStatus(Complaint.Status status);
    List<Complaint> findByCollegeIdAndStatus(Long collegeId, Complaint.Status status);
    List<Complaint> findByCollegeNameAndStatus(String collegeName, Complaint.Status status);
    long countByStatus(Complaint.Status status);
    long countByCollegeId(Long collegeId);
    long countByCollegeIdAndStatus(Long collegeId, Complaint.Status status);
    long countByCollegeName(String collegeName);
    long countByCollegeNameAndStatus(String collegeName, Complaint.Status status);
    List<Complaint> findAllByOrderByCreatedAtDesc();
}
