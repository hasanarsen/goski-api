package com.goski.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.goski.api.dto.request.OkumaCreateRequest;
import com.goski.api.dto.response.OkumaResponse;
import com.goski.api.entity.Abone;
import com.goski.api.entity.Kullanici;
import com.goski.api.entity.Okuma;
import com.goski.api.entity.Sayac;
import com.goski.api.entity.enums.AboneTipi;
import com.goski.api.entity.enums.BildirimTuru;
import com.goski.api.entity.enums.OkumaKaynak;
import com.goski.api.entity.enums.Rol;
import com.goski.api.entity.enums.SayacDurum;
import com.goski.api.exception.BusinessException;
import com.goski.api.repository.KullaniciRepository;
import com.goski.api.repository.OkumaRepository;
import com.goski.api.repository.SayacRepository;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.mock.web.MockMultipartFile;

@ExtendWith(MockitoExtension.class)
class OkumaServiceTest {

    @Mock
    private OkumaRepository okumaRepository;

    @Mock
    private SayacRepository sayacRepository;

    @Mock
    private KullaniciRepository kullaniciRepository;

    @Mock
    private RedisMetrikService redisMetrikService;

    @Mock
    private BildirimService bildirimService;

    @InjectMocks
    private OkumaService okumaService;

    @Test
    void yeniOkumaEkleSavesReadingAndReturnsResponse() {
        Sayac sayac = sayac(19L, "owner@example.com");
        Kullanici personel = kullanici("staff@example.com");
        when(sayacRepository.findById(19L)).thenReturn(Optional.of(sayac));
        when(kullaniciRepository.findByEmail(personel.getEmail())).thenReturn(Optional.of(personel));
        when(okumaRepository.save(any(Okuma.class))).thenAnswer(invocation -> {
            Okuma okuma = invocation.getArgument(0);
            okuma.setId(42L);
            return okuma;
        });

        OkumaResponse response = okumaService.yeniOkumaEkle(
                request(new BigDecimal("125.50"), OffsetDateTime.now().minusMinutes(1)),
                personel.getEmail()
        );

        assertEquals(42L, response.id());
        assertEquals(19L, response.sayacId());
        assertEquals("SN-123", response.sayacSeriNo());
        assertEquals(new BigDecimal("125.50"), response.degerM3());
        assertEquals(OkumaKaynak.MANUEL, response.kaynak());
        assertEquals(personel.getEmail(), response.okuyanPersonelEmail());
    }

    @Test
    void yeniOkumaEkleRejectsFutureReadings() {
        when(sayacRepository.findById(19L)).thenReturn(Optional.of(sayac(19L, "owner@example.com")));
        when(kullaniciRepository.findByEmail("staff@example.com"))
                .thenReturn(Optional.of(kullanici("staff@example.com")));

        assertThrows(
                BusinessException.class,
                () -> okumaService.yeniOkumaEkle(
                        request(BigDecimal.TEN, OffsetDateTime.now().plusDays(1)),
                        "staff@example.com"
                )
        );

        verify(okumaRepository, never()).save(any(Okuma.class));
    }

    @Test
    void yeniOkumaEkleRejectsDuplicateTimestamp() {
        OffsetDateTime okumaZamani = OffsetDateTime.now().minusMinutes(1);
        when(sayacRepository.findById(19L)).thenReturn(Optional.of(sayac(19L, "owner@example.com")));
        when(kullaniciRepository.findByEmail("staff@example.com"))
                .thenReturn(Optional.of(kullanici("staff@example.com")));
        when(okumaRepository.existsBySayacIdAndOkumaZamani(19L, okumaZamani)).thenReturn(true);

        assertThrows(
                BusinessException.class,
                () -> okumaService.yeniOkumaEkle(request(BigDecimal.TEN, okumaZamani), "staff@example.com")
        );

        verify(okumaRepository, never()).save(any(Okuma.class));
    }

    @Test
    void yeniOkumaEkleRejectsNonIncreasingReading() {
        when(sayacRepository.findById(19L)).thenReturn(Optional.of(sayac(19L, "owner@example.com")));
        when(kullaniciRepository.findByEmail("staff@example.com"))
                .thenReturn(Optional.of(kullanici("staff@example.com")));
        when(okumaRepository.findFirstBySayacIdOrderByOkumaZamaniDesc(19L))
                .thenReturn(Optional.of(okuma(19L, new BigDecimal("125.50"))));

        assertThrows(
                BusinessException.class,
                () -> okumaService.yeniOkumaEkle(
                        request(new BigDecimal("125.50"), OffsetDateTime.now().minusMinutes(1)),
                        "staff@example.com"
                )
        );

        verify(okumaRepository, never()).save(any(Okuma.class));
    }

    @Test
    void yeniOkumaEkleRejectsReadingBelowPreviousValue() {
        when(sayacRepository.findById(19L)).thenReturn(Optional.of(sayac(19L, "owner@example.com")));
        when(kullaniciRepository.findByEmail("staff@example.com"))
                .thenReturn(Optional.of(kullanici("staff@example.com")));
        when(okumaRepository.findFirstBySayacIdOrderByOkumaZamaniDesc(19L))
                .thenReturn(Optional.of(okuma(19L, new BigDecimal("125.50"))));

        assertThrows(
                BusinessException.class,
                () -> okumaService.yeniOkumaEkle(
                        request(new BigDecimal("125.49"), OffsetDateTime.now().minusMinutes(1)),
                        "staff@example.com"
                )
        );

        verify(okumaRepository, never()).save(any(Okuma.class));
    }

    @Test
    void yeniOkumaEkleMarksSayacWhenConsumptionExceedsThreeTimesAverage() {
        Sayac sayac = sayac(19L, "owner@example.com");
        when(sayacRepository.findById(19L)).thenReturn(Optional.of(sayac));
        when(kullaniciRepository.findByEmail("staff@example.com"))
                .thenReturn(Optional.of(kullanici("staff@example.com")));
        when(okumaRepository.findFirstBySayacIdOrderByOkumaZamaniDesc(19L))
                .thenReturn(Optional.of(okuma(19L, new BigDecimal("100"))));
        when(okumaRepository.findBySayacIdAndOkumaZamaniAfterOrderByOkumaZamaniDesc(
                org.mockito.ArgumentMatchers.eq(19L),
                any(OffsetDateTime.class)
        )).thenReturn(List.of(
                okuma(19L, new BigDecimal("100")),
                okuma(19L, new BigDecimal("90")),
                okuma(19L, new BigDecimal("80"))
        ));
        when(okumaRepository.save(any(Okuma.class))).thenAnswer(invocation -> invocation.getArgument(0));

        okumaService.yeniOkumaEkle(
                request(new BigDecimal("140"), OffsetDateTime.now().minusMinutes(1)),
                "staff@example.com"
        );

        assertEquals(true, sayac.getKacakSuphesi());
        verify(sayacRepository).save(sayac);
        verify(bildirimService).kullaniciyaBildirimOlustur(
                sayac.getAbone().getKullanici(),
                "Acil: Sayaçta kaçak şüphesi",
                "Sayacınızda olağan dışı su tüketimi nedeniyle kaçak şüphesi tespit edildi. "
                        + "Lütfen tesisatınızı kontrol ediniz.",
                BildirimTuru.GENEL
        );
    }

    @Test
    void yeniOkumaEkleNormalTuketimdeKacakSuphesiOlusturmaz() {
        Sayac sayac = sayac(19L, "owner@example.com");
        when(sayacRepository.findById(19L)).thenReturn(Optional.of(sayac));
        when(kullaniciRepository.findByEmail("staff@example.com"))
                .thenReturn(Optional.of(kullanici("staff@example.com")));
        when(okumaRepository.findFirstBySayacIdOrderByOkumaZamaniDesc(19L))
                .thenReturn(Optional.of(okuma(19L, new BigDecimal("100"))));
        when(okumaRepository.findBySayacIdAndOkumaZamaniAfterOrderByOkumaZamaniDesc(
                org.mockito.ArgumentMatchers.eq(19L),
                any(OffsetDateTime.class)
        )).thenReturn(List.of(
                okuma(19L, new BigDecimal("100")),
                okuma(19L, new BigDecimal("85")),
                okuma(19L, new BigDecimal("70"))
        ));
        when(okumaRepository.save(any(Okuma.class))).thenAnswer(invocation -> invocation.getArgument(0));

        okumaService.yeniOkumaEkle(
                request(new BigDecimal("110"), OffsetDateTime.now().minusMinutes(1)),
                "staff@example.com"
        );

        assertFalse(sayac.getKacakSuphesi());
        verify(sayacRepository, never()).save(any(Sayac.class));
    }

    @Test
    void topluOkumaYukleBaslikBosSatirVeGecerliOkumalariTopluKaynaklaKaydeder() {
        Sayac sayac = sayac(19L, "owner@example.com");
        Kullanici personel = kullanici("staff@example.com");
        List<Okuma> kaydedilenOkumalar = new ArrayList<>();
        OffsetDateTime ilkZaman = OffsetDateTime.now().minusDays(2);
        OffsetDateTime ikinciZaman = ilkZaman.plusDays(1);
        String csv = "sayacId,degerM3,okumaZamani\n\n"
                + "19,100," + ilkZaman + "\n"
                + "19,110," + ikinciZaman + "\n";
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "okumalar.csv",
                "text/csv",
                csv.getBytes(StandardCharsets.UTF_8)
        );
        when(sayacRepository.findById(19L)).thenReturn(Optional.of(sayac));
        when(kullaniciRepository.findByEmail(personel.getEmail())).thenReturn(Optional.of(personel));
        when(okumaRepository.findFirstBySayacIdOrderByOkumaZamaniDesc(19L)).thenAnswer(invocation ->
                kaydedilenOkumalar.isEmpty()
                        ? Optional.empty()
                        : Optional.of(kaydedilenOkumalar.get(kaydedilenOkumalar.size() - 1))
        );
        when(okumaRepository.save(any(Okuma.class))).thenAnswer(invocation -> {
            Okuma okuma = invocation.getArgument(0);
            okuma.setId((long) kaydedilenOkumalar.size() + 1);
            kaydedilenOkumalar.add(okuma);
            return okuma;
        });

        List<OkumaResponse> responses = okumaService.topluOkumaYukle(file, personel.getEmail());

        assertEquals(2, responses.size());
        assertEquals(List.of(OkumaKaynak.TOPLU, OkumaKaynak.TOPLU),
                kaydedilenOkumalar.stream().map(Okuma::getKaynak).toList());
        assertEquals(List.of(new BigDecimal("100"), new BigDecimal("110")),
                kaydedilenOkumalar.stream().map(Okuma::getDegerM3).toList());
        verify(okumaRepository, org.mockito.Mockito.times(2)).save(any(Okuma.class));
    }

    @Test
    void topluOkumaYukleInvalidRowThrowsBusinessException() {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "okumalar.csv",
                "text/csv",
                "sayacId,degerM3\n19,gecersiz\n".getBytes(StandardCharsets.UTF_8)
        );

        assertThrows(
                BusinessException.class,
                () -> okumaService.topluOkumaYukle(file, "staff@example.com")
        );

        verify(okumaRepository, never()).save(any(Okuma.class));
    }

    @Test
    void getBySayacIdDeniesAccessToAnotherSubscribersReadings() {
        when(sayacRepository.findById(19L)).thenReturn(Optional.of(sayac(19L, "owner@example.com")));

        assertThrows(
                AccessDeniedException.class,
                () -> okumaService.getBySayacId(19L, "other@example.com", false)
        );

        verify(okumaRepository, never()).findBySayacIdOrderByOkumaZamaniDesc(19L);
    }

    private OkumaCreateRequest request(BigDecimal value, OffsetDateTime time) {
        return new OkumaCreateRequest(19L, value, time, OkumaKaynak.MANUEL);
    }

    private Sayac sayac(Long id, String ownerEmail) {
        return Sayac.builder()
                .id(id)
                .abone(Abone.builder()
                        .id(7L)
                        .kullanici(kullanici(ownerEmail))
                        .aboneNo("AB-123")
                        .adSoyad("Test Kullanıcı")
                        .tcNo("12345678901")
                        .telefon("5551112233")
                        .adres("Test adres")
                        .aboneTipi(AboneTipi.KONUT)
                        .build())
                .seriNo("SN-123")
                .konum("Bodrum kat")
                .durum(SayacDurum.AKTIF)
                .kacakSuphesi(false)
                .build();
    }

    private Okuma okuma(Long sayacId, BigDecimal value) {
        return Okuma.builder()
                .sayac(sayac(sayacId, "owner@example.com"))
                .degerM3(value)
                .okumaZamani(OffsetDateTime.now().minusDays(1))
                .kaynak(OkumaKaynak.MANUEL)
                .build();
    }

    private Kullanici kullanici(String email) {
        return Kullanici.builder()
                .id(1L)
                .email(email)
                .sifreHash("encoded-password")
                .rol(Rol.PERSONEL)
                .aktif(true)
                .build();
    }
}
