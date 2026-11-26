package com.goski.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.goski.api.dto.request.DuyuruCreateRequest;
import com.goski.api.dto.response.DuyuruResponse;
import com.goski.api.entity.Duyuru;
import com.goski.api.entity.Kullanici;
import com.goski.api.entity.enums.DuyuruTuru;
import com.goski.api.exception.BusinessException;
import com.goski.api.repository.DuyuruRepository;
import com.goski.api.repository.KullaniciRepository;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DuyuruServiceTest {

    @Mock
    private DuyuruRepository duyuruRepository;

    @Mock
    private KullaniciRepository kullaniciRepository;

    @InjectMocks
    private DuyuruService duyuruService;

    @Test
    void duyuruOlusturBitisZamaniBaslangictanOnceyseReddeder() {
        OffsetDateTime baslangic = OffsetDateTime.parse("2026-03-02T10:00:00Z");
        DuyuruCreateRequest request = new DuyuruCreateRequest(
                "Planlı kesinti",
                "Su kesintisi bilgisi",
                DuyuruTuru.KESINTI,
                baslangic,
                baslangic.minusMinutes(1),
                true
        );

        assertThrows(
                BusinessException.class,
                () -> duyuruService.duyuruOlustur(request, "personel@example.com")
        );

        verify(kullaniciRepository, never()).findByEmail("personel@example.com");
        verify(duyuruRepository, never()).save(any(Duyuru.class));
    }

    @Test
    void duyuruOlusturKaydederVeResponseDoner() {
        Kullanici yayinlayan = Kullanici.builder()
                .id(7L)
                .email("personel@example.com")
                .build();
        OffsetDateTime baslangic = OffsetDateTime.parse("2026-03-02T10:00:00Z");
        OffsetDateTime bitis = baslangic.plusHours(2);
        DuyuruCreateRequest request = new DuyuruCreateRequest(
                "  Planlı kesinti  ",
                "  Şebeke çalışması  ",
                DuyuruTuru.KESINTI,
                baslangic,
                bitis,
                true
        );
        when(kullaniciRepository.findByEmail(yayinlayan.getEmail()))
                .thenReturn(Optional.of(yayinlayan));
        when(duyuruRepository.save(any(Duyuru.class))).thenAnswer(invocation -> {
            Duyuru duyuru = invocation.getArgument(0);
            duyuru.setId(12L);
            return duyuru;
        });

        DuyuruResponse response = duyuruService.duyuruOlustur(request, yayinlayan.getEmail());

        ArgumentCaptor<Duyuru> captor = ArgumentCaptor.forClass(Duyuru.class);
        verify(duyuruRepository).save(captor.capture());
        assertEquals(yayinlayan, captor.getValue().getYayinlayan());
        assertEquals("Planlı kesinti", captor.getValue().getBaslik());
        assertEquals("Şebeke çalışması", captor.getValue().getIcerik());
        assertEquals(12L, response.id());
        assertEquals("Planlı kesinti", response.baslik());
        assertEquals("Şebeke çalışması", response.icerik());
        assertEquals(DuyuruTuru.KESINTI, response.tur());
        assertEquals(baslangic, response.baslangicZamani());
        assertEquals(bitis, response.bitisZamani());
        assertEquals(true, response.yayinda());
        assertEquals(yayinlayan.getEmail(), response.yayinlayanEmail());
    }

    @Test
    void aktifDuyurulariGetirAktifKayitlariResponseOlarakDoner() {
        Kullanici yayinlayan = Kullanici.builder()
                .id(7L)
                .email("personel@example.com")
                .build();
        Duyuru duyuru = Duyuru.builder()
                .id(12L)
                .yayinlayan(yayinlayan)
                .baslik("Planlı kesinti")
                .icerik("Şebeke çalışması")
                .tur(DuyuruTuru.KESINTI)
                .baslangicZamani(OffsetDateTime.parse("2026-03-02T10:00:00Z"))
                .yayinda(true)
                .build();
        when(duyuruRepository.findByYayindaTrueOrderByBaslangicZamaniDesc())
                .thenReturn(List.of(duyuru));

        List<DuyuruResponse> responses = duyuruService.aktifDuyurulariGetir();

        assertEquals(1, responses.size());
        assertEquals(duyuru.getId(), responses.get(0).id());
        assertEquals(duyuru.getBaslik(), responses.get(0).baslik());
        assertEquals(duyuru.getTur(), responses.get(0).tur());
        assertEquals(true, responses.get(0).yayinda());
        assertEquals(yayinlayan.getEmail(), responses.get(0).yayinlayanEmail());
        verify(duyuruRepository).findByYayindaTrueOrderByBaslangicZamaniDesc();
    }
}
