package com.goski.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.goski.api.dto.request.LoginRequest;
import com.goski.api.dto.request.RegisterRequest;
import com.goski.api.dto.response.AuthResponse;
import com.goski.api.dto.response.UserInfoResponse;
import com.goski.api.entity.Abone;
import com.goski.api.entity.Kullanici;
import com.goski.api.entity.enums.Rol;
import com.goski.api.exception.ConflictException;
import com.goski.api.exception.ResourceNotFoundException;
import com.goski.api.repository.AboneRepository;
import com.goski.api.repository.KullaniciRepository;
import com.goski.api.security.JwtService;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AboneRepository aboneRepository;

    @Mock
    private KullaniciRepository kullaniciRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    void registerNormalizesEmailEncodesPasswordAndAssignsAboneRole() {
        when(kullaniciRepository.existsByEmail("abone@example.com")).thenReturn(false);
        when(passwordEncoder.encode("guclu-sifre")).thenReturn("encoded-password");
        when(kullaniciRepository.save(any(Kullanici.class))).thenAnswer(invocation -> {
            Kullanici kullanici = invocation.getArgument(0);
            kullanici.setId(42L);
            return kullanici;
        });
        when(jwtService.generateToken(any(Kullanici.class))).thenReturn("jwt-token");

        AuthResponse response = authService.register(
                new RegisterRequest("  Abone@Example.COM  ", "guclu-sifre")
        );

        ArgumentCaptor<Kullanici> captor = ArgumentCaptor.forClass(Kullanici.class);
        verify(kullaniciRepository).save(captor.capture());
        Kullanici savedKullanici = captor.getValue();
        assertEquals("abone@example.com", savedKullanici.getEmail());
        assertEquals("encoded-password", savedKullanici.getSifreHash());
        assertEquals(Rol.ABONE, savedKullanici.getRol());
        assertEquals("Bearer", response.tokenType());
        assertEquals("jwt-token", response.token());
        assertEquals(42L, response.userId());
        assertEquals("abone@example.com", response.email());
        assertEquals(Rol.ABONE, response.rol());
        verify(passwordEncoder).encode("guclu-sifre");
    }

    @Test
    void registerThrowsConflictAndDoesNotSaveWhenEmailExists() {
        when(kullaniciRepository.existsByEmail("abone@example.com")).thenReturn(true);

        assertThrows(
                ConflictException.class,
                () -> authService.register(new RegisterRequest("Abone@Example.com", "guclu-sifre"))
        );

        verify(kullaniciRepository, never()).save(any(Kullanici.class));
    }

    @Test
    void loginAuthenticatesAndReturnsTokenResponse() {
        Kullanici kullanici = kullanici();
        when(kullaniciRepository.findByEmail("abone@example.com")).thenReturn(Optional.of(kullanici));
        when(jwtService.generateToken(kullanici)).thenReturn("jwt-token");

        AuthResponse response = authService.login(
                new LoginRequest("Abone@Example.com", "guclu-sifre")
        );

        verify(authenticationManager).authenticate(
                new UsernamePasswordAuthenticationToken("abone@example.com", "guclu-sifre")
        );
        assertEquals("jwt-token", response.token());
        assertEquals(42L, response.userId());
        assertEquals("abone@example.com", response.email());
    }

    @Test
    void loginAuthenticatesWithCaseInsensitiveAboneNoAndReturnsToken() {
        Kullanici kullanici = kullanici();
        Abone abone = Abone.builder()
                .aboneNo("ABN-1001")
                .kullanici(kullanici)
                .build();
        when(aboneRepository.findByAboneNoIgnoreCase("aBn-1001")).thenReturn(Optional.of(abone));
        when(kullaniciRepository.findByEmail("abone@example.com")).thenReturn(Optional.of(kullanici));
        when(jwtService.generateToken(kullanici)).thenReturn("jwt-token");

        AuthResponse response = authService.login(
                new LoginRequest("  aBn-1001  ", "guclu-sifre")
        );

        verify(authenticationManager).authenticate(
                new UsernamePasswordAuthenticationToken("abone@example.com", "guclu-sifre")
        );
        assertEquals("jwt-token", response.token());
        assertEquals("abone@example.com", response.email());
    }

    @Test
    void loginThrowsBadCredentialsWhenAboneNoDoesNotExist() {
        when(aboneRepository.findByAboneNoIgnoreCase("ABN-9999")).thenReturn(Optional.empty());

        assertThrows(
                BadCredentialsException.class,
                () -> authService.login(new LoginRequest(" ABN-9999 ", "guclu-sifre"))
        );

        verify(authenticationManager, never()).authenticate(any());
        verify(kullaniciRepository, never()).findByEmail(any());
    }

    @Test
    void getCurrentUserReturnsUserInfoWhenUserExists() {
        Kullanici kullanici = kullanici();
        when(kullaniciRepository.findByEmail("abone@example.com")).thenReturn(Optional.of(kullanici));

        UserInfoResponse response = authService.getCurrentUser("abone@example.com");

        assertEquals(42L, response.id());
        assertEquals("abone@example.com", response.email());
        assertEquals(Rol.ABONE, response.rol());
        assertEquals(true, response.aktif());
        assertEquals(kullanici.getOlusturmaTarihi(), response.olusturmaTarihi());
    }

    @Test
    void getCurrentUserThrowsWhenUserDoesNotExist() {
        when(kullaniciRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> authService.getCurrentUser("missing@example.com")
        );
    }

    private Kullanici kullanici() {
        return Kullanici.builder()
                .id(42L)
                .email("abone@example.com")
                .sifreHash("encoded-password")
                .rol(Rol.ABONE)
                .aktif(true)
                .olusturmaTarihi(OffsetDateTime.parse("2026-01-15T10:00:00Z"))
                .build();
    }
}
