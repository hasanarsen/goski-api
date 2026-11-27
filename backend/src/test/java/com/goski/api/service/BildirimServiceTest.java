package com.goski.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.goski.api.dto.request.BildirimCreateRequest;
import com.goski.api.dto.response.BildirimResponse;
import com.goski.api.entity.Bildirim;
import com.goski.api.entity.FcmToken;
import com.goski.api.entity.Kullanici;
import com.goski.api.entity.enums.BildirimTuru;
import com.goski.api.entity.enums.Rol;
import com.goski.api.repository.BildirimRepository;
import com.goski.api.repository.FcmTokenRepository;
import com.goski.api.repository.KullaniciRepository;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class BildirimServiceTest {

    @Mock
    private BildirimRepository bildirimRepository;

    @Mock
    private KullaniciRepository kullaniciRepository;

    @Mock
    private FcmTokenRepository fcmTokenRepository;

    @Mock
    private FirebasePushService firebasePushService;

    @Mock
    private EmailBildirimService emailBildirimService;

    @InjectMocks
    private BildirimService bildirimService;

    @Test
    void bildirimGonderTekKullaniciyaBildirimOlusturur() {
        Kullanici kullanici = kullanici(1L, "abone@example.com", true);
        when(kullaniciRepository.findById(1L)).thenReturn(Optional.of(kullanici));
        when(bildirimRepository.save(any(Bildirim.class))).thenAnswer(invocation -> {
            Bildirim bildirim = invocation.getArgument(0);
            bildirim.setId(11L);
            return bildirim;
        });

        List<BildirimResponse> responses = bildirimService.bildirimGonder(
                new BildirimCreateRequest(1L, "Başlık", "Mesaj", BildirimTuru.GENEL)
        );

        assertEquals(1, responses.size());
        assertEquals(11L, responses.get(0).id());
        assertEquals(1L, responses.get(0).kullaniciId());
        assertEquals(BildirimTuru.GENEL, responses.get(0).tur());
        assertFalse(responses.get(0).okundu());
        assertNotNull(responses.get(0).olusturmaZamani());
        verify(emailBildirimService).epostaGonder(
                "abone@example.com", "Başlık", "Mesaj", BildirimTuru.GENEL
        );
        verify(firebasePushService).kullaniciyaPushGonder(1L, "Başlık", "Mesaj");
    }

    @Test
    void bildirimGonderKullaniciBelirtilmedigindeAktifKullanicilaraTopluGonderir() {
        List<Kullanici> kullanicilar = List.of(
                kullanici(1L, "bir@example.com", true),
                kullanici(2L, "iki@example.com", true)
        );
        when(kullaniciRepository.findByAktifTrue()).thenReturn(kullanicilar);
        when(bildirimRepository.saveAll(any(Iterable.class))).thenAnswer(invocation -> {
            Iterable<Bildirim> kaydedilecekBildirimler = invocation.getArgument(0);
            List<Bildirim> kaydedilenBildirimler = new ArrayList<>();
            kaydedilecekBildirimler.forEach(bildirim -> {
                bildirim.setId((long) kaydedilenBildirimler.size() + 1);
                kaydedilenBildirimler.add(bildirim);
            });
            return kaydedilenBildirimler;
        });

        List<BildirimResponse> responses = bildirimService.bildirimGonder(
                new BildirimCreateRequest(null, "Duyuru", "Genel mesaj", BildirimTuru.DUYURU)
        );

        assertEquals(2, responses.size());
        assertEquals(List.of(1L, 2L), responses.stream().map(BildirimResponse::kullaniciId).toList());
        verify(emailBildirimService).cokluEpostaGonder(
                List.of("bir@example.com", "iki@example.com"),
                "Duyuru",
                "Genel mesaj",
                BildirimTuru.DUYURU
        );
        ArgumentCaptor<Iterable<Bildirim>> captor = ArgumentCaptor.forClass(Iterable.class);
        verify(bildirimRepository).saveAll(captor.capture());
        assertEquals(2L, captor.getValue().spliterator().getExactSizeIfKnown());
        verify(firebasePushService).cokluPushGonder(List.of(1L, 2L), "Duyuru", "Genel mesaj");
    }

    @Test
    void fcmTokenKaydetVarOlanTokeninSahibiniGunceller() {
        Kullanici yeniSahip = kullanici(1L, "bir@example.com", true);
        FcmToken token = FcmToken.builder()
                .id(4L)
                .kullanici(kullanici(2L, "iki@example.com", true))
                .token("fcm-token")
                .olusturmaZamani(OffsetDateTime.now())
                .build();
        when(kullaniciRepository.findByEmail(yeniSahip.getEmail())).thenReturn(Optional.of(yeniSahip));
        when(fcmTokenRepository.findByToken("fcm-token")).thenReturn(Optional.of(token));
        when(fcmTokenRepository.save(token)).thenReturn(token);

        bildirimService.fcmTokenKaydet(yeniSahip.getEmail(), "fcm-token");

        assertEquals(yeniSahip.getId(), token.getKullanici().getId());
        verify(fcmTokenRepository).save(token);
    }

    @Test
    void fcmTokenKaydetYeniTokenOlusturur() {
        Kullanici kullanici = kullanici(1L, "bir@example.com", true);
        when(kullaniciRepository.findByEmail(kullanici.getEmail())).thenReturn(Optional.of(kullanici));
        when(fcmTokenRepository.findByToken("yeni-fcm-token")).thenReturn(Optional.empty());
        when(fcmTokenRepository.save(any(FcmToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        bildirimService.fcmTokenKaydet(kullanici.getEmail(), "yeni-fcm-token");

        ArgumentCaptor<FcmToken> tokenCaptor = ArgumentCaptor.forClass(FcmToken.class);
        verify(fcmTokenRepository).save(tokenCaptor.capture());
        assertEquals("yeni-fcm-token", tokenCaptor.getValue().getToken());
        assertEquals(kullanici.getId(), tokenCaptor.getValue().getKullanici().getId());
        assertNotNull(tokenCaptor.getValue().getOlusturmaZamani());
    }

    @Test
    void okunduIsaretleBaskaKullaniciBildirimindeIdorEngeller() {
        Kullanici girisYapan = kullanici(1L, "bir@example.com", true);
        Bildirim baskasininBildirimi = bildirim(9L, kullanici(2L, "iki@example.com", true));
        when(kullaniciRepository.findByEmail(girisYapan.getEmail())).thenReturn(Optional.of(girisYapan));
        when(bildirimRepository.findById(9L)).thenReturn(Optional.of(baskasininBildirimi));

        assertThrows(
                AccessDeniedException.class,
                () -> bildirimService.okunduIsaretle(9L, girisYapan.getEmail())
        );
    }

    @Test
    void okunduIsaretleKendiBildirimindeOkunduVeZamanAlanlariniDoldurur() {
        Kullanici kullanici = kullanici(1L, "bir@example.com", true);
        Bildirim bildirim = bildirim(9L, kullanici);
        when(kullaniciRepository.findByEmail(kullanici.getEmail())).thenReturn(Optional.of(kullanici));
        when(bildirimRepository.findById(9L)).thenReturn(Optional.of(bildirim));
        when(bildirimRepository.save(bildirim)).thenReturn(bildirim);

        BildirimResponse response = bildirimService.okunduIsaretle(9L, kullanici.getEmail());

        assertEquals(true, bildirim.getOkundu());
        assertNotNull(bildirim.getOkunmaZamani());
        assertEquals(true, response.okundu());
        assertEquals(bildirim.getOkunmaZamani(), response.okunmaZamani());
    }

    private Kullanici kullanici(Long id, String email, boolean aktif) {
        return Kullanici.builder()
                .id(id)
                .email(email)
                .rol(Rol.ABONE)
                .aktif(aktif)
                .build();
    }

    private Bildirim bildirim(Long id, Kullanici kullanici) {
        return Bildirim.builder()
                .id(id)
                .kullanici(kullanici)
                .baslik("Başlık")
                .mesaj("Mesaj")
                .tur(BildirimTuru.GENEL)
                .okundu(false)
                .olusturmaZamani(OffsetDateTime.now())
                .build();
    }
}
