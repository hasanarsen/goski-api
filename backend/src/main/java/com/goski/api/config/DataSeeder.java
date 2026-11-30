package com.goski.api.config;

import com.goski.api.entity.Abone;
import com.goski.api.entity.Kullanici;
import com.goski.api.entity.Okuma;
import com.goski.api.entity.Sayac;
import com.goski.api.entity.Tarife;
import com.goski.api.entity.TarifeKademe;
import com.goski.api.entity.enums.AboneDurum;
import com.goski.api.entity.enums.AboneTipi;
import com.goski.api.entity.enums.OkumaKaynak;
import com.goski.api.entity.enums.Rol;
import com.goski.api.entity.enums.SayacDurum;
import com.goski.api.repository.AboneRepository;
import com.goski.api.repository.KullaniciRepository;
import com.goski.api.repository.OkumaRepository;
import com.goski.api.repository.SayacRepository;
import com.goski.api.repository.TarifeKademeRepository;
import com.goski.api.repository.TarifeRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Profile("!test")
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final KullaniciRepository kullaniciRepository;
    private final AboneRepository aboneRepository;
    private final SayacRepository sayacRepository;
    private final OkumaRepository okumaRepository;
    private final TarifeRepository tarifeRepository;
    private final TarifeKademeRepository tarifeKademeRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        seedUser("admin@goski.com", "Admin123!", Rol.ADMIN);
        seedUser("personel@goski.com", "Personel123!", Rol.PERSONEL);
        if (aboneRepository.count() == 0) {
            seedAboneler();
        }
        if (tarifeRepository.count() == 0) {
            seedTarifeler();
        }
    }

    private void seedUser(String email, String password, Rol rol) {
        if (kullaniciRepository.existsByEmail(email)) {
            return;
        }

        Kullanici kullanici = Kullanici.builder()
                .email(email)
                .sifreHash(passwordEncoder.encode(password))
                .rol(rol)
                .aktif(true)
                .olusturmaTarihi(OffsetDateTime.now())
                .build();
        kullaniciRepository.save(kullanici);
    }

    private void seedAboneler() {
        Kullanici personel = kullaniciRepository.findByEmail("personel@goski.com")
                .orElseThrow(() -> new IllegalStateException("Seed personeli bulunamadı"));

        seedAbone(
                personel,
                "ahmet@goski.com",
                "ABN-1001",
                "Ahmet Yılmaz",
                "11111111110",
                "0532 100 00 01",
                AboneTipi.KONUT,
                "SYC-1001",
                "Selçuklu / Konya - Daire 4",
                List.of("100.000", "112.500", "126.000", "141.250"));
        seedAbone(
                personel,
                "zeynep@goski.com",
                "ABN-1002",
                "Zeynep Kaya",
                "22222222220",
                "0532 100 00 02",
                AboneTipi.TICARI,
                "SYC-1002",
                "Meram / Konya - İşyeri No: 12",
                List.of("250.000", "285.000", "322.500", "365.000"));
        seedAbone(
                personel,
                "sanayi@goski.com",
                "ABN-1003",
                "Anadolu Gıda Ltd. Şti.",
                "33333333330",
                "0532 100 00 03",
                AboneTipi.SANAYI,
                "SYC-1003",
                "Organize Sanayi Bölgesi - 3. Cadde",
                List.of("1000.000", "1120.000", "1255.000", "1390.000"));
    }

    private void seedAbone(
            Kullanici personel,
            String email,
            String aboneNo,
            String adSoyad,
            String tcNo,
            String telefon,
            AboneTipi aboneTipi,
            String seriNo,
            String konum,
            List<String> degerlerM3) {
        seedUser(email, "Abone123!", Rol.ABONE);
        Kullanici kullanici = kullaniciRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("Seed abone kullanıcısı bulunamadı: " + email));
        Abone abone = aboneRepository.save(Abone.builder()
                .kullanici(kullanici)
                .aboneNo(aboneNo)
                .adSoyad(adSoyad)
                .tcNo(tcNo)
                .telefon(telefon)
                .adres(konum)
                .aboneTipi(aboneTipi)
                .durum(AboneDurum.AKTIF)
                .build());
        Sayac sayac = sayacRepository.save(Sayac.builder()
                .abone(abone)
                .seriNo(seriNo)
                .konum(konum)
                .kurulumTarihi(LocalDate.now().minusMonths(6))
                .durum(SayacDurum.AKTIF)
                .kacakSuphesi(false)
                .build());

        ZoneId zone = ZoneId.of("Europe/Istanbul");
        List<Integer> gunFarklari = List.of(90, 60, 30, 2);
        List<Okuma> okumalar = IntStream.range(0, degerlerM3.size())
                .mapToObj(index -> Okuma.builder()
                        .sayac(sayac)
                        .degerM3(new BigDecimal(degerlerM3.get(index)))
                        .okumaZamani(LocalDate.now(zone)
                                .minusDays(gunFarklari.get(index))
                                .atTime(10, 0)
                                .atZone(zone)
                                .toOffsetDateTime())
                        .kaynak(OkumaKaynak.MANUEL)
                        .okuyanPersonel(personel)
                        .build())
                .toList();
        okumaRepository.saveAll(okumalar);
    }

    private void seedTarifeler() {
        seedTarife("Konut Tarifesi", AboneTipi.KONUT, "25.00",
                List.of("15.00", "25.00", "40.00"));
        seedTarife("Ticari Tarife", AboneTipi.TICARI, "50.00",
                List.of("25.00", "40.00", "60.00"));
        seedTarife("Sanayi Tarifesi", AboneTipi.SANAYI, "100.00",
                List.of("35.00", "55.00", "80.00"));
    }

    private void seedTarife(String ad, AboneTipi aboneTipi, String sabitBedel, List<String> fiyatlar) {
        Tarife tarife = tarifeRepository.save(Tarife.builder()
                .ad(ad)
                .aboneTipi(aboneTipi)
                .gecerlilikBaslangic(LocalDate.now().withDayOfYear(1))
                .sabitBedel(new BigDecimal(sabitBedel))
                .build());

        List<TarifeKademe> kademeler = List.of(
                createKademe(tarife, "0", "10", fiyatlar.get(0)),
                createKademe(tarife, "10", "20", fiyatlar.get(1)),
                createKademe(tarife, "20", null, fiyatlar.get(2))
        );
        tarifeKademeRepository.saveAll(kademeler);
    }

    private TarifeKademe createKademe(Tarife tarife, String altLimitM3, String ustLimitM3, String birimFiyat) {
        return TarifeKademe.builder()
                .tarife(tarife)
                .altLimitM3(new BigDecimal(altLimitM3))
                .ustLimitM3(ustLimitM3 == null ? null : new BigDecimal(ustLimitM3))
                .birimFiyat(new BigDecimal(birimFiyat))
                .build();
    }
}
