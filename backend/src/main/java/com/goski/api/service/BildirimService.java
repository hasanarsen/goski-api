package com.goski.api.service;

import com.goski.api.dto.request.BildirimCreateRequest;
import com.goski.api.dto.response.BildirimResponse;
import com.goski.api.dto.response.OkunmamisBildirimSayisiResponse;
import com.goski.api.entity.Bildirim;
import com.goski.api.entity.FcmToken;
import com.goski.api.entity.Kullanici;
import com.goski.api.entity.enums.BildirimTuru;
import com.goski.api.exception.ResourceNotFoundException;
import com.goski.api.repository.BildirimRepository;
import com.goski.api.repository.FcmTokenRepository;
import com.goski.api.repository.KullaniciRepository;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class BildirimService {

    private final BildirimRepository bildirimRepository;
    private final FcmTokenRepository fcmTokenRepository;
    private final KullaniciRepository kullaniciRepository;
    private final FirebasePushService firebasePushService;
    private final EmailBildirimService emailBildirimService;

    @Transactional
    public List<BildirimResponse> bildirimGonder(BildirimCreateRequest request) {
        if (request.kullaniciId() != null) {
            Kullanici kullanici = kullaniciRepository.findById(request.kullaniciId())
                    .orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı."));
            Bildirim bildirim = bildirimRepository.save(
                    createBildirim(kullanici, request.baslik(), request.mesaj(), request.tur())
            );
            emailBildirimService.epostaGonder(
                    kullanici.getEmail(), request.baslik(), request.mesaj(), request.tur()
            );
            firebasePushService.kullaniciyaPushGonder(kullanici.getId(), request.baslik(), request.mesaj());
            return List.of(toResponse(bildirim));
        }

        List<Kullanici> kullanicilar = kullaniciRepository.findByAktifTrue();
        List<Bildirim> bildirimler = kullanicilar.stream()
                .map(kullanici -> createBildirim(
                        kullanici,
                        request.baslik(),
                        request.mesaj(),
                        request.tur()
                ))
                .toList();
        List<BildirimResponse> responses = bildirimRepository.saveAll(bildirimler).stream()
                .map(this::toResponse)
                .toList();
        emailBildirimService.cokluEpostaGonder(
                kullanicilar.stream().map(Kullanici::getEmail).toList(),
                request.baslik(),
                request.mesaj(),
                request.tur()
        );
        firebasePushService.cokluPushGonder(
                kullanicilar.stream().map(Kullanici::getId).toList(),
                request.baslik(),
                request.mesaj()
        );
        log.info("Aktif kullanıcılara toplu bildirim gönderildi. adet={}, tur={}", responses.size(), request.tur());
        return responses;
    }

    @Transactional
    public void kullaniciyaBildirimOlustur(
            Kullanici kullanici,
            String baslik,
            String mesaj,
            BildirimTuru tur
    ) {
        Bildirim bildirim = bildirimRepository.save(createBildirim(kullanici, baslik, mesaj, tur));
        emailBildirimService.epostaGonder(kullanici.getEmail(), baslik, mesaj, tur);
        firebasePushService.kullaniciyaPushGonder(kullanici.getId(), baslik, mesaj);
        log.info("Bildirim oluşturuldu. bildirimId={}, kullaniciId={}, tur={}",
                bildirim.getId(), kullanici.getId(), tur);
    }

    @Transactional
    public void fcmTokenKaydet(String email, String token) {
        Kullanici kullanici = findKullanici(email);
        FcmToken fcmToken = fcmTokenRepository.findByToken(token)
                .orElseGet(() -> FcmToken.builder()
                        .token(token)
                        .olusturmaZamani(OffsetDateTime.now())
                        .build());
        fcmToken.setKullanici(kullanici);
        fcmTokenRepository.save(fcmToken);
    }

    @Transactional(readOnly = true)
    public List<BildirimResponse> benimBildirimlerim(String email) {
        Kullanici kullanici = findKullanici(email);
        return bildirimRepository.findByKullaniciIdOrderByOlusturmaZamaniDesc(kullanici.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OkunmamisBildirimSayisiResponse okunmamisSayisi(String email) {
        Kullanici kullanici = findKullanici(email);
        return new OkunmamisBildirimSayisiResponse(
                bildirimRepository.countByKullaniciIdAndOkunduFalse(kullanici.getId())
        );
    }

    @Transactional
    public BildirimResponse okunduIsaretle(Long bildirimId, String email) {
        Kullanici kullanici = findKullanici(email);
        Bildirim bildirim = bildirimRepository.findById(bildirimId)
                .orElseThrow(() -> new ResourceNotFoundException("Bildirim bulunamadı."));
        if (!bildirim.getKullanici().getId().equals(kullanici.getId())) {
            throw new AccessDeniedException("Bu bildirime erişim yetkiniz yok.");
        }

        bildirim.setOkundu(true);
        bildirim.setOkunmaZamani(OffsetDateTime.now());
        return toResponse(bildirimRepository.save(bildirim));
    }

    @Transactional
    public void tumunuOkunduIsaretle(String email) {
        Kullanici kullanici = findKullanici(email);
        List<Bildirim> okunmamisBildirimler =
                bildirimRepository.findByKullaniciIdAndOkunduFalse(kullanici.getId());
        OffsetDateTime okunmaZamani = OffsetDateTime.now();
        okunmamisBildirimler.forEach(bildirim -> {
            bildirim.setOkundu(true);
            bildirim.setOkunmaZamani(okunmaZamani);
        });
        bildirimRepository.saveAll(okunmamisBildirimler);
        log.info("Kullanıcının okunmamış bildirimleri okundu olarak işaretlendi. kullaniciId={}, adet={}",
                kullanici.getId(), okunmamisBildirimler.size());
    }

    private Bildirim createBildirim(
            Kullanici kullanici,
            String baslik,
            String mesaj,
            BildirimTuru tur
    ) {
        return Bildirim.builder()
                .kullanici(kullanici)
                .baslik(baslik)
                .mesaj(mesaj)
                .tur(tur)
                .okundu(false)
                .olusturmaZamani(OffsetDateTime.now())
                .build();
    }

    private Kullanici findKullanici(String email) {
        return kullaniciRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı."));
    }

    private BildirimResponse toResponse(Bildirim bildirim) {
        return new BildirimResponse(
                bildirim.getId(),
                bildirim.getKullanici().getId(),
                bildirim.getBaslik(),
                bildirim.getMesaj(),
                bildirim.getTur(),
                bildirim.getOkundu(),
                bildirim.getOlusturmaZamani(),
                bildirim.getOkunmaZamani()
        );
    }
}
