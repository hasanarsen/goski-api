package com.goski.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.goski.api.dto.request.SayacCreateRequest;
import com.goski.api.dto.response.SayacResponse;
import com.goski.api.dto.response.TuketimNoktasiResponse;
import com.goski.api.entity.Abone;
import com.goski.api.entity.Kullanici;
import com.goski.api.entity.Okuma;
import com.goski.api.entity.Sayac;
import com.goski.api.entity.enums.AboneTipi;
import com.goski.api.entity.enums.AboneDurum;
import com.goski.api.entity.enums.OkumaKaynak;
import com.goski.api.entity.enums.Rol;
import com.goski.api.entity.enums.SayacDurum;
import com.goski.api.exception.BusinessException;
import com.goski.api.exception.ConflictException;
import com.goski.api.repository.AboneRepository;
import com.goski.api.repository.OkumaRepository;
import com.goski.api.repository.SayacRepository;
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

@ExtendWith(MockitoExtension.class)
class SayacServiceTest {

    @Mock
    private SayacRepository sayacRepository;

    @Mock
    private AboneRepository aboneRepository;

    @Mock
    private OkumaRepository okumaRepository;

    @InjectMocks
    private SayacService sayacService;

    @Test
    void createSavesSayacAndReturnsResponse() {
        Abone abone = abone(7L, kullanici("abone@example.com"));
        when(sayacRepository.existsBySeriNo("SN-123")).thenReturn(false);
        when(aboneRepository.findById(7L)).thenReturn(Optional.of(abone));
        when(sayacRepository.save(any(Sayac.class))).thenAnswer(invocation -> {
            Sayac sayac = invocation.getArgument(0);
            sayac.setId(19L);
            return sayac;
        });

        SayacResponse response = sayacService.create(createRequest());

        ArgumentCaptor<Sayac> captor = ArgumentCaptor.forClass(Sayac.class);
        verify(sayacRepository).save(captor.capture());
        assertEquals(abone, captor.getValue().getAbone());
        assertEquals("SN-123", captor.getValue().getSeriNo());
        assertEquals(19L, response.id());
        assertEquals(7L, response.aboneId());
        assertEquals("AB-123", response.aboneNo());
        assertEquals("SN-123", response.seriNo());
        assertEquals(false, response.kacakSuphesi());
    }

    @Test
    void createThrowsConflictWhenSerialNumberExists() {
        when(sayacRepository.existsBySeriNo("SN-123")).thenReturn(true);

        assertThrows(ConflictException.class, () -> sayacService.create(createRequest()));

        verify(sayacRepository, never()).save(any(Sayac.class));
    }

    @Test
    void createRejectsPendingAbone() {
        Abone abone = abone(7L, kullanici("abone@example.com"));
        abone.setDurum(AboneDurum.BEKLIYOR);
        when(sayacRepository.existsBySeriNo("SN-123")).thenReturn(false);
        when(aboneRepository.findById(7L)).thenReturn(Optional.of(abone));

        assertThrows(BusinessException.class, () -> sayacService.create(createRequest()));

        verify(sayacRepository, never()).save(any(Sayac.class));
    }

    @Test
    void getByIdAllowsOwnerWhenRequesterIsNotStaff() {
        Sayac sayac = sayac(19L, "abone@example.com");
        when(sayacRepository.findById(19L)).thenReturn(Optional.of(sayac));

        SayacResponse response = sayacService.getById(19L, "abone@example.com", false);

        assertEquals(19L, response.id());
        assertEquals("SN-123", response.seriNo());
    }

    @Test
    void getByIdDeniesAccessToAnotherUsersSayac() {
        when(sayacRepository.findById(19L))
                .thenReturn(Optional.of(sayac(19L, "owner@example.com")));

        assertThrows(
                AccessDeniedException.class,
                () -> sayacService.getById(19L, "other@example.com", false)
        );
    }

    @Test
    void getByIdAllowsAnySayacForStaff() {
        when(sayacRepository.findById(19L))
                .thenReturn(Optional.of(sayac(19L, "owner@example.com")));

        SayacResponse response = sayacService.getById(19L, "staff@example.com", true);

        assertEquals(19L, response.id());
        assertEquals("SN-123", response.seriNo());
    }

    @Test
    void getTuketimGrafigiCalculatesChronologicalConsumptionBeforeDateFiltering() {
        when(sayacRepository.findById(19L))
                .thenReturn(Optional.of(sayac(19L, "owner@example.com")));
        when(okumaRepository.findBySayacIdOrderByOkumaZamaniAsc(19L)).thenReturn(List.of(
                okuma("2026-01-01T10:00:00Z", "100.000"),
                okuma("2026-01-10T10:00:00Z", "110.000"),
                okuma("2026-01-20T10:00:00Z", "125.000"),
                okuma("2026-01-30T10:00:00Z", "140.000")
        ));

        List<TuketimNoktasiResponse> response = sayacService.getTuketimGrafigi(
                19L,
                LocalDate.of(2026, 1, 10),
                LocalDate.of(2026, 1, 20),
                "owner@example.com",
                false
        );

        assertEquals(2, response.size());
        assertEquals("2026-01-10", response.get(0).donem());
        assertEquals(new BigDecimal("110.000"), response.get(0).endeksM3());
        assertEquals(new BigDecimal("10.000"), response.get(0).tuketimM3());
        assertEquals("2026-01-20", response.get(1).donem());
        assertEquals(new BigDecimal("15.000"), response.get(1).tuketimM3());
    }

    @Test
    void getTuketimGrafigiRejectsEndDateBeforeStartDate() {
        assertThrows(
                BusinessException.class,
                () -> sayacService.getTuketimGrafigi(
                        19L,
                        LocalDate.of(2026, 1, 20),
                        LocalDate.of(2026, 1, 10),
                        "owner@example.com",
                        false
                )
        );
    }

    @Test
    void getTuketimGrafigiDeniesAnotherUsersSayac() {
        when(sayacRepository.findById(19L))
                .thenReturn(Optional.of(sayac(19L, "owner@example.com")));

        assertThrows(
                AccessDeniedException.class,
                () -> sayacService.getTuketimGrafigi(
                        19L,
                        null,
                        null,
                        "other@example.com",
                        false
                )
        );

        verify(okumaRepository, never()).findBySayacIdOrderByOkumaZamaniAsc(19L);
    }

    @Test
    void kacakSuphesiTemizleClearsFlagAndReturnsUpdatedResponse() {
        Sayac sayac = sayac(19L, "owner@example.com");
        sayac.setKacakSuphesi(true);
        when(sayacRepository.findById(19L)).thenReturn(Optional.of(sayac));
        when(sayacRepository.save(sayac)).thenReturn(sayac);

        SayacResponse response = sayacService.kacakSuphesiTemizle(19L);

        assertEquals(false, response.kacakSuphesi());
        verify(sayacRepository).save(sayac);
    }

    private SayacCreateRequest createRequest() {
        return new SayacCreateRequest(
                7L, "SN-123", "Bodrum kat", LocalDate.of(2026, 1, 15), SayacDurum.AKTIF
        );
    }

    private Sayac sayac(Long id, String email) {
        return Sayac.builder()
                .id(id)
                .abone(abone(7L, kullanici(email)))
                .seriNo("SN-123")
                .konum("Bodrum kat")
                .kurulumTarihi(LocalDate.of(2026, 1, 15))
                .durum(SayacDurum.AKTIF)
                .kacakSuphesi(false)
                .build();
    }

    private Okuma okuma(String okumaZamani, String degerM3) {
        return Okuma.builder()
                .degerM3(new BigDecimal(degerM3))
                .okumaZamani(OffsetDateTime.parse(okumaZamani))
                .kaynak(OkumaKaynak.MANUEL)
                .build();
    }

    private Abone abone(Long id, Kullanici kullanici) {
        return Abone.builder()
                .id(id)
                .kullanici(kullanici)
                .aboneNo("AB-123")
                .adSoyad("Test Kullanıcı")
                .tcNo("12345678901")
                .telefon("5551112233")
                .adres("Test adres")
                .aboneTipi(AboneTipi.KONUT)
                .build();
    }

    private Kullanici kullanici(String email) {
        return Kullanici.builder()
                .id(7L)
                .email(email)
                .sifreHash("encoded-password")
                .rol(Rol.ABONE)
                .aktif(true)
                .build();
    }
}
