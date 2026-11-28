package com.goski.api.service;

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
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AboneRepository aboneRepository;
    private final KullaniciRepository kullaniciRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (kullaniciRepository.existsByEmail(email)) {
            throw new ConflictException("Bu e-posta adresi zaten kayıtlı.");
        }

        Kullanici kullanici = Kullanici.builder()
                .email(email)
                .sifreHash(passwordEncoder.encode(request.sifre()))
                .rol(Rol.ABONE)
                .aktif(true)
                .olusturmaTarihi(OffsetDateTime.now())
                .build();
        Kullanici savedKullanici = kullaniciRepository.save(kullanici);
        return createAuthResponse(savedKullanici);
    }

    public AuthResponse login(LoginRequest request) {
        String giris = request.email().trim();
        String email = giris.contains("@")
                ? normalizeEmail(giris)
                : aboneRepository.findByAboneNoIgnoreCase(giris)
                        .map(Abone::getKullanici)
                        .map(Kullanici::getEmail)
                        .map(this::normalizeEmail)
                        .orElseThrow(() -> new BadCredentialsException("Bad credentials"));
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.sifre())
        );
        Kullanici kullanici = kullaniciRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı."));
        return createAuthResponse(kullanici);
    }

    public UserInfoResponse getCurrentUser(String email) {
        Kullanici kullanici = kullaniciRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı."));
        return new UserInfoResponse(
                kullanici.getId(),
                kullanici.getEmail(),
                kullanici.getRol(),
                kullanici.getAktif(),
                kullanici.getOlusturmaTarihi()
        );
    }

    private AuthResponse createAuthResponse(Kullanici kullanici) {
        return new AuthResponse(
                jwtService.generateToken(kullanici),
                "Bearer",
                kullanici.getId(),
                kullanici.getEmail(),
                kullanici.getRol()
        );
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
