-- Migration to add view-only VAPT reports permission
-- Run this to add the new permission column for view-only VAPT reports access

ALTER TABLE users ADD COLUMN can_view_only_vapt_reports BOOLEAN DEFAULT FALSE;