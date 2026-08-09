package com.studguard.repository;

import com.studguard.model.ComplaintImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ComplaintImageRepository extends JpaRepository<ComplaintImage, Long> {
    List<ComplaintImage> findByComplaintId(Long complaintId);
    List<ComplaintImage> findByComplaintIdAndIsActiveTrue(Long complaintId);
    void deleteByComplaintId(Long complaintId);
    long countByComplaintId(Long complaintId);
}