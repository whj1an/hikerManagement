CREATE TABLE notifications (
    id uuid PRIMARY KEY,
    version bigint NOT NULL,
    type varchar(255) NOT NULL,
    recipient_id uuid NOT NULL,
    hike_id uuid NOT NULL,
    sign_up_id uuid,
    email text NOT NULL,
    subject text NOT NULL,
    body text NOT NULL,
    deduplication_key text NOT NULL,
    created_at timestamptz NOT NULL,
    warning varchar(255),
    forecast_date date,
    cancellation_reason text,
    status varchar(255) NOT NULL,
    next_attempt_at timestamptz NOT NULL,
    attempts_json text NOT NULL,
    UNIQUE (deduplication_key)
);

CREATE TABLE reminder_batches (
    id uuid PRIMARY KEY,
    version bigint NOT NULL,
    hike_id uuid NOT NULL,
    hike_date date NOT NULL,
    actor_kind varchar(255) NOT NULL,
    actor_account_id uuid,
    actor_job_id text,
    ran_at timestamptz NOT NULL,
    weather_warning_included boolean NOT NULL,
    notification_ids_json text NOT NULL,
    UNIQUE (hike_id, hike_date)
);

CREATE INDEX notifications_due ON notifications (status, next_attempt_at);
