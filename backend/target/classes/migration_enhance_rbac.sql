-- Migration script to add tenant_id to clients table
ALTER TABLE clients ADD COLUMN tenant_id VARCHAR(255) NOT NULL DEFAULT 'default';