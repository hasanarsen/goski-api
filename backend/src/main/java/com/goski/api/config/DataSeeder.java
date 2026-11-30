package com.goski.api.config;

import com.goski.api.entity.Kullanici;
import com.goski.api.entity.Tarife;
import com.goski.api.entity.TarifeKademe;
import com.goski.api.entity.enums.AboneTipi;
import com.goski.api.entity.enums.Rol;
import com.goski.api.repository.KullaniciRepository;
import com.goski.api.repository.TarifeKademeRepository;
import com.goski.api.repository.TarifeRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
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
    private final TarifeRepository tarifeRepository;
    private final TarifeKademeRepository tarifeKademeRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        seedUser("admin@goski.com", "Admin123!", Rol.ADMIN);
        seedUser("personel@goski.com", "Personel123!", Rol.PERSONEL);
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
