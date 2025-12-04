-- D E F E C T R I X Database Schema for MySQL
-- MySQL compatible version of the schema

-- Users table for authentication and roles
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('ADMIN', 'MANAGER', 'DEVELOPER') NOT NULL DEFAULT 'DEVELOPER',
    first_name VARCHAR(50),
    last_name VARCHAR(50),
    is_active BOOLEAN DEFAULT TRUE,
    -- Permission flags
    can_view_clients BOOLEAN DEFAULT FALSE,
    can_download_client_reports BOOLEAN DEFAULT FALSE,
    can_prepare_reports BOOLEAN DEFAULT FALSE,
    can_edit_reports BOOLEAN DEFAULT FALSE,
    can_download_reports BOOLEAN DEFAULT FALSE,
    can_add_client_applications BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_username (username),
    INDEX idx_email (email),
    INDEX idx_role (role)
);

-- User-Client access table for many-to-many relationship
CREATE TABLE IF NOT EXISTS user_client_access (
    user_id BIGINT NOT NULL,
    client_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, client_id),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (client_id) REFERENCES clients(id) ON DELETE CASCADE
);

-- Clients table
CREATE TABLE IF NOT EXISTS clients (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    client_name VARCHAR(100) NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    company_name VARCHAR(100),
    contact_number VARCHAR(20),
    description TEXT,
    manager VARCHAR(100),
    added_by BIGINT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
    -- Removed FOREIGN KEY reference to users table
);

-- Applications table
CREATE TABLE IF NOT EXISTS applications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_name VARCHAR(100) NOT NULL,
    client_id BIGINT NOT NULL,
    environment ENUM('PRODUCTION', 'STAGING', 'DEVELOPMENT', 'TESTING') DEFAULT 'PRODUCTION',
    technology_stack TEXT,
    added_by BIGINT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (client_id) REFERENCES clients(id) ON DELETE CASCADE
    -- Removed FOREIGN KEY reference to users table
);

-- Test Plans / Vulnerabilities table
CREATE TABLE IF NOT EXISTS test_plans (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    vulnerability_name VARCHAR(200) NOT NULL,
    severity ENUM('CRITICAL', 'HIGH', 'MEDIUM', 'LOW', 'INFO') NOT NULL,
    description TEXT,
    test_procedure TEXT NOT NULL,
    remediation TEXT,
    test_case_id VARCHAR(20) UNIQUE NOT NULL,
    added_by BIGINT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
    -- Removed FOREIGN KEY reference to users table
);

-- Defects table
CREATE TABLE IF NOT EXISTS defects (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    defect_id VARCHAR(20) UNIQUE NOT NULL,
    client_id BIGINT NOT NULL,
    application_id BIGINT NOT NULL,
    test_plan_id BIGINT NOT NULL,
    severity ENUM('CRITICAL', 'HIGH', 'MEDIUM', 'LOW', 'INFO') NOT NULL,
    description TEXT NOT NULL,
    testing_procedure TEXT,
    poc_path VARCHAR(255),
    tested_by VARCHAR(255),
    closed_date TIMESTAMP NULL,
    manager VARCHAR(255),
    assigned_to BIGINT,
    status ENUM('NEW', 'OPEN', 'IN_PROGRESS', 'RETEST', 'CLOSED') DEFAULT 'NEW',
    created_by BIGINT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (client_id) REFERENCES clients(id) ON DELETE CASCADE,
    FOREIGN KEY (application_id) REFERENCES applications(id) ON DELETE CASCADE,
    FOREIGN KEY (test_plan_id) REFERENCES test_plans(id)
    -- Removed FOREIGN KEY references to users table
);

-- Defect status history table for timeline tracking
CREATE TABLE IF NOT EXISTS defect_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    defect_id BIGINT NOT NULL,
    old_status ENUM('NEW', 'OPEN', 'IN_PROGRESS', 'RETEST', 'CLOSED'),
    new_status ENUM('NEW', 'OPEN', 'IN_PROGRESS', 'RETEST', 'CLOSED') NOT NULL,
    changed_by BIGINT,
    change_reason TEXT,
    changed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (defect_id) REFERENCES defects(id) ON DELETE CASCADE
    -- Removed FOREIGN KEY reference to users table
);

-- Reports table for scheduled/auto-generated reports
CREATE TABLE IF NOT EXISTS reports (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    report_name VARCHAR(100) NOT NULL,
    report_type ENUM('WEEKLY', 'MONTHLY', 'QUARTERLY', 'HALF_YEARLY', 'YEARLY') NOT NULL,
    generated_by BIGINT,
    file_path VARCHAR(255),
    generated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
    -- Removed FOREIGN KEY reference to users table
);

-- VAPT Reports table
CREATE TABLE IF NOT EXISTS vapt_reports (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    client_id BIGINT NOT NULL,
    application_id BIGINT NOT NULL,
    report_name VARCHAR(255) NOT NULL,
    status ENUM('INITIALIZED', 'IN_PROGRESS', 'COMPLETED') DEFAULT 'INITIALIZED',
    created_by BIGINT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    -- New fields for enhanced report template
    assessment_date DATE,
    expiry_date DATE,
    report_version VARCHAR(50),
    prepared_by VARCHAR(100),
    reviewed_by VARCHAR(100),
    submitted_to VARCHAR(100),
    objective TEXT,
    scope TEXT,
    approach TEXT,
    key_highlights TEXT,
    overall_risk VARCHAR(50),
    asset_type VARCHAR(100),
    urls TEXT,
    start_date DATE,
    end_date DATE,
    total_days BIGINT,
    testers VARCHAR(255),
    critical_count BIGINT DEFAULT 0,
    high_count BIGINT DEFAULT 0,
    medium_count BIGINT DEFAULT 0,
    low_count BIGINT DEFAULT 0,
    info_count BIGINT DEFAULT 0,
    posture_level VARCHAR(50),
    recommendations TEXT,
    next_steps TEXT,
    approved_by VARCHAR(100),
    FOREIGN KEY (client_id) REFERENCES clients(id) ON DELETE CASCADE,
    FOREIGN KEY (application_id) REFERENCES applications(id) ON DELETE CASCADE
    -- Removed FOREIGN KEY reference to users table
);

-- VAPT Test Cases table
CREATE TABLE IF NOT EXISTS vapt_test_cases (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    vapt_report_id BIGINT NOT NULL,
    test_plan_id BIGINT NOT NULL,
    status ENUM('NOT_STARTED', 'IN_PROGRESS', 'PASSED', 'FAILED', 'NOT_APPLICABLE') DEFAULT 'NOT_STARTED',
    findings TEXT,
    description TEXT,
    test_procedure TEXT,
    severity ENUM('CRITICAL', 'HIGH', 'MEDIUM', 'LOW', 'INFO'),
    vulnerability_status ENUM('OPEN', 'CLOSED') DEFAULT 'OPEN',
    closed_date TIMESTAMP NULL,
    updated_by BIGINT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (vapt_report_id) REFERENCES vapt_reports(id) ON DELETE CASCADE,
    FOREIGN KEY (test_plan_id) REFERENCES test_plans(id)
    -- Removed FOREIGN KEY reference to users table
);

-- VAPT POC (Proof of Concept) table
CREATE TABLE IF NOT EXISTS vapt_pocs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    vapt_test_case_id BIGINT NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_path VARCHAR(500) NOT NULL,
    description TEXT,
    evidences TEXT,
    uploaded_by BIGINT,
    uploaded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (vapt_test_case_id) REFERENCES vapt_test_cases(id) ON DELETE CASCADE
    -- Removed FOREIGN KEY reference to users table
-- Notifications table for system alerts and expiry warnings
CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    message TEXT NOT NULL,
    type ENUM('REPORT_EXPIRY_WARNING', 'REPORT_EXPIRED', 'SYSTEM_ALERT') NOT NULL,
    priority ENUM('LOW', 'MEDIUM', 'HIGH', 'CRITICAL') NOT NULL,
    is_read BOOLEAN DEFAULT FALSE,
    vapt_report_id BIGINT,
    days_until_expiry INT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (vapt_report_id) REFERENCES vapt_reports(id) ON DELETE CASCADE,
    INDEX idx_is_read (is_read),
    INDEX idx_type (type),
    INDEX idx_vapt_report_id (vapt_report_id),
    INDEX idx_created_at (created_at)
);