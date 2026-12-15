CREATE TABLE reports (
    id CHAR(36) NOT NULL,
    owner_id CHAR(36) NOT NULL,
    item_name VARCHAR(150) NOT NULL,
    report_type VARCHAR(10) NOT NULL,
    category VARCHAR(30) NOT NULL,
    campus_location VARCHAR(200) NOT NULL,
    occurred_at TIMESTAMP(6) NOT NULL,
    description VARCHAR(2000) NOT NULL,
    status VARCHAR(10) NOT NULL DEFAULT 'OPEN',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    return_recovery_id CHAR(36) NULL,

    CONSTRAINT pk_reports
        PRIMARY KEY (id),

    CONSTRAINT fk_reports_owner
        FOREIGN KEY (owner_id)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT ck_reports_type
        CHECK (report_type IN ('LOST', 'FOUND')),

    CONSTRAINT ck_reports_category
        CHECK (category IN ('ELECTRONICS', 'STUDENT_ID', 'CLOTHING', 'PERSONAL_ITEMS', 'OTHER')),

    CONSTRAINT ck_reports_status
        CHECK (status IN ('OPEN', 'RETURNED')),

    INDEX idx_reports_owner (owner_id),
    INDEX idx_reports_status_type_created (status, report_type, created_at),
    INDEX idx_reports_category (category),
    INDEX idx_reports_return_recovery (return_recovery_id)
) ENGINE=InnoDB
DEFAULT CHARSET=utf8mb4
COLLATE=utf8mb4_unicode_ci;

CREATE TABLE report_photos (
    id CHAR(36) NOT NULL,
    uploader_id CHAR(36) NOT NULL,
    storage_reference VARCHAR(1000) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    report_id CHAR(36) NULL,

    CONSTRAINT pk_report_photos
        PRIMARY KEY (id),

    CONSTRAINT fk_report_photos_uploader
        FOREIGN KEY (uploader_id)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_report_photos_report
        FOREIGN KEY (report_id)
        REFERENCES reports(id)
        ON DELETE CASCADE,

    INDEX idx_report_photos_report (report_id),
    INDEX idx_report_photos_uploader (uploader_id)
) ENGINE=InnoDB
DEFAULT CHARSET=utf8mb4
COLLATE=utf8mb4_unicode_ci;
