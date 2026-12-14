-- Lab 7: persistent friendship requests.
-- Run this script while connected to the socialnetwork database.

BEGIN;

CREATE TABLE IF NOT EXISTS friend_requests (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    from_id BIGINT NOT NULL,
    to_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL,
    "date" TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_friend_requests_from
        FOREIGN KEY (from_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_friend_requests_to
        FOREIGN KEY (to_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT chk_friend_requests_status
        CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    CONSTRAINT chk_friend_requests_not_self
        CHECK (from_id <> to_id)
);

-- A pair may have only one pending invitation at a time, regardless of direction.
CREATE UNIQUE INDEX IF NOT EXISTS uq_friend_requests_pending_pair
    ON friend_requests (LEAST(from_id, to_id), GREATEST(from_id, to_id))
    WHERE status = 'PENDING';

CREATE INDEX IF NOT EXISTS idx_friend_requests_recipient_date
    ON friend_requests (to_id, "date" DESC, id DESC);

COMMIT;

SELECT to_regclass('public.friend_requests');