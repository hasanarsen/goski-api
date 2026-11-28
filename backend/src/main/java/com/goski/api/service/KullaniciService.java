package com.goski.api.service;

import com.goski.api.dto.request.KullaniciCreateRequest;
import com.goski.api.dto.request.KullaniciDurumUpdateRequest;
import com.goski.api.dto.request.KullaniciRolUpdateRequest;
import com.goski.api.dto.response.UserInfoResponse;
import com.goski.api.entity.Kullanici;
import com.goski.api.entity.enums.BildirimTuru;
import com.goski.api.entity.enums.Rol;
import com.goski.api.exception.BusinessException;
import com.goski.api.exception.ConflictException;
import com.goski.api.exception.ResourceNotFoundException;
import com.goski.api.repository.KullaniciRepository;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class KullaniciService {

    private final KullaniciRepository kullaniciRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailBildirimService emailBildirimService;

    public List<UserInfoResponse> getAktifKullanicilar(Rol rol) {
        List<Kullanici> kullanicilar = rol == null
                ? kullaniciRepository.findByAktifTrueOrderByEmailAsc()
                : kullaniciRepository.findByRolAndAktifTrueOrderByEmailAsc(rol);
        return kullanicilar.stream().map(this::toResponse).toList();
    }

    public List<UserInfoResponse> getKullanicilar(Rol rol, String q, boolean includeInactive) {
        List<Kullanici> kullanicilar;
        if (includeInactive) {
            kullanicilar = rol == null
                    ? kullaniciRepository.findAllByOrderByOlusturmaTarihiDesc()
                    : kullaniciRepository.findByRolOrderByOlusturmaTarihiDesc(rol);
        } else {
            kullanicilar = rol == null
                    ? kullaniciRepository.findByAktifTrueOrderByEmailAsc()
                    : kullaniciRepository.findByRolAndAktifTrueOrderByEmailAsc(rol);
        }

        String normalizedQuery = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        return kullanicilar.stream()
                .filter(kullanici -> normalizedQuery.isEmpty()
                        || kullanici.getEmail().toLowerCase(Locale.ROOT).contains(normalizedQuery))
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public UserInfoResponse create(KullaniciCreateRequest request) {
        String email = normalizeEmail(request.email());
        if (kullaniciRepository.existsByEmail(email)) {
            throw new ConflictException("Bu e-posta adresi zaten kayıtlı.");
        }

        Kullanici kullanici = Kullanici.builder()
                .email(email)
                .sifreHash(passwordEncoder.encode(request.sifre()))
                .rol(request.rol())
                .aktif(true)
                .olusturmaTarihi(OffsetDateTime.now())
                .build();
        Kullanici savedKullanici = kullaniciRepository.save(kullanici);

        if (request.rol() == Rol.PERSONEL || request.rol() == Rol.ADMIN) {
            try {
                emailBildirimService.epostaGonder(
                        email,
                        "GoSKİ Hesabınız Oluşturuldu",
                        "GoSKİ portalı için hesabınız oluşturulmuştur. Giriş yapmak için e-posta adresinizi kullanabilirsiniz.",
                        BildirimTuru.GENEL
                );
            } catch (RuntimeException exception) {
                log.warn("Yeni kullanıcı hesabı oluşturuldu ancak bilgilendirme e-postası başlatılamadı. email={}",
                        email, exception);
            }
        }

        return toResponse(savedKullanici);
    }

    @Transactional
    public UserInfoResponse updateDurum(
            Long id,
            KullaniciDurumUpdateRequest request,
            String actingAdminEmail
    ) {
        Kullanici kullanici = findKullanici(id);
        if (!request.aktif() && kullanici.getEmail().equalsIgnoreCase(actingAdminEmail)) {
            throw new BusinessException("Kendi hesabınızı pasife alamazsınız.");
        }
        kullanici.setAktif(request.aktif());
        return toResponse(kullaniciRepository.save(kullanici));
    }

    @Transactional
    public UserInfoResponse updateRol(
            Long id,
            KullaniciRolUpdateRequest request,
            String actingAdminEmail
    ) {
        Kullanici kullanici = findKullanici(id);
        if (kullanici.getEmail().equalsIgnoreCase(actingAdminEmail)) {
            throw new BusinessException("Kendi rolünüzü değiştiremezsiniz.");
        }
        kullanici.setRol(request.rol());
        return toResponse(kullaniciRepository.save(kullanici));
    }

    private Kullanici findKullanici(Long id) {
        return kullaniciRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı."));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private UserInfoResponse toResponse(Kullanici kullanici) {
        return new UserInfoResponse(
                kullanici.getId(),
                kullanici.getEmail(),
                kullanici.getRol(),
                kullanici.getAktif(),
                kullanici.getOlusturmaTarihi()
        );
    }
}
