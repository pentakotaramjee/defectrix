-- Migration to update user roles enum from ('ADMIN', 'TESTER', 'CLIENT') to ('ADMIN', 'MANAGER', 'DEVELOPER')
-- Run this if you have an existing database that needs the role enum updated

-- First, update existing invalid role values to valid ones
UPDATE users SET role = 'DEVELOPER' WHERE role = 'CLIENT';
UPDATE users SET role = 'MANAGER' WHERE role = 'TESTER';

-- Then alter the enum to match the new values
ALTER TABLE users MODIFY COLUMN role ENUM('ADMIN', 'MANAGER', 'DEVELOPER') NOT NULL DEFAULT 'DEVELOPER';