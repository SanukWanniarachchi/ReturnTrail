
CREATE TABLE recovery_requests (
    id CHAR(36) NOT NULL,
    match_id CHAR(36) NOT NULL,

    lost_report_id CHAR(36) NOT NULL,
    found_report_id CHAR(36) NOT NULL,

    lost_owner_id CHAR(36) NOT NULL,
    found_owner_id CHAR(36) NOT NULL,

    ownership_detail TEXT NOT NULL,

    status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',

    contact_shared TINYINT(1) NOT NULL DEFAULT 0,
    contact_number VARCHAR(20) NULL,

    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_recovery_requests
        PRIMARY KEY (id),

    CONSTRAINT uq_recovery_match
        UNIQUE (match_id),

    CONSTRAINT ck_recovery_status
        CHECK (status IN ('REQUESTED', 'VERIFIED', 'DECLINED', 'RETURNED')),

    CONSTRAINT ck_recovery_contact_shared
        CHECK (contact_shared IN (0, 1)),

    INDEX idx_recovery_match (match_id),
    INDEX idx_recovery_lost_report (lost_report_id),
    INDEX idx_recovery_found_report (found_report_id),
    INDEX idx_recovery_lost_owner (lost_owner_id),
    INDEX idx_recovery_found_owner (found_owner_id)

) ENGINE=InnoDB
DEFAULT CHARSET=utf8mb4
COLLATE=utf8mb4_unicode_ci;
