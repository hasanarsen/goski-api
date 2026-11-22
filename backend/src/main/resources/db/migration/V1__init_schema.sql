CREATE TABLE kullanici (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    sifre_hash VARCHAR(255) NOT NULL,
    rol VARCHAR(20) NOT NULL CHECK (rol IN ('ABONE', 'PERSONEL', 'ADMIN')),
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    olusturma_tarihi TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE abone (
    id BIGSERIAL PRIMARY KEY,
    kullanici_id BIGINT NOT NULL REFERENCES kullanici (id),
    abone_no VARCHAR(50) NOT NULL UNIQUE,
    ad_soyad VARCHAR(255) NOT NULL,
    tc_no VARCHAR(11) NOT NULL,
    telefon VARCHAR(30) NOT NULL,
    adres TEXT NOT NULL,
    abone_tipi VARCHAR(20) NOT NULL CHECK (abone_tipi IN ('KONUT', 'TICARI', 'SANAYI'))
);

CREATE TABLE sayac (
    id BIGSERIAL PRIMARY KEY,
    abone_id BIGINT NOT NULL REFERENCES abone (id),
    seri_no VARCHAR(100) NOT NULL UNIQUE,
    konum TEXT NOT NULL,
    kurulum_tarihi DATE NOT NULL,
    durum VARCHAR(20) NOT NULL CHECK (durum IN ('AKTIF', 'PASIF', 'ARIZALI')),
    kacak_suphesi BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE okuma (
    id BIGSERIAL PRIMARY KEY,
    sayac_id BIGINT NOT NULL REFERENCES sayac (id),
    deger_m3 NUMERIC(14, 3) NOT NULL CHECK (deger_m3 >= 0),
    okuma_zamani TIMESTAMPTZ NOT NULL,
    kaynak VARCHAR(20) NOT NULL CHECK (kaynak IN ('MANUEL', 'TOPLU', 'SIMULATOR')),
    okuyan_personel_id BIGINT REFERENCES kullanici (id),
    CONSTRAINT uq_okuma_sayac_zamani UNIQUE (sayac_id, okuma_zamani)
);

CREATE TABLE tarife (
    id BIGSERIAL PRIMARY KEY,
    ad VARCHAR(150) NOT NULL,
    abone_tipi VARCHAR(20) NOT NULL CHECK (abone_tipi IN ('KONUT', 'TICARI', 'SANAYI')),
    gecerlilik_baslangic DATE NOT NULL,
    gecerlilik_bitis DATE,
    sabit_bedel NUMERIC(12, 2) NOT NULL CHECK (sabit_bedel >= 0),
    CONSTRAINT ck_tarife_gecerlilik CHECK (
        gecerlilik_bitis IS NULL OR gecerlilik_bitis >= gecerlilik_baslangic
    )
);

CREATE TABLE tarife_kademe (
    id BIGSERIAL PRIMARY KEY,
    tarife_id BIGINT NOT NULL REFERENCES tarife (id),
    alt_limit_m3 NUMERIC(14, 3) NOT NULL CHECK (alt_limit_m3 >= 0),
    ust_limit_m3 NUMERIC(14, 3),
    birim_fiyat NUMERIC(12, 4) NOT NULL CHECK (birim_fiyat >= 0),
    CONSTRAINT ck_tarife_kademe_limit CHECK (
        ust_limit_m3 IS NULL OR ust_limit_m3 > alt_limit_m3
    ),
    CONSTRAINT uq_tarife_kademe_alt_limit UNIQUE (tarife_id, alt_limit_m3)
);

CREATE TABLE fatura (
    id BIGSERIAL PRIMARY KEY,
    abone_id BIGINT NOT NULL REFERENCES abone (id),
    sayac_id BIGINT NOT NULL REFERENCES sayac (id),
    tarife_id BIGINT NOT NULL REFERENCES tarife (id),
    donem_baslangic DATE NOT NULL,
    donem_bitis DATE NOT NULL,
    tuketim_m3 NUMERIC(14, 3) NOT NULL CHECK (tuketim_m3 >= 0),
    tutar NUMERIC(12, 2) NOT NULL CHECK (tutar >= 0),
    son_odeme_tarihi DATE NOT NULL,
    durum VARCHAR(20) NOT NULL CHECK (durum IN ('BEKLIYOR', 'ODENDI', 'GECIKMIS')),
    CONSTRAINT ck_fatura_donem CHECK (donem_bitis >= donem_baslangic)
);

CREATE TABLE odeme (
    id BIGSERIAL PRIMARY KEY,
    fatura_id BIGINT NOT NULL REFERENCES fatura (id),
    tutar NUMERIC(12, 2) NOT NULL CHECK (tutar > 0),
    odeme_zamani TIMESTAMPTZ NOT NULL,
    yontem VARCHAR(20) NOT NULL CHECK (yontem IN ('SIMULASYON', 'KART', 'HAVALE')),
    referans_no VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE ariza (
    id BIGSERIAL PRIMARY KEY,
    abone_id BIGINT NOT NULL REFERENCES abone (id),
    atanan_personel_id BIGINT REFERENCES kullanici (id),
    baslik VARCHAR(255) NOT NULL,
    aciklama TEXT NOT NULL,
    kategori VARCHAR(30) NOT NULL CHECK (
        kategori IN ('KESINTI', 'KACAK', 'DUSUK_BASINC', 'SAYAC', 'DIGER')
    ),
    durum VARCHAR(20) NOT NULL CHECK (durum IN ('ACIK', 'ATANDI', 'COZULDU')),
    olusturma_zamani TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    cozum_zamani TIMESTAMPTZ
);

CREATE TABLE duyuru (
    id BIGSERIAL PRIMARY KEY,
    yayinlayan_id BIGINT NOT NULL REFERENCES kullanici (id),
    baslik VARCHAR(255) NOT NULL,
    icerik TEXT NOT NULL,
    tur VARCHAR(20) NOT NULL CHECK (tur IN ('KESINTI', 'BAKIM', 'GENEL')),
    baslangic_zamani TIMESTAMPTZ NOT NULL,
    bitis_zamani TIMESTAMPTZ,
    yayinda BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE INDEX idx_sayac_abone_id ON sayac (abone_id);
CREATE INDEX idx_abone_kullanici_id ON abone (kullanici_id);
CREATE INDEX idx_okuma_sayac_zamani ON okuma (sayac_id, okuma_zamani DESC);
CREATE INDEX idx_okuma_okuyan_personel_id ON okuma (okuyan_personel_id);
CREATE INDEX idx_tarife_abone_tipi_gecerlilik ON tarife (abone_tipi, gecerlilik_baslangic);
CREATE INDEX idx_tarife_kademe_tarife_id ON tarife_kademe (tarife_id);
CREATE INDEX idx_fatura_abone_id_durum ON fatura (abone_id, durum);
CREATE INDEX idx_fatura_sayac_id ON fatura (sayac_id);
CREATE INDEX idx_fatura_tarife_id ON fatura (tarife_id);
CREATE INDEX idx_odeme_fatura_id ON odeme (fatura_id);
CREATE INDEX idx_ariza_abone_id_durum ON ariza (abone_id, durum);
CREATE INDEX idx_ariza_atanan_personel_id ON ariza (atanan_personel_id);
CREATE INDEX idx_duyuru_yayinlayan_baslangic ON duyuru (yayinlayan_id, baslangic_zamani);
