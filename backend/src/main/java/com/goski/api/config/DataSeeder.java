package com.goski.api.config;

import com.goski.api.entity.Kullanici;
import com.goski.api.entity.enums.Rol;
import com.goski.api.repository.KullaniciRepository;
import java.time.OffsetDateTime;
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
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        seedUser("admin@goski.com", "Admin123!", Rol.ADMIN);
        seedUser("personel@goski.com", "Personel123!", Rol.PERSONEL);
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
}
