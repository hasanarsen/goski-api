package com.goski.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.goski.api.dto.request.AboneCreateRequest;
import com.goski.api.dto.request.AboneBasvuruRequest;
import com.goski.api.dto.request.AboneOnayRequest;
import com.goski.api.dto.request.AboneRedRequest;
import com.goski.api.dto.request.AboneUpdateRequest;
import com.goski.api.dto.response.AboneResponse;
import com.goski.api.entity.Abone;
import com.goski.api.entity.Kullanici;
import com.goski.api.entity.enums.AboneDurum;
import com.goski.api.entity.enums.AboneTipi;
import com.goski.api.entity.enums.BildirimTuru;
import com.goski.api.entity.enums.Rol;
import com.goski.api.exception.BusinessException;
import com.goski.api.exception.ConflictException;
import com.goski.api.exception.ResourceNotFoundException;
import com.goski.api.repository.AboneRepository;
import com.goski.api.repository.KullaniciRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AboneServiceTest {

    @Mock
    private AboneRepository aboneRepository;

    @Mock
    private KullaniciRepository kullaniciRepository;

    @Mock
    private BildirimService bildirimService;

    @InjectMocks
    private AboneService aboneService;

    @Test
    void createSavesAboneAndReturnsResponse() {
        Kullanici kullanici = kullanici();
        when(aboneRepository.existsByAboneNo("AB-123")).thenReturn(false);
        when(kullaniciRepository.findById(7L)).thenReturn(Optional.of(kullanici));
        when(aboneRepository.save(any(Abone.class))).thenAnswer(invocation -> {
            Abone abone = invocation.getArgument(0);
            abone.setId(11L);
            return abone;
        });

        AboneResponse response = aboneService.create(createRequest());

        ArgumentCaptor<Abone> captor = ArgumentCaptor.forClass(Abone.class);
        verify(aboneRepository).save(captor.capture());
        assertEquals(kullanici, captor.getValue().getKullanici());
        assertEquals("AB-123", captor.getValue().getAboneNo());
        assertEquals(11L, response.id());
        assertEquals(7L, response.kullaniciId());
        assertEquals("abone@example.com", response.kullaniciEmail());
        assertEquals("AB-123", response.aboneNo());
        assertEquals(AboneTipi.KONUT, response.aboneTipi());
        assertEquals(AboneDurum.AKTIF, response.durum());
    }

    @Test
    void createThrowsConflictAndDoesNotSaveWhenAboneNumberExists() {
        when(aboneRepository.existsByAboneNo("AB-123")).thenReturn(true);

        assertThrows(ConflictException.class, () -> aboneService.create(createRequest()));

        verify(aboneRepository, never()).save(any(Abone.class));
    }

    @Test
    void createThrowsWhenUserDoesNotExist() {
        when(aboneRepository.existsByAboneNo("AB-123")).thenReturn(false);
        when(kullaniciRepository.findById(7L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> aboneService.create(createRequest()));

        verify(aboneRepository, never()).save(any(Abone.class));
    }

    @Test
    void getMyAbonelerReturnsDtosForEmail() {
        when(aboneRepository.findByKullaniciEmail("abone@example.com"))
                .thenReturn(List.of(abone(11L, "AB-123", kullanici())));

        List<AboneResponse> responses = aboneService.getMyAboneler("abone@example.com");

        assertEquals(1, responses.size());
        assertEquals(11L, responses.get(0).id());
        assertEquals(7L, responses.get(0).kullaniciId());
        assertEquals("abone@example.com", responses.get(0).kullaniciEmail());
        assertEquals("AB-123", responses.get(0).aboneNo());
    }

    @Test
    void basvuruYapSavesPendingApplicationWithTrackingNumber() {
        Kullanici kullanici = kullanici();
        when(kullaniciRepository.findByEmail(kullanici.getEmail())).thenReturn(Optional.of(kullanici));
        when(aboneRepository.save(any(Abone.class))).thenAnswer(invocation -> {
            Abone abone = invocation.getArgument(0);
            abone.setId(12L);
            return abone;
        });

        AboneResponse response = aboneService.basvuruYap(
                new AboneBasvuruRequest(
                        "Test Kullanıcı", "12345678901", "5551112233", "Test adres", AboneTipi.KONUT
                ),
                kullanici.getEmail()
        );

        ArgumentCaptor<Abone> captor = ArgumentCaptor.forClass(Abone.class);
        verify(aboneRepository).save(captor.capture());
        assertEquals("BSV-1001", captor.getValue().getAboneNo());
        assertEquals(AboneDurum.BEKLIYOR, captor.getValue().getDurum());
        assertEquals("BSV-1001", response.aboneNo());
        assertEquals(AboneDurum.BEKLIYOR, response.durum());
    }

    @Test
    void onaylaAssignsNumberActivatesAboneAndNotifiesUser() {
        Abone abone = abone(12L, "BSV-1001", kullanici());
        abone.setDurum(AboneDurum.BEKLIYOR);
        when(aboneRepository.findById(12L)).thenReturn(Optional.of(abone));
        when(aboneRepository.save(abone)).thenReturn(abone);

        AboneResponse response = aboneService.onayla(12L, null);

        assertEquals("ABN-1001", response.aboneNo());
        assertEquals(AboneDurum.AKTIF, response.durum());
        assertEquals(null, response.redNedeni());
        verify(bildirimService).kullaniciyaBildirimOlustur(
                abone.getKullanici(),
                "Abonelik Başvurunuz Onaylandı",
                "Abonelik başvurunuz onaylandı. Abone numaranız: ABN-1001",
                BildirimTuru.GENEL
        );
    }

    @Test
    void reddetSavesReasonAndNotifiesUser() {
        Abone abone = abone(12L, "BSV-1001", kullanici());
        abone.setDurum(AboneDurum.BEKLIYOR);
        when(aboneRepository.findById(12L)).thenReturn(Optional.of(abone));
        when(aboneRepository.save(abone)).thenReturn(abone);

        AboneResponse response = aboneService.reddet(
                12L, new AboneRedRequest("  Eksik belge  ")
        );

        assertEquals(AboneDurum.REDDEDILDI, response.durum());
        assertEquals("Eksik belge", response.redNedeni());
        verify(bildirimService).kullaniciyaBildirimOlustur(
                abone.getKullanici(),
                "Abonelik Başvurunuz Reddedildi",
                "Abonelik başvurunuz reddedildi. Red nedeni: Eksik belge",
                BildirimTuru.GENEL
        );
    }

    @Test
    void onaylaAndReddetRejectNonPendingAbone() {
        Abone abone = abone(12L, "ABN-1001", kullanici());
        when(aboneRepository.findById(12L)).thenReturn(Optional.of(abone));

        assertThrows(BusinessException.class, () -> aboneService.onayla(12L, null));
        assertThrows(
                BusinessException.class,
                () -> aboneService.reddet(12L, new AboneRedRequest("Eksik belge"))
        );

        verify(aboneRepository, never()).save(any(Abone.class));
        verify(bildirimService, never()).kullaniciyaBildirimOlustur(
                any(Kullanici.class), any(String.class), any(String.class), any(BildirimTuru.class)
        );
    }

    @Test
    void updateThrowsWhenAboneDoesNotExist() {
        when(aboneRepository.findById(11L)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> aboneService.update(11L, updateRequest())
        );

        verify(aboneRepository, never()).save(any(Abone.class));
    }

    @Test
    void updateSavesExistingAboneAndReturnsResponse() {
        Abone abone = abone(11L, "AB-123", kullanici());
        Kullanici yeniKullanici = kullanici();
        when(aboneRepository.findById(11L)).thenReturn(Optional.of(abone));
        when(aboneRepository.existsByAboneNoAndIdNot("AB-456", 11L)).thenReturn(false);
        when(kullaniciRepository.findById(7L)).thenReturn(Optional.of(yeniKullanici));
        when(aboneRepository.save(abone)).thenReturn(abone);

        AboneResponse response = aboneService.update(11L, updateRequest("AB-456"));

        verify(aboneRepository).save(abone);
        assertEquals("AB-456", response.aboneNo());
    }

    @Test
    void deleteThrowsWhenAboneDoesNotExist() {
        when(aboneRepository.findById(11L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> aboneService.delete(11L));

        verify(aboneRepository, never()).delete(any(Abone.class));
    }

    @Test
    void deleteRemovesExistingAbone() {
        Abone abone = abone(11L, "AB-123", kullanici());
        when(aboneRepository.findById(11L)).thenReturn(Optional.of(abone));

        aboneService.delete(11L);

        verify(aboneRepository).delete(abone);
    }

    private AboneCreateRequest createRequest() {
        return new AboneCreateRequest(7L, "AB-123", "Test Kullanıcı", "12345678901",
                "5551112233", "Test adres", AboneTipi.KONUT);
    }

    private AboneUpdateRequest updateRequest() {
        return updateRequest("AB-123");
    }

    private AboneUpdateRequest updateRequest(String aboneNo) {
        return new AboneUpdateRequest(7L, aboneNo, "Test Kullanıcı", "12345678901",
                "5551112233", "Test adres", AboneTipi.KONUT);
    }

    private Abone abone(Long id, String aboneNo, Kullanici kullanici) {
        return Abone.builder()
                .id(id)
                .kullanici(kullanici)
                .aboneNo(aboneNo)
                .adSoyad("Test Kullanıcı")
                .tcNo("12345678901")
                .telefon("5551112233")
                .adres("Test adres")
                .aboneTipi(AboneTipi.KONUT)
                .build();
    }

    private Kullanici kullanici() {
        return Kullanici.builder()
                .id(7L)
                .email("abone@example.com")
                .sifreHash("encoded-password")
                .rol(Rol.ABONE)
                .aktif(true)
                .build();
    }
}
