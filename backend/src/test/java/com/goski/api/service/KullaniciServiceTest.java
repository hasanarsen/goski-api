package com.goski.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.goski.api.dto.request.KullaniciCreateRequest;
import com.goski.api.dto.request.KullaniciDurumUpdateRequest;
import com.goski.api.dto.request.KullaniciRolUpdateRequest;
import com.goski.api.dto.response.UserInfoResponse;
import com.goski.api.entity.Kullanici;
import com.goski.api.entity.enums.Rol;
import com.goski.api.exception.BusinessException;
import com.goski.api.exception.ConflictException;
import com.goski.api.repository.KullaniciRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class KullaniciServiceTest {

    @Mock
    private KullaniciRepository kullaniciRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private EmailBildirimService emailBildirimService;

    @InjectMocks
    private KullaniciService kullaniciService;

    @Test
    void createSavesPersonnelWithNormalizedEmailAndEncodedPassword() {
        when(kullaniciRepository.existsByEmail("personel@example.com")).thenReturn(false);
        when(passwordEncoder.encode("gecici-sifre")).thenReturn("encoded-password");
        when(kullaniciRepository.save(any(Kullanici.class))).thenAnswer(invocation -> {
            Kullanici kullanici = invocation.getArgument(0);
            kullanici.setId(8L);
            return kullanici;
        });

        UserInfoResponse response = kullaniciService.create(
                new KullaniciCreateRequest(" Personel@Example.com ", "gecici-sifre", Rol.PERSONEL)
        );

        ArgumentCaptor<Kullanici> captor = ArgumentCaptor.forClass(Kullanici.class);
        verify(kullaniciRepository).save(captor.capture());
        assertEquals("personel@example.com", captor.getValue().getEmail());
        assertEquals("encoded-password", captor.getValue().getSifreHash());
        assertEquals(Rol.PERSONEL, captor.getValue().getRol());
        assertEquals(true, captor.getValue().getAktif());
        assertEquals("personel@example.com", response.email());
        assertEquals(Rol.PERSONEL, response.rol());
        verify(passwordEncoder).encode("gecici-sifre");
        verify(emailBildirimService).epostaGonder(
                "personel@example.com",
                "GoSKİ Hesabınız Oluşturuldu",
                "GoSKİ portalı için hesabınız oluşturulmuştur. Giriş yapmak için e-posta adresinizi kullanabilirsiniz.",
                com.goski.api.entity.enums.BildirimTuru.GENEL
        );
    }

    @Test
    void createThrowsConflictForExistingEmail() {
        when(kullaniciRepository.existsByEmail("personel@example.com")).thenReturn(true);

        assertThrows(
                ConflictException.class,
                () -> kullaniciService.create(
                        new KullaniciCreateRequest("personel@example.com", "gecici-sifre", Rol.PERSONEL)
                )
        );

        verify(kullaniciRepository, never()).save(any(Kullanici.class));
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void updateDurumCanDeactivateAnotherUserButNotActingAdmin() {
        Kullanici personel = kullanici(2L, "personel@example.com", Rol.PERSONEL);
        when(kullaniciRepository.findById(2L)).thenReturn(Optional.of(personel));
        when(kullaniciRepository.save(personel)).thenReturn(personel);

        UserInfoResponse response = kullaniciService.updateDurum(
                2L,
                new KullaniciDurumUpdateRequest(false),
                "admin@example.com"
        );

        assertEquals(false, personel.getAktif());
        assertEquals(false, response.aktif());
        verify(kullaniciRepository).save(personel);

        Kullanici admin = kullanici(1L, "admin@example.com", Rol.ADMIN);
        when(kullaniciRepository.findById(1L)).thenReturn(Optional.of(admin));
        assertThrows(
                BusinessException.class,
                () -> kullaniciService.updateDurum(
                        1L,
                        new KullaniciDurumUpdateRequest(false),
                        "ADMIN@example.com"
                )
        );
        verify(kullaniciRepository, never()).save(admin);
    }

    @Test
    void updateRolThrowsWhenActingAdminChangesOwnRole() {
        Kullanici admin = kullanici(1L, "admin@example.com", Rol.ADMIN);
        when(kullaniciRepository.findById(1L)).thenReturn(Optional.of(admin));

        assertThrows(
                BusinessException.class,
                () -> kullaniciService.updateRol(
                        1L,
                        new KullaniciRolUpdateRequest(Rol.PERSONEL),
                        "admin@example.com"
                )
        );

        verify(kullaniciRepository, never()).save(admin);
    }

    private Kullanici kullanici(Long id, String email, Rol rol) {
        return Kullanici.builder()
                .id(id)
                .email(email)
                .sifreHash("encoded-password")
                .rol(rol)
                .aktif(true)
                .build();
    }
}
