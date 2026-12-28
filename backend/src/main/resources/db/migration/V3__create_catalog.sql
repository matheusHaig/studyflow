CREATE TABLE catalog_subject (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    owner_id bigint REFERENCES app_user(id),
    name varchar(100) NOT NULL CHECK (char_length(name) >= 2),
    name_key text COLLATE "C" NOT NULL
);

CREATE UNIQUE INDEX subject_global_name ON catalog_subject (name_key) WHERE owner_id IS NULL;
CREATE UNIQUE INDEX subject_private_name ON catalog_subject (owner_id, name_key) WHERE owner_id IS NOT NULL;

CREATE TABLE catalog_topic (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    subject_id bigint NOT NULL REFERENCES catalog_subject(id),
    owner_id bigint REFERENCES app_user(id),
    name varchar(100) NOT NULL CHECK (char_length(name) >= 2),
    name_key text COLLATE "C" NOT NULL
);

CREATE UNIQUE INDEX topic_global_name ON catalog_topic (subject_id, name_key) WHERE owner_id IS NULL;
CREATE UNIQUE INDEX topic_private_name ON catalog_topic (owner_id, subject_id, name_key) WHERE owner_id IS NOT NULL;
