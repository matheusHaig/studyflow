CREATE TABLE routine_subject_color (
    owner_id bigint NOT NULL REFERENCES weekly_routine(owner_id),
    subject_id bigint NOT NULL REFERENCES catalog_subject(id) ON DELETE CASCADE,
    color varchar(7) NOT NULL CHECK (color ~ '^#[0-9a-fA-F]{6}$'),
    PRIMARY KEY (owner_id, subject_id)
);
