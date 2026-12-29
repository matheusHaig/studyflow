CREATE TABLE weekly_routine (
    owner_id bigint PRIMARY KEY REFERENCES app_user(id),
    version bigint NOT NULL DEFAULT 0
);

CREATE TABLE routine_block (
    owner_id bigint NOT NULL REFERENCES weekly_routine(owner_id),
    day_of_week integer NOT NULL CHECK (day_of_week BETWEEN 1 AND 7),
    start_minute integer NOT NULL CHECK (start_minute >= 0),
    end_minute integer NOT NULL CHECK (end_minute <= 1440 AND end_minute > start_minute),
    subject_id bigint NOT NULL REFERENCES catalog_subject(id),
    PRIMARY KEY (owner_id, day_of_week, start_minute)
);
