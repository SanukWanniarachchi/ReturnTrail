CREATE TABLE users (
    id CHAR(36) NOT NULL,
    display_name VARCHAR(150) NOT NULL,
    student_id VARCHAR(50) NOT NULL,
    student_email VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    terms_accepted TINYINT(1) NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uq_users_student_id UNIQUE (student_id),
    CONSTRAINT uq_users_student_email UNIQUE (student_email),
    CONSTRAINT ck_users_terms_accepted CHECK (terms_accepted = 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;