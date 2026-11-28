ALTER TABLE abone
    ADD COLUMN durum VARCHAR(20) NOT NULL DEFAULT 'AKTIF'
        CHECK (durum IN ('BEKLIYOR', 'AKTIF', 'REDDEDILDI')),
    ADD COLUMN red_nedeni TEXT;

CREATE INDEX idx_abone_durum ON abone (durum);
