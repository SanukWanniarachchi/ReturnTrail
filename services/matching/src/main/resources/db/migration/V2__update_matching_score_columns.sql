
ALTER TABLE matching_results
    ADD COLUMN category_score DECIMAL(5,2) NOT NULL DEFAULT 0,
    ADD COLUMN location_score DECIMAL(5,2) NOT NULL DEFAULT 0,
    ADD COLUMN time_score DECIMAL(5,2) NOT NULL DEFAULT 0,

    ADD CONSTRAINT ck_matching_category_score
        CHECK (category_score BETWEEN 0 AND 50),

    ADD CONSTRAINT ck_matching_location_score
        CHECK (location_score BETWEEN 0 AND 30),

    ADD CONSTRAINT ck_matching_time_score
        CHECK (time_score BETWEEN 0 AND 20);
