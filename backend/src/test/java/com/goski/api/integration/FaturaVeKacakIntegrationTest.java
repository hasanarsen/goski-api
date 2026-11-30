package com.goski.api.integration;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goski.api.dto.request.OkumaCreateRequest;
import com.goski.api.dto.response.FaturaResponse;
import com.goski.api.entity.Abone;
import com.goski.api.entity.Bildirim;
import com.goski.api.entity.Fatura;
import com.goski.api.entity.Kullanici;
import com.goski.api.entity.Okuma;
import com.goski.api.entity.Sayac;
import com.goski.api.entity.Tarife;
import com.goski.api.entity.TarifeKademe;
import com.goski.api.entity.enums.AboneDurum;
import com.goski.api.entity.enums.AboneTipi;
import com.goski.api.entity.enums.BildirimTuru;
import com.goski.api.entity.enums.FaturaDurum;
import com.goski.api.entity.enums.OkumaKaynak;
import com.goski.api.entity.enums.Rol;
import com.goski.api.entity.enums.SayacDurum;
import com.goski.api.repository.AboneRepository;
import com.goski.api.repository.BildirimRepository;
import com.goski.api.repository.FaturaRepository;
import com.goski.api.repository.KullaniciRepository;
import com.goski.api.repository.OkumaRepository;
import com.goski.api.repository.SayacRepository;
import com.goski.api.repository.TarifeKademeRepository;
import com.goski.api.repository.TarifeRepository;
import com.goski.api.service.FaturaService;
import com.goski.api.service.OkumaService;
import com.goski.api.support.AbstractPostgresIntegrationTest;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class FaturaVeKacakIntegrationTest extends AbstractPostgresIntegrationTest {

    @Autowired
    private KullaniciRepository kullaniciRepository;

    @Autowired
    private AboneRepository aboneRepository;

    @Autowired
    private SayacRepository sayacRepository;

    @Autowired
    private OkumaRepository okumaRepository;

    @Autowired
    private TarifeRepository tarifeRepository;

    @Autowired
    private TarifeKademeRepository tarifeKademeRepository;

    @Autowired
    private FaturaRepository faturaRepository;

    @Autowired
    private BildirimRepository bildirimRepository;

    @Autowired
    private FaturaService faturaService;

    @Autowired
    private OkumaService okumaService;

    @Test
    void kademeliTarifeIleFaturaVeAboneBildirimiOlusturur() {
        Kullanici kullanici = kullaniciKaydet("fatura-abone", Rol.ABONE);
        Abone abone = aboneRepository.save(Abone.builder()
                .kullanici(kullanici)
                .aboneNo("INT-FATURA-001")
                .adSoyad("Test Abone")
                .tcNo("10000000001")
                .telefon("05000000001")
                .adres("Test adresi")
                .aboneTipi(AboneTipi.KONUT)
                .durum(AboneDurum.AKTIF)
                .build());
        Sayac sayac = sayacRepository.save(Sayac.builder()
                .abone(abone)
                .seriNo("INT-FATURA-SAYAC-001")
                .konum("Test konumu")
                .kurulumTarihi(LocalDate.now().minusYears(1))
                .durum(SayacDurum.AKTIF)
                .kacakSuphesi(false)
                .build());
        Tarife tarife = tarifeRepository.save(Tarife.builder()
                .ad("Entegrasyon konut tarifesi")
                .aboneTipi(AboneTipi.KONUT)
                .gecerlilikBaslangic(LocalDate.now().minusMonths(1))
                .sabitBedel(new BigDecimal("25.00"))
                .build());
        tarifeKademeRepository.saveAll(List.of(
                kademe(tarife, "0", "10", "15"),
                kademe(tarife, "10", "20", "25"),
                kademe(tarife, "20", null, "40")
        ));

        OffsetDateTime oncekiOkumaZamani = OffsetDateTime.now().minusMonths(1);
        OffsetDateTime sonOkumaZamani = OffsetDateTime.now();
        okumaRepository.saveAll(List.of(
                okuma(sayac, "100.000", oncekiOkumaZamani),
                okuma(sayac, "125.000", sonOkumaZamani)
        ));

        FaturaResponse response = faturaService.sayacIcinFaturaOlustur(sayac.getId());
        Fatura kaydedilenFatura = faturaRepository.findById(response.id()).orElseThrow();
        List<Bildirim> bildirimler = bildirimRepository.findByKullaniciIdOrderByOlusturmaZamaniDesc(
                kullanici.getId()
        );

        assertAll(
                () -> assertEquals(0, new BigDecimal("25.000").compareTo(kaydedilenFatura.getTuketimM3())),
                () -> assertEquals(0, new BigDecimal("625.00").compareTo(kaydedilenFatura.getTutar())),
                () -> assertEquals(FaturaDurum.BEKLIYOR, kaydedilenFatura.getDurum()),
                () -> assertTrue(bildirimler.stream().anyMatch(
                        bildirim -> bildirim.getTur() == BildirimTuru.FATURA
                ))
        );
    }

    @Test
    void ucAylikOrtalamaninUcKatiniAsanOkumadaKacakSuphesiVeBildirimiKaydeder() {
        Kullanici aboneKullanici = kullaniciKaydet("kacak-abone", Rol.ABONE);
        Kullanici personel = kullaniciKaydet("kacak-personel", Rol.PERSONEL);
        Abone abone = aboneRepository.save(Abone.builder()
                .kullanici(aboneKullanici)
                .aboneNo("INT-KACAK-001")
                .adSoyad("Kaçak Test Abonesi")
                .tcNo("10000000002")
                .telefon("05000000002")
                .adres("Kaçak test adresi")
                .aboneTipi(AboneTipi.KONUT)
                .durum(AboneDurum.AKTIF)
                .build());
        Sayac sayac = sayacRepository.save(Sayac.builder()
                .abone(abone)
                .seriNo("INT-KACAK-SAYAC-001")
                .konum("Test konumu")
                .kurulumTarihi(LocalDate.now().minusYears(1))
                .durum(SayacDurum.AKTIF)
                .kacakSuphesi(false)
                .build());

        OffsetDateTime ilkOkumaZamani = OffsetDateTime.now().minusMonths(3).plusDays(1);
        for (int ay = 0; ay < 3; ay++) {
            okumaRepository.save(okuma(
                    sayac,
                    BigDecimal.valueOf(100 + (ay * 10)).toPlainString(),
                    ilkOkumaZamani.plusMonths(ay)
            ));
        }

        OffsetDateTime yeniOkumaZamani = OffsetDateTime.now();
        okumaService.yeniOkumaEkle(
                new OkumaCreateRequest(
                        sayac.getId(),
                        new BigDecimal("155.000"),
                        yeniOkumaZamani,
                        OkumaKaynak.MANUEL
                ),
                personel.getEmail()
        );

        Sayac guncelSayac = sayacRepository.findById(sayac.getId()).orElseThrow();
        List<Bildirim> bildirimler = bildirimRepository.findByKullaniciIdOrderByOlusturmaZamaniDesc(
                aboneKullanici.getId()
        );

        assertAll(
                () -> assertTrue(guncelSayac.getKacakSuphesi()),
                () -> assertTrue(bildirimler.stream().anyMatch(
                        bildirim -> bildirim.getTur() == BildirimTuru.GENEL
                                && bildirim.getBaslik().contains("kaçak şüphesi")
                ))
        );
    }

    private Kullanici kullaniciKaydet(String emailPrefix, Rol rol) {
        return kullaniciRepository.save(Kullanici.builder()
                .email(emailPrefix + "@example.test")
                .sifreHash("integration-test-hash")
                .rol(rol)
                .aktif(true)
                .olusturmaTarihi(OffsetDateTime.now())
                .build());
    }

    private TarifeKademe kademe(Tarife tarife, String alt, String ust, String fiyat) {
        return TarifeKademe.builder()
                .tarife(tarife)
                .altLimitM3(new BigDecimal(alt))
                .ustLimitM3(ust == null ? null : new BigDecimal(ust))
                .birimFiyat(new BigDecimal(fiyat))
                .build();
    }

    private Okuma okuma(Sayac sayac, String deger, OffsetDateTime zaman) {
        return Okuma.builder()
                .sayac(sayac)
                .degerM3(new BigDecimal(deger))
                .okumaZamani(zaman)
                .kaynak(OkumaKaynak.SIMULATOR)
                .build();
    }
}
