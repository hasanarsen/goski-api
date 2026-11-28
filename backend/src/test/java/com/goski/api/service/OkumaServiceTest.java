package com.goski.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
    void yeniOkumaEkleRejectsReadingsForPassiveMeters() {
        assertInactiveMeterRejected(SayacDurum.PASIF);
    }

    @Test
    void yeniOkumaEkleRejectsReadingsForFaultyMeters() {
        assertInactiveMeterRejected(SayacDurum.ARIZALI);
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
    void yeniOkumaEkleRejectsReadingTimestampBeforePreviousReading() {
        OffsetDateTime oncekiOkumaZamani = OffsetDateTime.now().minusHours(2);
        when(sayacRepository.findById(19L)).thenReturn(Optional.of(sayac(19L, "owner@example.com")));
        when(kullaniciRepository.findByEmail("staff@example.com"))
                .thenReturn(Optional.of(kullanici("staff@example.com")));
        when(okumaRepository.findFirstBySayacIdOrderByOkumaZamaniDesc(19L))
                .thenReturn(Optional.of(okuma(19L, new BigDecimal("125.50"), oncekiOkumaZamani)));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> okumaService.yeniOkumaEkle(
                        request(new BigDecimal("126"), oncekiOkumaZamani.minusMinutes(1)),
                        "staff@example.com"
                )
        );

        assertEquals("Yeni okuma zamanı önceki okuma zamanından önce olamaz.", exception.getMessage());
        verify(okumaRepository, never()).save(any(Okuma.class));
    }

    @Test
    void yeniOkumaEkleMarksSayacWhenConsumptionExceedsThreeTimesAverage() {
        Sayac sayac = sayac(19L, "owner@example.com");
        OffsetDateTime okumaZamani = OffsetDateTime.parse("2025-11-20T14:56:00+03:00");
        hazirlaKacakSuphesiTespitini(sayac, okumaZamani);

        okumaService.yeniOkumaEkle(
                request(new BigDecimal("170"), okumaZamani),
                "staff@example.com"
        );

        assertTrue(sayac.getKacakSuphesi());
        verify(sayacRepository).save(sayac);
        verify(bildirimService).kullaniciyaBildirimOlustur(
                sayac.getAbone().getKullanici(),
                "Acil: Sayaçta kaçak şüphesi",
                "SN-123 seri numaralı sayacınızda (Abone: AB-123 · Konum: Bodrum kat) "
                        + "olağan dışı su tüketimi nedeniyle kaçak şüphesi tespit edildi. "
                        + "Lütfen tesisatınızı kontrol ediniz.",
                BildirimTuru.GENEL
        );
    }

    @Test
    void yeniOkumaEkleBildirimindeKonumBosOldugundaKonumBilgisiniEklemez() {
        Sayac sayac = sayac(19L, "owner@example.com");
        sayac.setKonum(" ");
        OffsetDateTime okumaZamani = OffsetDateTime.parse("2025-11-20T14:56:00+03:00");
        hazirlaKacakSuphesiTespitini(sayac, okumaZamani);

        okumaService.yeniOkumaEkle(
                request(new BigDecimal("170"), okumaZamani),
                "staff@example.com"
        );

        verify(bildirimService).kullaniciyaBildirimOlustur(
                sayac.getAbone().getKullanici(),
                "Acil: Sayaçta kaçak şüphesi",
                "SN-123 seri numaralı sayacınızda (Abone: AB-123) "
                        + "olağan dışı su tüketimi nedeniyle kaçak şüphesi tespit edildi. "
                        + "Lütfen tesisatınızı kontrol ediniz.",
                BildirimTuru.GENEL
        );
    }

    private void hazirlaKacakSuphesiTespitini(Sayac sayac, OffsetDateTime okumaZamani) {
        when(sayacRepository.findById(19L)).thenReturn(Optional.of(sayac));
        when(kullaniciRepository.findByEmail("staff@example.com"))
                .thenReturn(Optional.of(kullanici("staff@example.com")));
        when(okumaRepository.findFirstBySayacIdOrderByOkumaZamaniDesc(19L))
                .thenReturn(Optional.of(okuma(19L, new BigDecimal("130"), okumaZamani.minusDays(1))));
        when(okumaRepository.findBySayacIdAndOkumaZamaniGreaterThanEqualOrderByOkumaZamaniDesc(
                org.mockito.ArgumentMatchers.eq(19L),
                any(OffsetDateTime.class)
        )).thenReturn(List.of(
                okuma(19L, new BigDecimal("130"), okumaZamani.minusDays(1)),
                okuma(19L, new BigDecimal("120"), okumaZamani.minusDays(10)),
                okuma(19L, new BigDecimal("110"), okumaZamani.minusDays(20)),
                okuma(19L, new BigDecimal("100"), okumaZamani.minusDays(30))
        ));
        when(okumaRepository.save(any(Okuma.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void yeniOkumaEkleBirDonemOrtalamasiniUcAyBolmekYerineBirDonemeBolur() {
        Sayac sayac = sayac(19L, "owner@example.com");
        OffsetDateTime okumaZamani = OffsetDateTime.parse("2025-11-20T14:56:00+03:00");
        when(sayacRepository.findById(19L)).thenReturn(Optional.of(sayac));
        when(kullaniciRepository.findByEmail("staff@example.com"))
                .thenReturn(Optional.of(kullanici("staff@example.com")));
        when(okumaRepository.findFirstBySayacIdOrderByOkumaZamaniDesc(19L))
                .thenReturn(Optional.of(okuma(19L, new BigDecimal("650"), okumaZamani.minusDays(1))));
        when(okumaRepository.findBySayacIdAndOkumaZamaniGreaterThanEqualOrderByOkumaZamaniDesc(
                org.mockito.ArgumentMatchers.eq(19L),
                any(OffsetDateTime.class)
        )).thenReturn(List.of(
                okuma(19L, new BigDecimal("650"), okumaZamani.minusDays(1)),
                okuma(19L, new BigDecimal("600"), okumaZamani.minusDays(10))
        ));
        when(okumaRepository.save(any(Okuma.class))).thenAnswer(invocation -> invocation.getArgument(0));

        okumaService.yeniOkumaEkle(
                request(new BigDecimal("720"), okumaZamani),
                "staff@example.com"
        );

        assertFalse(sayac.getKacakSuphesi());
        verify(sayacRepository, never()).save(any(Sayac.class));
        verify(okumaRepository).findBySayacIdAndOkumaZamaniGreaterThanEqualOrderByOkumaZamaniDesc(
                19L,
                OffsetDateTime.parse("2025-08-20T00:00:00+03:00")
        );
    }

    @Test
    void yeniOkumaEkleUcAyOncekiGunIcindekiErkenOkumayiPencereyeDahilEder() {
        Sayac sayac = sayac(19L, "owner@example.com");
        OffsetDateTime okumaZamani = OffsetDateTime.parse("2025-11-27T14:56:00+03:00");
        when(sayacRepository.findById(19L)).thenReturn(Optional.of(sayac));
        when(kullaniciRepository.findByEmail("staff@example.com"))
                .thenReturn(Optional.of(kullanici("staff@example.com")));
        when(okumaRepository.findFirstBySayacIdOrderByOkumaZamaniDesc(19L))
                .thenReturn(Optional.of(okuma(19L, new BigDecimal("640"), okumaZamani.minusDays(1))));
        when(okumaRepository.findBySayacIdAndOkumaZamaniGreaterThanEqualOrderByOkumaZamaniDesc(
                org.mockito.ArgumentMatchers.eq(19L),
                org.mockito.ArgumentMatchers.eq(OffsetDateTime.parse("2025-08-27T00:00:00+03:00"))
        )).thenReturn(List.of(
                okuma(19L, new BigDecimal("640"), okumaZamani.minusDays(1)),
                okuma(19L, new BigDecimal("620"), OffsetDateTime.parse("2025-10-10T14:50:00+03:00")),
                okuma(19L, new BigDecimal("600"), OffsetDateTime.parse("2025-08-27T14:50:00+03:00"))
        ));
        when(okumaRepository.save(any(Okuma.class))).thenAnswer(invocation -> invocation.getArgument(0));

        okumaService.yeniOkumaEkle(
                request(new BigDecimal("710"), okumaZamani),
                "staff@example.com"
        );

        assertTrue(sayac.getKacakSuphesi());
        verify(sayacRepository).save(sayac);
        verify(okumaRepository).findBySayacIdAndOkumaZamaniGreaterThanEqualOrderByOkumaZamaniDesc(
                19L,
                OffsetDateTime.parse("2025-08-27T00:00:00+03:00")
        );
    }

    @Test
    void topluOkumaYukleSayacIdFormatiniGeriyeDonukDestekler() {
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
    void topluOkumaYukleSeriNoVeNoktalivirgulAyiraciniDestekler() {
        Sayac sayac = sayac(19L, "owner@example.com");
        Kullanici personel = kullanici("staff@example.com");
        List<Okuma> kaydedilenOkumalar = new ArrayList<>();
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "okumalar.csv",
                "text/csv",
                "sayacSeriNo;degerM3\r\nSYC-1001;125,5\r\n".getBytes(StandardCharsets.UTF_8)
        );
        when(sayacRepository.findBySeriNoIgnoreCase("SYC-1001")).thenReturn(Optional.of(sayac));
        when(sayacRepository.findById(19L)).thenReturn(Optional.of(sayac));
        when(kullaniciRepository.findByEmail(personel.getEmail())).thenReturn(Optional.of(personel));
        when(okumaRepository.save(any(Okuma.class))).thenAnswer(invocation -> {
            Okuma okuma = invocation.getArgument(0);
            okuma.setId(1L);
            kaydedilenOkumalar.add(okuma);
            return okuma;
        });

        List<OkumaResponse> responses = okumaService.topluOkumaYukle(file, personel.getEmail());

        assertEquals(1, responses.size());
        assertEquals(new BigDecimal("125.5"), kaydedilenOkumalar.get(0).getDegerM3());
        assertEquals(OkumaKaynak.TOPLU, kaydedilenOkumalar.get(0).getKaynak());
    }

    @Test
    void topluOkumaYukleSablonFormatindaBosYeniDegerleriAtlar() {
        Sayac sayac = sayac(19L, "owner@example.com");
        Kullanici personel = kullanici("staff@example.com");
        List<Okuma> kaydedilenOkumalar = new ArrayList<>();
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "goski-okuma-sablonu.csv",
                "text/csv",
                ("\uFEFFseriNo,aboneNo,sonOkumaM3,yeniDegerM3,okumaZamani\r\n"
                        + "SYC-1001,AB-123,100,,\r\n"
                        + "SYC-1001,AB-123,100,110,\r\n").getBytes(StandardCharsets.UTF_8)
        );
        when(sayacRepository.findBySeriNoIgnoreCase("SYC-1001")).thenReturn(Optional.of(sayac));
        when(sayacRepository.findById(19L)).thenReturn(Optional.of(sayac));
        when(kullaniciRepository.findByEmail(personel.getEmail())).thenReturn(Optional.of(personel));
        when(okumaRepository.save(any(Okuma.class))).thenAnswer(invocation -> {
            Okuma okuma = invocation.getArgument(0);
            okuma.setId(1L);
            kaydedilenOkumalar.add(okuma);
            return okuma;
        });

        List<OkumaResponse> responses = okumaService.topluOkumaYukle(file, personel.getEmail());

        assertEquals(1, responses.size());
        assertEquals(new BigDecimal("110"), kaydedilenOkumalar.get(0).getDegerM3());
        verify(sayacRepository, org.mockito.Mockito.times(1)).findBySeriNoIgnoreCase("SYC-1001");
    }

    @Test
    void topluOkumaSablonuOlustururAktifSayaclariVeSonOkumalariIcerir() {
        Sayac sayacWithReading = sayac(19L, "owner@example.com");
        Sayac sayacWithoutReading = sayac(20L, "another-owner@example.com");
        sayacWithoutReading.setSeriNo("SYC-2002");
        sayacWithoutReading.getAbone().setAboneNo("AB-2002");
        when(sayacRepository.findByDurum(SayacDurum.AKTIF))
                .thenReturn(List.of(sayacWithReading, sayacWithoutReading));
        when(okumaRepository.findFirstBySayacIdOrderByOkumaZamaniDesc(19L))
                .thenReturn(Optional.of(okuma(19L, new BigDecimal("14.250"))));
        when(okumaRepository.findFirstBySayacIdOrderByOkumaZamaniDesc(20L))
                .thenReturn(Optional.empty());

        String csv = new String(okumaService.topluOkumaSablonuOlustur(), StandardCharsets.UTF_8);

        assertEquals(
                "\uFEFFseriNo,aboneNo,sonOkumaM3,yeniDegerM3,okumaZamani\r\n"
                        + "SN-123,AB-123,14.250,,\r\n"
                        + "SYC-2002,AB-2002,0,,\r\n",
                csv
        );
        assertTrue(csv.startsWith("\uFEFF"));
        verify(sayacRepository).findByDurum(SayacDurum.AKTIF);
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

    private void assertInactiveMeterRejected(SayacDurum durum) {
        Sayac sayac = sayac(19L, "owner@example.com");
        sayac.setDurum(durum);
        when(sayacRepository.findById(19L)).thenReturn(Optional.of(sayac));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> okumaService.yeniOkumaEkle(
                        request(BigDecimal.TEN, OffsetDateTime.now().minusMinutes(1)),
                        "staff@example.com"
                )
        );

        assertEquals("Sadece aktif sayaçlara okuma girilebilir.", exception.getMessage());
        verify(okumaRepository, never()).save(any(Okuma.class));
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
        return okuma(sayacId, value, OffsetDateTime.now().minusDays(1));
    }

    private Okuma okuma(Long sayacId, BigDecimal value, OffsetDateTime okumaZamani) {
        return Okuma.builder()
                .sayac(sayac(sayacId, "owner@example.com"))
                .degerM3(value)
                .okumaZamani(okumaZamani)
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
