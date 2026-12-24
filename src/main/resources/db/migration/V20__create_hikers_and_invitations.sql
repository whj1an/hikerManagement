-- SEG3102 Project. Haojian Wang, 300411829
-- Hikers aggregate (domain.hikers.Hiker) and invitations (domain.hikers.Invitation).
-- An ActorRef is stored as three columns: <prefix>_kind, <prefix>_account_id, <prefix>_job_id.
-- Other aggregates are referenced by ID only, without foreign keys (see docs/persistence-conventions.md).

CREATE TABLE hikers (
    id                               UUID         PRIMARY KEY,
    email                            VARCHAR(320) NOT NULL,
    name                             VARCHAR(200) NOT NULL,
    phone                            VARCHAR(50)  NOT NULL,
    date_of_birth                    DATE         NOT NULL,
    skill_level                      VARCHAR(20)  NOT NULL,
    home_address                     VARCHAR(500) NOT NULL,
    emergency_contact_name           VARCHAR(200) NOT NULL,
    emergency_contact_phone          VARCHAR(50)  NOT NULL,

    waiver_accepted_at               TIMESTAMPTZ  NOT NULL,
    waiver_guardian_name             VARCHAR(200),

    membership_status                VARCHAR(20)  NOT NULL,
    membership_changed_by_kind       VARCHAR(10)  NOT NULL,
    membership_changed_by_account_id UUID,
    membership_changed_by_job_id     VARCHAR(100),
    membership_changed_at            TIMESTAMPTZ  NOT NULL,

    -- Leader certification: all NULL until an administrator records one.
    cert_number                      VARCHAR(100),
    cert_issue_date                  DATE,
    cert_expiry_date                 DATE,
    cert_organizer_level             VARCHAR(20),
    cert_approved_by_kind            VARCHAR(10),
    cert_approved_by_account_id      UUID,
    cert_approved_by_job_id          VARCHAR(100),
    cert_approved_at                 TIMESTAMPTZ,

    last_updated_by_kind             VARCHAR(10)  NOT NULL,
    last_updated_by_account_id       UUID,
    last_updated_by_job_id           VARCHAR(100),
    last_updated_at                  TIMESTAMPTZ  NOT NULL,

    version                          BIGINT       NOT NULL,

    CONSTRAINT uq_hikers_email UNIQUE (email),
    CONSTRAINT ck_hikers_skill_level CHECK (skill_level IN ('BEGINNER', 'INTERMEDIATE', 'ADVANCED', 'EXPERT')),
    CONSTRAINT ck_hikers_membership_status CHECK (membership_status IN ('ACTIVE', 'EXPIRED', 'SUSPENDED')),
    CONSTRAINT ck_hikers_cert_level CHECK (cert_organizer_level IS NULL
        OR cert_organizer_level IN ('EASY', 'MODERATE', 'DIFFICULT', 'MOST_DIFFICULT'))
);

CREATE TABLE invitations (
    code        VARCHAR(64) PRIMARY KEY,
    consumed_by UUID,
    version     BIGINT      NOT NULL
);
