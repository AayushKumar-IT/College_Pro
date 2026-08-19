-- ============================================================
-- STUDGUARD DATABASE SCHEMA - MySQL Version
-- ============================================================

-- Drop database if exists
DROP DATABASE IF EXISTS studguard;

-- Create database
CREATE DATABASE studguard;
USE studguard;

-- ============================================================
-- 1. USERS TABLE
-- ============================================================
CREATE TABLE users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) UNIQUE NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    role ENUM('STUDENT', 'FACULTY', 'COLLEGE_ADMIN', 'SUPER_ADMIN') NOT NULL,
    college_id BIGINT,
    department_id BIGINT,
    phone VARCHAR(20),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- ============================================================
-- 2. COLLEGES TABLE
-- ============================================================
CREATE TABLE colleges (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    code VARCHAR(20) UNIQUE NOT NULL,
    address TEXT,
    email VARCHAR(100),
    phone VARCHAR(20),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- ============================================================
-- 3. DEPARTMENTS TABLE
-- ============================================================
CREATE TABLE departments (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    code VARCHAR(20) UNIQUE NOT NULL,
    college_id BIGINT,
    hod_id BIGINT,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (college_id) REFERENCES colleges(id) ON DELETE CASCADE,
    FOREIGN KEY (hod_id) REFERENCES users(id) ON DELETE SET NULL
);

-- ============================================================
-- 4. COMPLAINTS TABLE
-- ============================================================
CREATE TABLE complaints (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    student_name VARCHAR(100),
    college_id BIGINT,
    college_name VARCHAR(200),
    department_id BIGINT,
    department_name VARCHAR(150),
    category VARCHAR(50) NOT NULL,
    subject VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    priority ENUM('LOW', 'MEDIUM', 'HIGH', 'URGENT') DEFAULT 'MEDIUM',
    status ENUM('SUBMITTED', 'UNDER_REVIEW', 'ASSIGNED', 'IN_PROGRESS', 'RESOLVED', 'REJECTED', 'CLOSED') DEFAULT 'SUBMITTED',
    assigned_to BIGINT,
    assigned_by BIGINT,
    resolution_comment TEXT,
    resolved_at TIMESTAMP,
    closed_at TIMESTAMP,
    reviewed_at TIMESTAMP,
    submitted_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (college_id) REFERENCES colleges(id) ON DELETE SET NULL,
    FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE SET NULL,
    FOREIGN KEY (assigned_to) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (assigned_by) REFERENCES users(id) ON DELETE SET NULL
);

-- ============================================================
-- 5. COMPLAINT IMAGES TABLE
-- ============================================================
CREATE TABLE complaint_images (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    complaint_id BIGINT NOT NULL,
    image_url VARCHAR(500) NOT NULL,
    image_name VARCHAR(255),
    file_size BIGINT,
    content_type VARCHAR(100),
    uploaded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    is_active BOOLEAN DEFAULT TRUE,
    FOREIGN KEY (complaint_id) REFERENCES complaints(id) ON DELETE CASCADE,
    INDEX idx_complaint_images_complaint (complaint_id)
);

-- ============================================================
-- 6. COMPLAINT HISTORY TABLE
-- ============================================================
CREATE TABLE complaint_history (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    complaint_id BIGINT NOT NULL,
    status VARCHAR(50) NOT NULL,
    note TEXT,
    changed_by BIGINT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (complaint_id) REFERENCES complaints(id) ON DELETE CASCADE,
    FOREIGN KEY (changed_by) REFERENCES users(id) ON DELETE CASCADE
);

-- ============================================================
-- 7. FEEDBACK TABLE
-- ============================================================
CREATE TABLE feedback (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    complaint_id BIGINT UNIQUE NOT NULL,
    rating INT CHECK (rating >= 1 AND rating <= 5),
    comment TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (complaint_id) REFERENCES complaints(id) ON DELETE CASCADE
);

-- ============================================================
-- 8. NOTIFICATIONS TABLE
-- ============================================================
CREATE TABLE notifications (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    message TEXT NOT NULL,
    type VARCHAR(50),
    is_read BOOLEAN DEFAULT FALSE,
    complaint_id BIGINT,
    link VARCHAR(500),
    action_required BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (complaint_id) REFERENCES complaints(id) ON DELETE CASCADE,
    INDEX idx_notifications_user (user_id),
    INDEX idx_notifications_read (is_read)
);

-- ============================================================
-- 9. AUTH TOKENS TABLE
-- ============================================================
CREATE TABLE auth_tokens (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    token VARCHAR(100) UNIQUE NOT NULL,
    purpose ENUM('ADMIN_ACCESS', 'FACULTY_ACCESS', 'ACCOUNT_ACTIVATION') NOT NULL,
    user_id BIGINT,
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP NOT NULL,
    used_at TIMESTAMP,
    status ENUM('ACTIVE', 'USED', 'EXPIRED', 'REVOKED') DEFAULT 'ACTIVE',
    revoked_at TIMESTAMP,
    revoked_by BIGINT,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (revoked_by) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_auth_tokens_token (token),
    INDEX idx_auth_tokens_user (user_id),
    INDEX idx_auth_tokens_status (status)
);

-- ============================================================
-- 10. COMPLAINT ASSIGNMENTS TABLE
-- ============================================================
CREATE TABLE complaint_assignments (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    complaint_id BIGINT NOT NULL,
    assigned_to BIGINT NOT NULL,
    assigned_by BIGINT NOT NULL,
    assigned_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    note TEXT,
    FOREIGN KEY (complaint_id) REFERENCES complaints(id) ON DELETE CASCADE,
    FOREIGN KEY (assigned_to) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (assigned_by) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_complaint_assignments_complaint (complaint_id)
);

-- ============================================================
-- 11. NOTIFICATION PREFERENCES TABLE
-- ============================================================
CREATE TABLE notification_preferences (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT UNIQUE NOT NULL,
    email_notifications BOOLEAN DEFAULT TRUE,
    in_app_notifications BOOLEAN DEFAULT TRUE,
    status_updates BOOLEAN DEFAULT TRUE,
    assignment_notifications BOOLEAN DEFAULT TRUE,
    resolution_notifications BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- ============================================================
-- 12. INDEXES FOR PERFORMANCE
-- ============================================================
CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_role ON users(role);
CREATE INDEX idx_users_college ON users(college_id);
CREATE INDEX idx_complaints_student ON complaints(student_id);
CREATE INDEX idx_complaints_college ON complaints(college_id);
CREATE INDEX idx_complaints_status ON complaints(status);
CREATE INDEX idx_complaints_assigned_to ON complaints(assigned_to);

-- ============================================================
-- 13. VIEWS FOR DASHBOARD
-- ============================================================
CREATE VIEW vw_complaint_summary_by_college AS
SELECT 
    c.id AS college_id,
    c.name AS college_name,
    COUNT(cm.id) AS total_complaints,
    SUM(CASE WHEN cm.status = 'SUBMITTED' THEN 1 ELSE 0 END) AS submitted,
    SUM(CASE WHEN cm.status = 'UNDER_REVIEW' THEN 1 ELSE 0 END) AS under_review,
    SUM(CASE WHEN cm.status = 'ASSIGNED' THEN 1 ELSE 0 END) AS assigned,
    SUM(CASE WHEN cm.status = 'IN_PROGRESS' THEN 1 ELSE 0 END) AS in_progress,
    SUM(CASE WHEN cm.status = 'RESOLVED' THEN 1 ELSE 0 END) AS resolved,
    SUM(CASE WHEN cm.status = 'CLOSED' THEN 1 ELSE 0 END) AS closed,
    SUM(CASE WHEN cm.status = 'REJECTED' THEN 1 ELSE 0 END) AS rejected,
    AVG(CASE WHEN cm.resolved_at IS NOT NULL 
        THEN TIMESTAMPDIFF(HOUR, cm.created_at, cm.resolved_at) 
        ELSE NULL END) AS avg_resolution_hours
FROM colleges c
LEFT JOIN complaints cm ON c.id = cm.college_id
GROUP BY c.id, c.name;

CREATE VIEW vw_complaint_summary_by_department AS
SELECT 
    d.id AS department_id,
    d.name AS department_name,
    c.name AS college_name,
    COUNT(cm.id) AS total_complaints,
    SUM(CASE WHEN cm.status = 'SUBMITTED' THEN 1 ELSE 0 END) AS submitted,
    SUM(CASE WHEN cm.status = 'UNDER_REVIEW' THEN 1 ELSE 0 END) AS under_review,
    SUM(CASE WHEN cm.status = 'ASSIGNED' THEN 1 ELSE 0 END) AS assigned,
    SUM(CASE WHEN cm.status = 'IN_PROGRESS' THEN 1 ELSE 0 END) AS in_progress,
    SUM(CASE WHEN cm.status = 'RESOLVED' THEN 1 ELSE 0 END) AS resolved
FROM departments d
JOIN colleges c ON d.college_id = c.id
LEFT JOIN complaints cm ON d.id = cm.department_id
GROUP BY d.id, d.name, c.name;

-- ============================================================
-- 14. TRIGGERS
-- ============================================================

-- Auto-create notification preferences for new users
DELIMITER //
CREATE TRIGGER create_notification_preferences
AFTER INSERT ON users
FOR EACH ROW
BEGIN
    INSERT INTO notification_preferences (user_id) VALUES (NEW.id);
END//
DELIMITER ;

-- Auto-create notification on complaint assignment
DELIMITER //
CREATE TRIGGER complaint_assignment_notification
AFTER INSERT ON complaint_assignments
FOR EACH ROW
BEGIN
    INSERT INTO notifications (user_id, title, message, type, link, action_required, complaint_id)
    VALUES (
        NEW.assigned_to,
        'Complaint Assigned',
        CONCAT('A complaint has been assigned to you. ID: #', NEW.complaint_id),
        'ASSIGNMENT',
        CONCAT('/complaints/', NEW.complaint_id),
        TRUE,
        NEW.complaint_id
    );
END//
DELIMITER ;

-- Auto-add history on complaint status change
DELIMITER //
CREATE TRIGGER complaint_status_history
AFTER UPDATE ON complaints
FOR EACH ROW
BEGIN
    IF OLD.status != NEW.status THEN
        INSERT INTO complaint_history (complaint_id, status, note, changed_by)
        VALUES (
            NEW.id, 
            NEW.status, 
            CONCAT('Status changed from ', OLD.status, ' to ', NEW.status),
            NEW.assigned_by
        );
    END IF;
END//
DELIMITER ;

-- ============================================================
-- DONE! Database is ready for StudGuard
-- ============================================================