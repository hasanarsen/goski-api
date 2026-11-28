package com.goski.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.goski.api.dto.response.FaturaResponse;
import com.goski.api.dto.response.OdemeResponse;
import com.goski.api.entity.Abone;
import com.goski.api.entity.Fatura;
import com.goski.api.entity.Kullanici;
import com.goski.api.entity.Okuma;
import com.goski.api.entity.Odeme;
import com.goski.api.entity.Sayac;
import com.goski.api.entity.Tarife;
import com.goski.api.entity.TarifeKademe;
import com.goski.api.entity.enums.AboneDurum;
import com.goski.api.entity.enums.AboneTipi;
import com.goski.api.entity.enums.BildirimTuru;
import com.goski.api.entity.enums.FaturaDurum;
import com.goski.api.entity.enums.OdemeYontem;
import com.goski.api.entity.enums.Rol;
import com.goski.api.entity.enums.SayacDurum;
import com.goski.api.exception.BusinessException;
import com.goski.api.repository.FaturaRepository;
import com.goski.api.repository.KullaniciRepository;
import com.goski.api.repository.OdemeRepository;
import com.goski.api.repository.OkumaRepository;
import com.goski.api.repository.SayacRepository;
import com.goski.api.repository.TarifeKademeRepository;
import com.goski.api.repository.TarifeRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.support.TransactionTemplate;

@ExtendWith(MockitoExtension.class)
class FaturaServiceTest {

    @Mock
    private FaturaRepository faturaRepository;

    @Mock
    private OdemeRepository odemeRepository;

    @Mock
    private SayacRepository sayacRepository;

    @Mock
    private OkumaRepository okumaRepository;

    @Mock
    private TarifeRepository tarifeRepository;

    @Mock
    private TarifeKademeRepository tarifeKademeRepository;

    @Mock
    private KullaniciRepository kullaniciRepository;

    @Mock
    private TransactionTemplate transactionTemplate;

    @Mock
    private BildirimService bildirimService;

    @InjectMocks
    private FaturaService faturaService;

    @Test
    void kademeliTutarHesaplaSifirTuketimdeYalnizcaSabitBedeliDondurur() {
        Tarife tarife = Tarife.builder().sabitBedel(new BigDecimal("25.00")).build();

        BigDecimal tutar = faturaService.kademeliTutarHesapla(
                BigDecimal.ZERO,
                tarife,
                List.of(kademe("0", "10", "15"))
        );

        assertEquals(new BigDecimal("25.00"), tutar);
    }

    @Test
    void kademeliTutarHesaplaKonutTarifesindeCokluKademeleriHesaplar() {
        Tarife tarife = Tarife.builder()
                .aboneTipi(AboneTipi.KONUT)
                .sabitBedel(new BigDecimal("25.00"))
                .build();
        List<TarifeKademe> kademeler = List.of(
                kademe("10", "20", "25"),
                kademe("0", "10", "15"),
                kademe("20", null, "40")
        );

        BigDecimal tutar = faturaService.kademeliTutarHesapla(
                new BigDecimal("25.00"),
                tarife,
                kademeler
        );

        assertEquals(new BigDecimal("625.00"), tutar);
    }

    @Test
    void sayacIcinFaturaOlusturFaturaVeDonemTutariniOlusturur() {
        Sayac sayac = sayac(19L, "owner@example.com");
        Tarife tarife = Tarife.builder()
                .id(4L)
                .ad("Konut tarifesi")
                .sabitBedel(new BigDecimal("10.00"))
                .build();
        when(sayacRepository.findById(19L)).thenReturn(Optional.of(sayac));
        when(okumaRepository.findBySayacIdOrderByOkumaZamaniDesc(19L)).thenReturn(List.of(
                okuma(sayac, "140", "2025-02-01T10:00:00Z"),
                okuma(sayac, "100", "2025-01-01T10:00:00Z")
        ));
        when(faturaRepository.findFirstBySayacIdOrderByDonemBitisDesc(19L))
                .thenReturn(Optional.empty());
        when(tarifeRepository.findGecerliTarifeler(AboneTipi.KONUT, LocalDate.of(2025, 2, 1)))
                .thenReturn(List.of(tarife));
        when(tarifeKademeRepository.findByTarifeIdOrderByAltLimitM3Asc(4L))
                .thenReturn(List.of(kademe("0", "50", "2")));
        when(faturaRepository.save(any(Fatura.class))).thenAnswer(invocation -> {
            Fatura fatura = invocation.getArgument(0);
            fatura.setId(99L);
            return fatura;
        });
        when(odemeRepository.findByFaturaIdOrderByOdemeZamaniDesc(99L)).thenReturn(List.of());

        FaturaResponse response = faturaService.sayacIcinFaturaOlustur(19L);

        assertEquals(99L, response.id());
        assertEquals(new BigDecimal("40"), response.tuketimM3());
        assertEquals(new BigDecimal("90.00"), response.tutar());
        assertEquals(java.time.LocalDate.of(2025, 1, 1), response.donemBaslangic());
        assertEquals(java.time.LocalDate.of(2025, 2, 1), response.donemBitis());
        assertEquals(FaturaDurum.BEKLIYOR, response.durum());
        ArgumentCaptor<Fatura> faturaCaptor = ArgumentCaptor.forClass(Fatura.class);
        verify(faturaRepository).save(faturaCaptor.capture());
        assertEquals(FaturaDurum.BEKLIYOR, faturaCaptor.getValue().getDurum());
        verify(bildirimService).kullaniciyaBildirimOlustur(
                sayac.getAbone().getKullanici(),
                "Yeni faturanız oluşturuldu",
                "2025-01-01 - 2025-02-01 dönemi için 90.00 TL tutarında faturanız oluşturuldu.",
                BildirimTuru.FATURA
        );
    }

    @Test
    void sayacIcinFaturaOlusturIkiOkumaYoksaIsKuraliHatasiVerir() {
        when(sayacRepository.findById(19L)).thenReturn(Optional.of(sayac(19L, "owner@example.com")));
        when(okumaRepository.findBySayacIdOrderByOkumaZamaniDesc(19L))
                .thenReturn(List.of(okuma(sayac(19L, "owner@example.com"), "100", "2025-02-01T10:00:00Z")));

        assertThrows(BusinessException.class, () -> faturaService.sayacIcinFaturaOlustur(19L));
        verify(faturaRepository, never()).save(any(Fatura.class));
    }

    @Test
    void sayacIcinFaturaOlusturPasifSayactaFaturaOlusturmayiReddeder() {
        Sayac sayac = sayac(19L, "owner@example.com");
        sayac.setDurum(SayacDurum.PASIF);
        when(sayacRepository.findById(19L)).thenReturn(Optional.of(sayac));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> faturaService.sayacIcinFaturaOlustur(19L)
        );

        assertEquals("Sadece aktif sayaçlar için fatura oluşturulabilir.", exception.getMessage());
        verify(okumaRepository, never()).findBySayacIdOrderByOkumaZamaniDesc(19L);
    }

    @Test
    void sayacIcinFaturaOlusturArizaliSayactaFaturaOlusturmayiReddeder() {
        Sayac sayac = sayac(19L, "owner@example.com");
        sayac.setDurum(SayacDurum.ARIZALI);
        when(sayacRepository.findById(19L)).thenReturn(Optional.of(sayac));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> faturaService.sayacIcinFaturaOlustur(19L)
        );

        assertEquals("Sadece aktif sayaçlar için fatura oluşturulabilir.", exception.getMessage());
        verify(okumaRepository, never()).findBySayacIdOrderByOkumaZamaniDesc(19L);
    }

    @Test
    void sayacIcinFaturaOlusturBekleyenAbonelikteFaturaOlusturmayiReddeder() {
        Sayac sayac = sayac(19L, "owner@example.com");
        sayac.getAbone().setDurum(AboneDurum.BEKLIYOR);
        when(sayacRepository.findById(19L)).thenReturn(Optional.of(sayac));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> faturaService.sayacIcinFaturaOlustur(19L)
        );

        assertEquals("Sadece aktif abonelikler için fatura oluşturulabilir.", exception.getMessage());
        verify(okumaRepository, never()).findBySayacIdOrderByOkumaZamaniDesc(19L);
    }

    @Test
    void sayacIcinFaturaOlusturReddedilmisAbonelikteFaturaOlusturmayiReddeder() {
        Sayac sayac = sayac(19L, "owner@example.com");
        sayac.getAbone().setDurum(AboneDurum.REDDEDILDI);
        when(sayacRepository.findById(19L)).thenReturn(Optional.of(sayac));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> faturaService.sayacIcinFaturaOlustur(19L)
        );

        assertEquals("Sadece aktif abonelikler için fatura oluşturulabilir.", exception.getMessage());
        verify(okumaRepository, never()).findBySayacIdOrderByOkumaZamaniDesc(19L);
    }

    @Test
    void sayacIcinFaturaOlusturDonemBitisindeGecerliTarifeYoksaHataVerir() {
        Sayac sayac = sayac(19L, "owner@example.com");
        when(sayacRepository.findById(19L)).thenReturn(Optional.of(sayac));
        when(okumaRepository.findBySayacIdOrderByOkumaZamaniDesc(19L)).thenReturn(List.of(
                okuma(sayac, "140", "2025-02-01T10:00:00Z"),
                okuma(sayac, "100", "2025-01-01T10:00:00Z")
        ));
        when(faturaRepository.findFirstBySayacIdOrderByDonemBitisDesc(19L))
                .thenReturn(Optional.empty());
        when(tarifeRepository.findGecerliTarifeler(AboneTipi.KONUT, LocalDate.of(2025, 2, 1)))
                .thenReturn(List.of());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> faturaService.sayacIcinFaturaOlustur(19L)
        );

        assertEquals("Abone tipi için tanımlı tarife bulunamadı.", exception.getMessage());
        verify(faturaRepository, never()).save(any(Fatura.class));
    }

    @Test
    void sayacIcinFaturaOlusturSonFaturaDonemindenSonrakiOkumaYoksaHataVerir() {
        Sayac sayac = sayac(19L, "owner@example.com");
        when(sayacRepository.findById(19L)).thenReturn(Optional.of(sayac));
        when(okumaRepository.findBySayacIdOrderByOkumaZamaniDesc(19L)).thenReturn(List.of(
                okuma(sayac, "140", "2025-02-01T10:00:00Z"),
                okuma(sayac, "100", "2025-01-01T10:00:00Z")
        ));
        when(faturaRepository.findFirstBySayacIdOrderByDonemBitisDesc(19L))
                .thenReturn(Optional.of(Fatura.builder().donemBitis(LocalDate.of(2025, 2, 1)).build()));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> faturaService.sayacIcinFaturaOlustur(19L)
        );

        assertEquals("Son fatura döneminden sonra yeni sayaç okuması bulunamadı.", exception.getMessage());
        verify(faturaRepository, never()).save(any(Fatura.class));
    }

    @Test
    void ilkFaturadaEnIlkOkumadanItibarenTuketimiHesaplar() {
        Sayac sayac = sayac(19L, "owner@example.com");
        mockFaturaKaydiHazirla(sayac, Optional.empty(), List.of(
                okuma(sayac, "130", "2025-03-01T10:00:00Z"),
                okuma(sayac, "115", "2025-02-01T10:00:00Z"),
                okuma(sayac, "100", "2025-01-01T10:00:00Z")
        ));

        FaturaResponse response = faturaService.sayacIcinFaturaOlustur(19L);

        assertEquals(new BigDecimal("30"), response.tuketimM3());
        assertEquals(LocalDate.of(2025, 1, 1), response.donemBaslangic());
    }

    @Test
    void sonrakiFaturadaSonFaturalananOkumadanItibarenTuketimiHesaplar() {
        Sayac sayac = sayac(19L, "owner@example.com");
        Fatura sonFatura = Fatura.builder().donemBitis(LocalDate.of(2025, 11, 15)).build();
        mockFaturaKaydiHazirla(sayac, Optional.of(sonFatura), List.of(
                okuma(sayac, "160", "2025-11-26T10:00:00Z"),
                okuma(sayac, "145", "2025-11-20T10:00:00Z"),
                okuma(sayac, "130", "2025-11-15T10:00:00Z")
        ));

        FaturaResponse response = faturaService.sayacIcinFaturaOlustur(19L);

        assertEquals(new BigDecimal("30"), response.tuketimM3());
        assertEquals(LocalDate.of(2025, 11, 15), response.donemBaslangic());
    }

    @Test
    void gecikmisFaturalariGuncelleGecikenleriGecikmisYaparVeAdediDondurur() {
        Fatura fatura = Fatura.builder()
                .id(12L)
                .abone(Abone.builder()
                        .id(8L)
                        .kullanici(kullanici(1L, "owner@example.com", Rol.ABONE))
                        .build())
                .durum(FaturaDurum.BEKLIYOR)
                .sonOdemeTarihi(LocalDate.now().minusDays(1))
                .build();
        when(faturaRepository.findByDurumAndSonOdemeTarihiBefore(
                FaturaDurum.BEKLIYOR,
                LocalDate.now()
        )).thenReturn(List.of(fatura));

        int guncellenenAdet = faturaService.gecikmisFaturalariGuncelle();

        assertEquals(1, guncellenenAdet);
        assertEquals(FaturaDurum.GECIKMIS, fatura.getDurum());
        verify(faturaRepository).saveAll(List.of(fatura));
        verify(bildirimService).kullaniciyaBildirimOlustur(
                fatura.getAbone().getKullanici(),
                "Faturanızın son ödeme tarihi geçti",
                fatura.getDonemBaslangic() + " - " + fatura.getDonemBitis()
                        + " dönemi için " + fatura.getTutar()
                        + " TL tutarındaki faturanız gecikmeye düşmüştür.",
                BildirimTuru.FATURA
        );
    }

    @Test
    void faturaOdeAboneSadeceKendiFaturasiniOdeyebilir() {
        Kullanici aboneKullanicisi = kullanici(1L, "owner@example.com", Rol.ABONE);
        Fatura fatura = Fatura.builder()
                .id(12L)
                .abone(Abone.builder()
                        .id(8L)
                        .kullanici(kullanici(2L, "different@example.com", Rol.ABONE))
                        .build())
                .durum(FaturaDurum.BEKLIYOR)
                .tutar(new BigDecimal("50.00"))
                .build();
        when(kullaniciRepository.findByEmail(aboneKullanicisi.getEmail()))
                .thenReturn(Optional.of(aboneKullanicisi));
        when(faturaRepository.findById(12L)).thenReturn(Optional.of(fatura));

        assertThrows(
                AccessDeniedException.class,
                () -> faturaService.faturaOde(12L, aboneKullanicisi.getEmail())
        );

        verify(odemeRepository, never()).save(any(Odeme.class));
    }

    @Test
    void faturaOdeKaydederSimulasyonOdemesini() {
        Kullanici kullanici = kullanici(1L, "owner@example.com", Rol.ABONE);
        Fatura fatura = Fatura.builder()
                .id(12L)
                .abone(sayac(19L, "owner@example.com").getAbone())
                .tutar(new BigDecimal("50.00"))
                .durum(FaturaDurum.BEKLIYOR)
                .build();
        when(kullaniciRepository.findByEmail(kullanici.getEmail())).thenReturn(Optional.of(kullanici));
        when(faturaRepository.findById(12L)).thenReturn(Optional.of(fatura));
        when(faturaRepository.save(fatura)).thenReturn(fatura);
        when(odemeRepository.save(any(Odeme.class))).thenAnswer(invocation -> {
            Odeme odeme = invocation.getArgument(0);
            odeme.setId(7L);
            return odeme;
        });

        OdemeResponse response = faturaService.faturaOde(12L, kullanici.getEmail());

        assertEquals(7L, response.id());
        assertEquals(12L, response.faturaId());
        assertEquals(OdemeYontem.SIMULASYON, response.yontem());
        assertTrue(response.referansNo().matches("SIM-[A-F0-9]{8}"));
        assertEquals(FaturaDurum.ODENDI, fatura.getDurum());
        ArgumentCaptor<Odeme> odemeCaptor = ArgumentCaptor.forClass(Odeme.class);
        verify(odemeRepository).save(odemeCaptor.capture());
        assertEquals(OdemeYontem.SIMULASYON, odemeCaptor.getValue().getYontem());
        assertTrue(odemeCaptor.getValue().getReferansNo().startsWith("SIM-"));
        verify(faturaRepository).save(fatura);
        verify(bildirimService).kullaniciyaBildirimOlustur(
                fatura.getAbone().getKullanici(),
                "Fatura ödemeniz onaylandı",
                fatura.getDonemBaslangic() + " - " + fatura.getDonemBitis()
                        + " dönemi için " + fatura.getTutar()
                        + " TL tutarındaki ödemeniz alındı. Referans numarası: "
                        + response.referansNo() + ".",
                BildirimTuru.FATURA
        );
    }

    @Test
    void faturaOdeDahaOnceOdenmisFaturayiReddeder() {
        Kullanici kullanici = kullanici(1L, "owner@example.com", Rol.ABONE);
        Fatura fatura = Fatura.builder()
                .id(12L)
                .abone(sayac(19L, "owner@example.com").getAbone())
                .tutar(new BigDecimal("50.00"))
                .durum(FaturaDurum.ODENDI)
                .build();
        when(kullaniciRepository.findByEmail(kullanici.getEmail())).thenReturn(Optional.of(kullanici));
        when(faturaRepository.findById(12L)).thenReturn(Optional.of(fatura));

        assertThrows(
                BusinessException.class,
                () -> faturaService.faturaOde(12L, kullanici.getEmail())
        );

        verify(faturaRepository, never()).save(any(Fatura.class));
        verify(odemeRepository, never()).save(any(Odeme.class));
    }

    private TarifeKademe kademe(String alt, String ust, String fiyat) {
        return TarifeKademe.builder()
                .altLimitM3(new BigDecimal(alt))
                .ustLimitM3(ust == null ? null : new BigDecimal(ust))
                .birimFiyat(new BigDecimal(fiyat))
                .build();
    }

    private void mockFaturaKaydiHazirla(Sayac sayac, Optional<Fatura> sonFatura, List<Okuma> okumalar) {
        Tarife tarife = Tarife.builder()
                .id(4L)
                .ad("Konut tarifesi")
                .sabitBedel(new BigDecimal("10.00"))
                .build();
        when(sayacRepository.findById(19L)).thenReturn(Optional.of(sayac));
        when(okumaRepository.findBySayacIdOrderByOkumaZamaniDesc(19L)).thenReturn(okumalar);
        when(faturaRepository.findFirstBySayacIdOrderByDonemBitisDesc(19L)).thenReturn(sonFatura);
        LocalDate donemBitis = okumalar.get(0).getOkumaZamani().toLocalDate();
        when(tarifeRepository.findGecerliTarifeler(AboneTipi.KONUT, donemBitis))
                .thenReturn(List.of(tarife));
        when(tarifeKademeRepository.findByTarifeIdOrderByAltLimitM3Asc(4L))
                .thenReturn(List.of(kademe("0", null, "2")));
        when(faturaRepository.save(any(Fatura.class))).thenAnswer(invocation -> {
            Fatura fatura = invocation.getArgument(0);
            fatura.setId(99L);
            return fatura;
        });
        when(odemeRepository.findByFaturaIdOrderByOdemeZamaniDesc(99L)).thenReturn(List.of());
    }

    private Sayac sayac(Long id, String ownerEmail) {
        return Sayac.builder()
                .id(id)
                .abone(Abone.builder()
                        .id(7L)
                        .kullanici(kullanici(1L, ownerEmail, Rol.ABONE))
                        .aboneNo("AB-123")
                        .aboneTipi(AboneTipi.KONUT)
                        .durum(AboneDurum.AKTIF)
                        .build())
                .seriNo("SN-123")
                .durum(SayacDurum.AKTIF)
                .build();
    }

    private Okuma okuma(Sayac sayac, String value, String time) {
        return Okuma.builder()
                .sayac(sayac)
                .degerM3(new BigDecimal(value))
                .okumaZamani(OffsetDateTime.parse(time))
                .build();
    }

    private Kullanici kullanici(Long id, String email, Rol rol) {
        return Kullanici.builder()
                .id(id)
                .email(email)
                .rol(rol)
                .build();
    }
}
