CREATE TABLE trails (
    id text PRIMARY KEY,
    version bigint NOT NULL,
    name text NOT NULL,
    type text NOT NULL,
    surface text NOT NULL,
    difficulty varchar(255) NOT NULL,
    open_season varchar(255) NOT NULL,
    parking_available boolean NOT NULL,
    hiking_permitted boolean NOT NULL,
    in_national_capital_region boolean NOT NULL,
    listed_in_latest_import boolean NOT NULL,
    last_import_id uuid NOT NULL,
    sector text NOT NULL,
    area text NOT NULL,
    geometry_json text NOT NULL,
    latitude double precision NOT NULL,
    longitude double precision NOT NULL
);

CREATE TABLE trail_imports (
    id uuid PRIMARY KEY,
    version bigint NOT NULL,
    started_at timestamptz NOT NULL,
    completed_at timestamptz,
    outcome varchar(255) NOT NULL,
    trail_ids_json text NOT NULL
);

CREATE TABLE season_policy (
    id uuid PRIMARY KEY,
    version bigint NOT NULL,
    time_zone text NOT NULL,
    windows_json text NOT NULL
);

INSERT INTO season_policy (id, version, time_zone, windows_json)
VALUES ('00000000-0000-0000-0000-000000006001', 0, 'America/Toronto', '[["SUMMER","--04-01","--11-30"],["WINTER","--12-01","--03-31"]]');
