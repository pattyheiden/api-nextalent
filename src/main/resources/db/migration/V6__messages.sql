CREATE TABLE messages (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sender_id VARCHAR(64) NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    recipient_id VARCHAR(64) NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    text VARCHAR(2000) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    read_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT ck_messages_people CHECK (sender_id <> recipient_id)
);

CREATE INDEX ix_messages_sender ON messages (sender_id, recipient_id, id);
CREATE INDEX ix_messages_recipient ON messages (recipient_id, sender_id, id);
