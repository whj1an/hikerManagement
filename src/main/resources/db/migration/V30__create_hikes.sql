-- SEG3102 Project. Mark Chen, 300354734
-- Hikes aggregate (domain.hikes.Hike) and its lifecycle history (domain.hikes.LifecycleEvent).
-- The trail and the organizer belong to other aggregates: they are referenced by ID only, without
-- foreign keys (see docs/persistence-conventions.md). The lifecycle rows belong to the hike, so they
-- have a foreign key to it.

CREATE TABLE hikes (
    id                         UUID          PRIMARY KEY,
    title                      VARCHAR(200)  NOT NULL,
    description                VARCHAR(4000) NOT NULL,
    trail_id                   VARCHAR(100)  NOT NULL,
    organizer_id               UUID          NOT NULL,
    difficulty                 VARCHAR(20)   NOT NULL,

    start_at                   TIMESTAMPTZ   NOT NULL,
    expected_duration_seconds  BIGINT        NOT NULL,
    registration_deadline      TIMESTAMPTZ   NOT NULL,
    capacity                   INTEGER       NOT NULL,

    status                     VARCHAR(20)   NOT NULL,
    cancellation_reason        VARCHAR(1000),

    version                    BIGINT        NOT NULL,

    CONSTRAINT ck_hikes_difficulty CHECK (difficulty IN ('EASY', 'MODERATE', 'DIFFICULT', 'MOST_DIFFICULT')),
    CONSTRAINT ck_hikes_status CHECK (status IN ('OPEN', 'FULL', 'CLOSED', 'CANCELLED', 'COMPLETED')),
    CONSTRAINT ck_hikes_capacity CHECK (capacity > 0),
    CONSTRAINT ck_hikes_duration CHECK (expected_duration_seconds > 0),
    CONSTRAINT ck_hikes_deadline CHECK (registration_deadline < start_at)
);

-- Browse Hikes lists hikes by start time; the trail usage report looks hikes up by trail.
CREATE INDEX ix_hikes_start_at ON hikes (start_at);
CREATE INDEX ix_hikes_trail_id ON hikes (trail_id);

-- Append-only history of status changes, in the order the domain recorded them.
CREATE TABLE hike_lifecycle_events (
    hike_id          UUID          NOT NULL REFERENCES hikes (id) ON DELETE CASCADE,
    position         INTEGER       NOT NULL,
    from_status      VARCHAR(20),
    to_status        VARCHAR(20)   NOT NULL,
    actor_kind       VARCHAR(10)   NOT NULL,
    actor_account_id UUID,
    actor_job_id     VARCHAR(100),
    occurred_at      TIMESTAMPTZ   NOT NULL,
    reason           VARCHAR(1000),

    PRIMARY KEY (hike_id, position)
);
