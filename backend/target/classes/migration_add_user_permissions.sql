-- Migration to add user permissions and client access
-- Run this to add the new permission columns to the users table

ALTER TABLE users ADD COLUMN can_view_clients BOOLEAN DEFAULT FALSE;
ALTER TABLE users ADD COLUMN can_download_client_reports BOOLEAN DEFAULT FALSE;
ALTER TABLE users ADD COLUMN can_prepare_reports BOOLEAN DEFAULT FALSE;
ALTER TABLE users ADD COLUMN can_edit_reports BOOLEAN DEFAULT FALSE;
ALTER TABLE users ADD COLUMN can_download_reports BOOLEAN DEFAULT FALSE;
ALTER TABLE users ADD COLUMN can_add_client_applications BOOLEAN DEFAULT FALSE;

-- Create user_client_access table for many-to-many relationship
CREATE TABLE IF NOT EXISTS user_client_access (
    user_id BIGINT NOT NULL,
    client_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, client_id),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (client_id) REFERENCES clients(id) ON DELETE CASCADE
);