CREATE TABLE jobs
(
    id           BIGSERIAL PRIMARY KEY,
    external_id  VARCHAR(255)             NOT NULL UNIQUE,
    title        VARCHAR(500)             NOT NULL,
    company_name VARCHAR(255),
    location     VARCHAR(500),
    description  TEXT,
    job_url      VARCHAR(1000),
    job_function VARCHAR(255),
    industry     VARCHAR(255),
    is_remote    BOOLEAN                  NOT NULL DEFAULT FALSE,
    posted_at    TIMESTAMP WITH TIME ZONE,
    scraped_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    is_active    BOOLEAN                  NOT NULL DEFAULT TRUE
);

CREATE INDEX idx_jobs_external_id ON jobs (external_id);
CREATE INDEX idx_jobs_company_name ON jobs (company_name);
CREATE INDEX idx_jobs_location ON jobs (location);
CREATE INDEX idx_jobs_job_function ON jobs (job_function);
CREATE INDEX idx_jobs_industry ON jobs (industry);
CREATE INDEX idx_jobs_is_remote ON jobs (is_remote);
CREATE INDEX idx_jobs_is_active ON jobs (is_active);
CREATE INDEX idx_jobs_posted_at ON jobs (posted_at DESC);

CREATE TABLE job_tags
(
    id     BIGSERIAL PRIMARY KEY,
    job_id BIGINT       NOT NULL REFERENCES jobs (id) ON DELETE CASCADE,
    tag    VARCHAR(255) NOT NULL
);

CREATE INDEX idx_job_tags_job_id ON job_tags (job_id);
CREATE INDEX idx_job_tags_tag ON job_tags (tag);

CREATE TABLE scrape_logs
(
    id               BIGSERIAL PRIMARY KEY,
    started_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    finished_at      TIMESTAMP WITH TIME ZONE,
    jobs_found       INTEGER DEFAULT 0,
    jobs_added       INTEGER DEFAULT 0,
    jobs_updated     INTEGER DEFAULT 0,
    jobs_deactivated INTEGER DEFAULT 0,
    status           VARCHAR(50),
    error_message    TEXT
);
