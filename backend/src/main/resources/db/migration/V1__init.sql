create table teams (
    id   bigserial primary key,
    name varchar(100) not null,
    slug varchar(120) not null unique
);

create table users (
    id            bigserial primary key,
    team_id       bigint       not null references teams (id) on delete cascade,
    email         varchar(255) not null unique,
    password_hash varchar(100) not null
);

create table monitors (
    id                   bigserial primary key,
    team_id              bigint        not null references teams (id) on delete cascade,
    name                 varchar(100)  not null,
    url                  varchar(2048) not null,
    method               varchar(10)   not null,
    interval_seconds     int           not null,
    timeout_ms           int           not null,
    expected_status      int           not null,
    alert_webhook_url    varchar(2048),
    alert_email          varchar(255),
    paused               boolean       not null default false,
    status               varchar(10)   not null,
    last_checked_at      timestamptz,
    next_check_at        timestamptz   not null,
    consecutive_failures int           not null default 0,
    last_response_ms     int
);

create index idx_monitors_team on monitors (team_id);
create index idx_monitors_due on monitors (next_check_at) where paused = false;

create table check_results (
    id          bigserial primary key,
    monitor_id  bigint      not null references monitors (id) on delete cascade,
    checked_at  timestamptz not null,
    ok          boolean     not null,
    status_code int,
    response_ms int,
    error       varchar(500)
);

create index idx_check_results_monitor_time on check_results (monitor_id, checked_at);
create index idx_check_results_checked_at on check_results (checked_at);

create table incidents (
    id          bigserial primary key,
    monitor_id  bigint      not null references monitors (id) on delete cascade,
    started_at  timestamptz not null,
    resolved_at timestamptz,
    cause       varchar(500)
);

create index idx_incidents_monitor on incidents (monitor_id, started_at);
