-- Migration to add tab access permissions and application access
-- Run this to add the new permission columns and application access table

ALTER TABLE users ADD COLUMN can_access_clients BOOLEAN DEFAULT FALSE;
ALTER TABLE users ADD COLUMN can_access_applications BOOLEAN DEFAULT FALSE;
ALTER TABLE users ADD COLUMN can_access_test_plans BOOLEAN DEFAULT FALSE;
ALTER TABLE users ADD COLUMN can_access_vapt_reports BOOLEAN DEFAULT FALSE;
ALTER TABLE users ADD COLUMN can_access_defects BOOLEAN DEFAULT FALSE;
ALTER TABLE users ADD COLUMN can_access_user_management BOOLEAN DEFAULT FALSE;

-- Create user_application_access table for many-to-many relationship
CREATE TABLE IF NOT EXISTS user_application_access (
    user_id BIGINT NOT NULL,
    application_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, application_id),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (application_id) REFERENCES applications(id) ON DELETE CASCADE
);