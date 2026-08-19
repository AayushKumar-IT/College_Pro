package com.studguard.repository;

import com.studguard.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    Optional<User> findByEmail(String email);
    List<User> findByCollegeId(Long collegeId);
    List<User> findByRole(User.Role role);
    List<User> findByRoleAndCollegeName(User.Role role, String collegeName);
    List<User> findByRoleAndCollegeNameAndDesignationIn(User.Role role, String collegeName, List<String> designations);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
    boolean existsByEmployeeId(String employeeId);
}
