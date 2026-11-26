CREATE TABLE fcm_token (
    id BIGSERIAL PRIMARY KEY,
    kullanici_id BIGINT NOT NULL REFERENCES kullanici(id) ON DELETE CASCADE,
    token VARCHAR(512) NOT NULL UNIQUE,
    olusturma_zamani TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_fcm_token_kullanici_id ON fcm_token(kullanici_id);
