
CREATE TABLE matching_results (
    id CHAR(36) NOT NULL,
    lost_report_id CHAR(36) NOT NULL,
    found_report_id CHAR(36) NOT NULL,

    similarity_score DECIMAL(5,2) NOT NULL,
    priority_score DECIMAL(5,2) NOT NULL,
    final_score DECIMAL(5,2) NOT NULL,

    match_level VARCHAR(10) NOT NULL,

    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_matching_results
        PRIMARY KEY (id),

    CONSTRAINT uq_matching_report_pair
        UNIQUE (lost_report_id, found_report_id),

    CONSTRAINT ck_matching_similarity
        CHECK (similarity_score BETWEEN 0 AND 100),

    CONSTRAINT ck_matching_priority
        CHECK (priority_score BETWEEN 0 AND 100),

    CONSTRAINT ck_matching_final_score
        CHECK (final_score BETWEEN 0 AND 100),

    CONSTRAINT ck_matching_level
        CHECK (match_level IN ('HIGH', 'MEDIUM', 'LOW', 'WEAK')),

    INDEX idx_matching_lost_report (lost_report_id),
    INDEX idx_matching_found_report (found_report_id)

) ENGINE=InnoDB
DEFAULT CHARSET=utf8mb4
COLLATE=utf8mb4_unicode_ci;
