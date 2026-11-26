CREATE TABLE bildirim (
    id BIGSERIAL PRIMARY KEY,
    kullanici_id BIGINT NOT NULL REFERENCES kullanici (id) ON DELETE CASCADE,
    baslik VARCHAR(200) NOT NULL,
    mesaj TEXT NOT NULL,
    tur VARCHAR(30) NOT NULL CHECK (tur IN ('FATURA', 'ARIZA', 'DUYURU', 'GENEL')),
    okundu BOOLEAN NOT NULL DEFAULT FALSE,
    olusturma_zamani TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    okunma_zamani TIMESTAMPTZ
);

CREATE INDEX idx_bildirim_kullanici_olusturma
    ON bildirim (kullanici_id, olusturma_zamani DESC);
