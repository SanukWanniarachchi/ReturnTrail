ALTER TABLE recovery_requests
    ADD COLUMN ownership_verified TINYINT(1) NOT NULL DEFAULT 0,
    ADD COLUMN share_contact TINYINT(1) NOT NULL DEFAULT 0;
