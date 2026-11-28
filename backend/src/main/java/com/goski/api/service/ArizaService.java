package com.goski.api.service;

import com.goski.api.dto.request.ArizaCreateRequest;
import com.goski.api.dto.response.ArizaResponse;
import com.goski.api.entity.Abone;
import com.goski.api.entity.Ariza;
import com.goski.api.entity.Kullanici;
import com.goski.api.entity.enums.ArizaDurum;
import com.goski.api.entity.enums.AboneDurum;
import com.goski.api.entity.enums.BildirimTuru;
import com.goski.api.entity.enums.Rol;
import com.goski.api.exception.BusinessException;
import com.goski.api.exception.ResourceNotFoundException;
import com.goski.api.repository.AboneRepository;
import com.goski.api.repository.ArizaRepository;
import com.goski.api.repository.KullaniciRepository;
import jakarta.persistence.EntityManager;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ArizaService {

    private final ArizaRepository arizaRepository;
    private final AboneRepository aboneRepository;
    private final KullaniciRepository kullaniciRepository;
    private final EntityManager entityManager;
    private final BildirimService bildirimService;

    @Transactional
    public ArizaResponse arizaOlustur(ArizaCreateRequest request, String email) {
        Kullanici kullanici = findKullanici(email);
        Abone abone = aboneRepository.findById(request.aboneId())
                .orElseThrow(() -> new ResourceNotFoundException("Abone bulunamadı."));
        if (kullanici.getRol() == Rol.ABONE
                && !abone.getKullanici().getId().equals(kullanici.getId())) {
            throw new AccessDeniedException("Bu abone adına arıza oluşturma yetkiniz yok.");
        }
        if (abone.getDurum() != AboneDurum.AKTIF) {
            throw new BusinessException(
                    "Sadece aktif abonelikler için arıza bildirimi oluşturulabilir."
            );
        }

        Ariza ariza = Ariza.builder()
                .abone(abone)
                .baslik(request.baslik())
                .aciklama(request.aciklama())
                .kategori(request.kategori())
                .durum(ArizaDurum.ACIK)
                .build();
        Ariza kaydedilenAriza = arizaRepository.saveAndFlush(ariza);
        entityManager.refresh(kaydedilenAriza);
        return toResponse(kaydedilenAriza);
    }

    @Transactional(readOnly = true)
    public List<ArizaResponse> kullaniciArizalariniGetir(String email) {
        Kullanici kullanici = findKullanici(email);
        List<Ariza> arizalar = isPersonel(kullanici)
                ? arizaRepository.findAllByOrderByOlusturmaZamaniDesc()
                : arizaRepository.findByAboneKullaniciIdOrderByOlusturmaZamaniDesc(kullanici.getId());
        return arizalar.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ArizaResponse arizaGetirYetkili(Long arizaId, String email) {
        return toResponse(findArizaYetkili(arizaId, email));
    }

    @Transactional
    public ArizaResponse personelAta(Long arizaId, Long personelId, String islemYapanEmail) {
        Ariza ariza = findAriza(arizaId);
        if (ariza.getDurum() == ArizaDurum.COZULDU) {
            throw new BusinessException("Çözülmüş arızaya personel atanamaz.");
        }

        Kullanici personel = personelId == null
                ? findKullanici(islemYapanEmail)
                : kullaniciRepository.findById(personelId)
                        .orElseThrow(() -> new ResourceNotFoundException("Personel bulunamadı."));
        if (!isPersonel(personel)) {
            throw new BusinessException("Arızaya yalnızca personel veya admin atanabilir.");
        }

        ariza.setAtananPersonel(personel);
        ariza.setDurum(ArizaDurum.ATANDI);
        Ariza atananAriza = arizaRepository.save(ariza);
        bildirimService.kullaniciyaBildirimOlustur(
                ariza.getAbone().getKullanici(),
                "Arıza talebiniz için ekip yönlendirildi",
                "\"" + ariza.getBaslik() + "\" başlıklı arıza talebinize ekip yönlendirilmiştir.",
                BildirimTuru.ARIZA
        );
        return toResponse(atananAriza);
    }

    @Transactional
    public ArizaResponse arizaCoz(Long arizaId, String islemYapanEmail) {
        Ariza ariza = findAriza(arizaId);
        if (ariza.getDurum() == ArizaDurum.COZULDU) {
            throw new BusinessException("Bu arıza daha önce çözülmüş.");
        }

        if (ariza.getAtananPersonel() == null) {
            ariza.setAtananPersonel(findKullanici(islemYapanEmail));
        }
        ariza.setDurum(ArizaDurum.COZULDU);
        ariza.setCozumZamani(OffsetDateTime.now());
        Ariza cozulmusAriza = arizaRepository.save(ariza);
        bildirimService.kullaniciyaBildirimOlustur(
                ariza.getAbone().getKullanici(),
                "Arıza talebiniz çözüldü",
                "\"" + ariza.getBaslik() + "\" başlıklı arıza talebiniz çözüldü.",
                BildirimTuru.ARIZA
        );
        return toResponse(cozulmusAriza);
    }

    private Ariza findAriza(Long arizaId) {
        return arizaRepository.findById(arizaId)
                .orElseThrow(() -> new ResourceNotFoundException("Arıza bulunamadı."));
    }

    private Ariza findArizaYetkili(Long arizaId, String email) {
        Kullanici kullanici = findKullanici(email);
        Ariza ariza = findAriza(arizaId);
        if (!isPersonel(kullanici)
                && !ariza.getAbone().getKullanici().getId().equals(kullanici.getId())) {
            throw new AccessDeniedException("Bu arızaya erişim yetkiniz yok.");
        }
        return ariza;
    }

    private Kullanici findKullanici(String email) {
        return kullaniciRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı."));
    }

    private boolean isPersonel(Kullanici kullanici) {
        return kullanici.getRol() == Rol.ADMIN || kullanici.getRol() == Rol.PERSONEL;
    }

    private ArizaResponse toResponse(Ariza ariza) {
        Abone abone = ariza.getAbone();
        Kullanici atananPersonel = ariza.getAtananPersonel();
        return new ArizaResponse(
                ariza.getId(),
                abone.getId(),
                abone.getAboneNo(),
                abone.getAdSoyad(),
                atananPersonel == null ? null : atananPersonel.getId(),
                atananPersonel == null ? null : atananPersonel.getEmail(),
                ariza.getBaslik(),
                ariza.getAciklama(),
                ariza.getKategori(),
                ariza.getDurum(),
                ariza.getOlusturmaZamani(),
                ariza.getCozumZamani()
        );
    }
}
