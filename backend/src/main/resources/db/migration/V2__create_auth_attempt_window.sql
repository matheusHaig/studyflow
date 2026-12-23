CREATE TABLE auth_attempt_window (
    scope_key bytea PRIMARY KEY,
    attempts integer NOT NULL CHECK (attempts > 0),
    expires_at timestamptz NOT NULL
);

CREATE INDEX auth_attempt_window_expiry ON auth_attempt_window (expires_at);
