CREATE TABLE hike_rosters (
    hike_id UUID PRIMARY KEY,
    capacity INTEGER NOT NULL CHECK (capacity > 0),
    next_sequence BIGINT NOT NULL CHECK (next_sequence > 0),
    cancelled BOOLEAN NOT NULL,
    version BIGINT NOT NULL
);

CREATE TABLE sign_ups (
    id UUID PRIMARY KEY,
    hike_id UUID NOT NULL REFERENCES hike_rosters(hike_id) ON DELETE CASCADE,
    hiker_id UUID NOT NULL,
    signed_up_at TIMESTAMPTZ NOT NULL,
    sequence BIGINT NOT NULL,
    UNIQUE (hike_id, sequence)
);

CREATE TABLE sign_up_status_changes (
    sign_up_id UUID NOT NULL REFERENCES sign_ups(id) ON DELETE CASCADE,
    position INTEGER NOT NULL,
    status VARCHAR(255) NOT NULL,
    cause VARCHAR(255) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    actor_kind VARCHAR(255) NOT NULL,
    actor_account_id UUID,
    actor_job_id VARCHAR(255),
    trigger_kind VARCHAR(255),
    trigger_account_id UUID,
    trigger_job_id VARCHAR(255),
    PRIMARY KEY (sign_up_id, position)
);

INSERT INTO hike_rosters (hike_id, capacity, next_sequence, cancelled, version)
SELECT id, capacity, 1, status = 'CANCELLED', 0 FROM hikes;
