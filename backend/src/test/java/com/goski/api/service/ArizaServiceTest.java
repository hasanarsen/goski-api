package com.goski.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.goski.api.dto.request.ArizaCreateRequest;
import com.goski.api.dto.response.ArizaResponse;
import com.goski.api.entity.Abone;
import com.goski.api.entity.Ariza;
import com.goski.api.entity.Kullanici;
import com.goski.api.entity.enums.ArizaDurum;
import com.goski.api.entity.enums.AboneDurum;
import com.goski.api.entity.enums.ArizaKategori;
import com.goski.api.entity.enums.BildirimTuru;
import com.goski.api.entity.enums.Rol;
import com.goski.api.exception.BusinessException;
import com.goski.api.repository.AboneRepository;
import com.goski.api.repository.ArizaRepository;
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
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class ArizaServiceTest {

    @Mock
    private ArizaRepository arizaRepository;

    @Mock
    private AboneRepository aboneRepository;

    @Mock
    private KullaniciRepository kullaniciRepository;

    @Mock
    private jakarta.persistence.EntityManager entityManager;

    @Mock
    private BildirimService bildirimService;

    @InjectMocks
    private ArizaService arizaService;

    @Test
    void arizaOlusturAboneSahipligiKontrolEderekAcikArizaOlusturur() {
        Kullanici aboneKullanicisi = kullanici(1L, "abone@example.com", Rol.ABONE);
        Abone abone = abone(8L, aboneKullanicisi);
        ArizaCreateRequest request = new ArizaCreateRequest(
                8L,
                "Su kesintisi",
                "Sokakta su kesintisi var.",
                ArizaKategori.KESINTI
        );
        when(kullaniciRepository.findByEmail(aboneKullanicisi.getEmail()))
                .thenReturn(Optional.of(aboneKullanicisi));
        when(aboneRepository.findById(8L)).thenReturn(Optional.of(abone));
        when(arizaRepository.saveAndFlush(any(Ariza.class))).thenAnswer(invocation -> {
            Ariza ariza = invocation.getArgument(0);
            ariza.setId(21L);
            ariza.setOlusturmaZamani(OffsetDateTime.parse("2026-01-01T10:00:00Z"));
            return ariza;
        });

        ArizaResponse response = arizaService.arizaOlustur(request, aboneKullanicisi.getEmail());

        ArgumentCaptor<Ariza> captor = ArgumentCaptor.forClass(Ariza.class);
        verify(arizaRepository).saveAndFlush(captor.capture());
        assertEquals(ArizaDurum.ACIK, captor.getValue().getDurum());
        assertNull(captor.getValue().getAtananPersonel());
        assertNull(captor.getValue().getCozumZamani());
        assertEquals(21L, response.id());
        assertEquals(8L, response.aboneId());
        assertEquals("AB-8", response.aboneNo());
        assertEquals("Abone 8", response.aboneAdSoyad());
        assertEquals(ArizaDurum.ACIK, response.durum());
        assertNull(response.atananPersonelId());
        assertNull(response.cozumZamani());
        verify(entityManager).refresh(any(Ariza.class));
    }

    @Test
    void arizaOlusturAboneBaskasininAbonesiAdinaKayitAcamaz() {
        Kullanici aboneKullanicisi = kullanici(1L, "abone@example.com", Rol.ABONE);
        when(kullaniciRepository.findByEmail(aboneKullanicisi.getEmail()))
                .thenReturn(Optional.of(aboneKullanicisi));
        when(aboneRepository.findById(8L))
                .thenReturn(Optional.of(abone(8L, kullanici(2L, "other@example.com", Rol.ABONE))));

        assertThrows(
                AccessDeniedException.class,
                () -> arizaService.arizaOlustur(
                        new ArizaCreateRequest(8L, "Başlık", "Açıklama", ArizaKategori.DIGER),
                        aboneKullanicisi.getEmail()
                )
        );

        verify(arizaRepository, never()).saveAndFlush(any(Ariza.class));
    }

    @Test
    void arizaOlusturBekleyenAboneIcinKayitAcmaz() {
        Kullanici aboneKullanicisi = kullanici(1L, "abone@example.com", Rol.ABONE);
        Abone abone = abone(8L, aboneKullanicisi);
        abone.setDurum(AboneDurum.BEKLIYOR);
        when(kullaniciRepository.findByEmail(aboneKullanicisi.getEmail()))
                .thenReturn(Optional.of(aboneKullanicisi));
        when(aboneRepository.findById(8L)).thenReturn(Optional.of(abone));

        assertThrows(
                BusinessException.class,
                () -> arizaService.arizaOlustur(
                        new ArizaCreateRequest(8L, "Başlık", "Açıklama", ArizaKategori.DIGER),
                        aboneKullanicisi.getEmail()
                )
        );

        verify(arizaRepository, never()).saveAndFlush(any(Ariza.class));
    }

    @Test
    void kullaniciArizalariniGetirRoluneGoreListeSorgusuKullanir() {
        Kullanici personel = kullanici(3L, "personel@example.com", Rol.PERSONEL);
        when(kullaniciRepository.findByEmail(personel.getEmail())).thenReturn(Optional.of(personel));
        when(arizaRepository.findAllByOrderByOlusturmaZamaniDesc()).thenReturn(List.of());

        arizaService.kullaniciArizalariniGetir(personel.getEmail());

        verify(arizaRepository).findAllByOrderByOlusturmaZamaniDesc();
    }

    @Test
    void personelAtaAcikArizayaGecerliPersonelAtar() {
        Kullanici personel = kullanici(3L, "personel@example.com", Rol.PERSONEL);
        Ariza ariza = ariza(22L, abone(8L, kullanici(1L, "abone@example.com", Rol.ABONE)));
        when(arizaRepository.findById(22L)).thenReturn(Optional.of(ariza));
        when(kullaniciRepository.findById(3L)).thenReturn(Optional.of(personel));
        when(arizaRepository.save(ariza)).thenReturn(ariza);

        ArizaResponse response = arizaService.personelAta(22L, 3L, "admin@example.com");

        assertEquals(ArizaDurum.ATANDI, ariza.getDurum());
        assertEquals(personel, ariza.getAtananPersonel());
        assertEquals(ArizaDurum.ATANDI, response.durum());
        assertEquals(personel.getId(), response.atananPersonelId());
        assertEquals(personel.getEmail(), response.atananPersonelEmail());
        verify(bildirimService).kullaniciyaBildirimOlustur(
                ariza.getAbone().getKullanici(),
                "Arıza talebiniz için ekip yönlendirildi",
                "\"Başlık\" başlıklı arıza talebinize ekip yönlendirilmiştir.",
                BildirimTuru.ARIZA
        );
    }

    @Test
    void personelAtaAboneRolundekiKullaniciyiReddeder() {
        Kullanici aboneKullanicisi = kullanici(4L, "other@example.com", Rol.ABONE);
        Ariza ariza = ariza(22L, abone(8L, kullanici(1L, "abone@example.com", Rol.ABONE)));
        when(arizaRepository.findById(22L)).thenReturn(Optional.of(ariza));
        when(kullaniciRepository.findById(4L)).thenReturn(Optional.of(aboneKullanicisi));

        assertThrows(
                BusinessException.class,
                () -> arizaService.personelAta(22L, 4L, "admin@example.com")
        );

        verify(arizaRepository, never()).save(any(Ariza.class));
    }

    @Test
    void arizaGetirYetkiliAboneBaskaAboneninArizasinaErisemez() {
        Kullanici isteyenAbone = kullanici(1L, "abone@example.com", Rol.ABONE);
        Ariza ariza = ariza(22L, abone(8L, kullanici(2L, "other@example.com", Rol.ABONE)));
        when(kullaniciRepository.findByEmail(isteyenAbone.getEmail()))
                .thenReturn(Optional.of(isteyenAbone));
        when(arizaRepository.findById(22L)).thenReturn(Optional.of(ariza));

        assertThrows(
                AccessDeniedException.class,
                () -> arizaService.arizaGetirYetkili(22L, isteyenAbone.getEmail())
        );
    }

    @Test
    void personelAtaCozulmusArizaIcinIsKuraliniUygular() {
        Ariza ariza = ariza(22L, abone(8L, kullanici(1L, "abone@example.com", Rol.ABONE)));
        ariza.setDurum(ArizaDurum.COZULDU);
        when(arizaRepository.findById(22L)).thenReturn(Optional.of(ariza));

        assertThrows(
                BusinessException.class,
                () -> arizaService.personelAta(22L, null, "personel@example.com")
        );

        verify(arizaRepository, never()).save(any(Ariza.class));
    }

    @Test
    void arizaCozAtandiDurumundakiArizayiCozer() {
        Kullanici personel = kullanici(3L, "personel@example.com", Rol.PERSONEL);
        Ariza ariza = ariza(22L, abone(8L, kullanici(1L, "abone@example.com", Rol.ABONE)));
        ariza.setDurum(ArizaDurum.ATANDI);
        ariza.setAtananPersonel(personel);
        when(arizaRepository.findById(22L)).thenReturn(Optional.of(ariza));
        when(arizaRepository.save(any(Ariza.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ArizaResponse response = arizaService.arizaCoz(22L, personel.getEmail());

        assertEquals(ArizaDurum.COZULDU, response.durum());
        assertEquals(personel.getId(), response.atananPersonelId());
        assertEquals(personel.getEmail(), response.atananPersonelEmail());
        assertNotNull(ariza.getCozumZamani());
        assertEquals(ariza.getCozumZamani(), response.cozumZamani());
        verify(bildirimService).kullaniciyaBildirimOlustur(
                ariza.getAbone().getKullanici(),
                "Arıza talebiniz çözüldü",
                "\"Başlık\" başlıklı arıza talebiniz çözüldü.",
                BildirimTuru.ARIZA
        );
    }

    @Test
    void arizaCozCozulmusArizayiTekrarCozmeyiReddeder() {
        Ariza ariza = ariza(22L, abone(8L, kullanici(1L, "abone@example.com", Rol.ABONE)));
        ariza.setDurum(ArizaDurum.COZULDU);
        ariza.setCozumZamani(OffsetDateTime.now().minusHours(1));
        when(arizaRepository.findById(22L)).thenReturn(Optional.of(ariza));

        assertThrows(
                BusinessException.class,
                () -> arizaService.arizaCoz(22L, "personel@example.com")
        );

        verify(arizaRepository, never()).save(any(Ariza.class));
    }

    private Kullanici kullanici(Long id, String email, Rol rol) {
        return Kullanici.builder().id(id).email(email).rol(rol).build();
    }

    private Abone abone(Long id, Kullanici kullanici) {
        return Abone.builder()
                .id(id)
                .kullanici(kullanici)
                .aboneNo("AB-" + id)
                .adSoyad("Abone " + id)
                .build();
    }

    private Ariza ariza(Long id, Abone abone) {
        return Ariza.builder()
                .id(id)
                .abone(abone)
                .baslik("Başlık")
                .aciklama("Açıklama")
                .kategori(ArizaKategori.DIGER)
                .durum(ArizaDurum.ACIK)
                .olusturmaZamani(OffsetDateTime.now())
                .build();
    }

}
