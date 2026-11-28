package com.goski.api.service;

import com.goski.api.dto.request.AboneCreateRequest;
import com.goski.api.dto.request.AboneBasvuruRequest;
import com.goski.api.dto.request.AboneOnayRequest;
import com.goski.api.dto.request.AboneRedRequest;
import com.goski.api.dto.request.AboneUpdateRequest;
import com.goski.api.dto.response.AboneResponse;
import com.goski.api.entity.Abone;
import com.goski.api.entity.Kullanici;
import com.goski.api.entity.enums.AboneDurum;
import com.goski.api.entity.enums.BildirimTuru;
import com.goski.api.exception.BusinessException;
import com.goski.api.exception.ConflictException;
import com.goski.api.exception.ResourceNotFoundException;
import com.goski.api.repository.AboneRepository;
import com.goski.api.repository.KullaniciRepository;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AboneService {

    private final AboneRepository aboneRepository;
    private final KullaniciRepository kullaniciRepository;
    private final BildirimService bildirimService;

    @Transactional
    public AboneResponse create(AboneCreateRequest request) {
        String aboneNo = request.aboneNo().trim();
        if (aboneRepository.existsByAboneNo(aboneNo)) {
            throw new ConflictException("Bu abone numarası zaten kayıtlı.");
        }

        Kullanici kullanici = findKullanici(request.kullaniciId());
        Abone abone = Abone.builder()
                .kullanici(kullanici)
                .aboneNo(aboneNo)
                .adSoyad(request.adSoyad())
                .tcNo(request.tcNo())
                .telefon(request.telefon())
                .adres(request.adres())
                .aboneTipi(request.aboneTipi())
                .durum(AboneDurum.AKTIF)
                .build();
        return toResponse(aboneRepository.save(abone));
    }

    @Transactional
    public AboneResponse basvuruYap(AboneBasvuruRequest request, String email) {
        Kullanici kullanici = kullaniciRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı."));
        Abone abone = Abone.builder()
                .kullanici(kullanici)
                .aboneNo(nextAboneNo("BSV-"))
                .adSoyad(request.adSoyad().trim())
                .tcNo(request.tcNo().trim())
                .telefon(request.telefon().trim())
                .adres(request.adres().trim())
                .aboneTipi(request.aboneTipi())
                .durum(AboneDurum.BEKLIYOR)
                .build();
        return toResponse(aboneRepository.save(abone));
    }

    @Transactional
    public AboneResponse onayla(Long id, AboneOnayRequest request) {
        Abone abone = findAbone(id);
        if (abone.getDurum() != AboneDurum.BEKLIYOR) {
            throw new BusinessException("Sadece onay bekleyen başvurular onaylanabilir.");
        }

        String aboneNo = request == null ? null : request.aboneNo();
        if (aboneNo == null || aboneNo.isBlank()) {
            aboneNo = nextAboneNo("ABN-");
        } else {
            aboneNo = aboneNo.trim();
            if (aboneRepository.existsByAboneNo(aboneNo)) {
                throw new ConflictException("Bu abone numarası zaten kayıtlı.");
            }
        }

        abone.setAboneNo(aboneNo);
        abone.setDurum(AboneDurum.AKTIF);
        abone.setRedNedeni(null);
        Abone onaylananAbone = aboneRepository.save(abone);
        bildirimService.kullaniciyaBildirimOlustur(
                abone.getKullanici(),
                "Abonelik Başvurunuz Onaylandı",
                "Abonelik başvurunuz onaylandı. Abone numaranız: " + aboneNo,
                BildirimTuru.GENEL
        );
        return toResponse(onaylananAbone);
    }

    @Transactional
    public AboneResponse reddet(Long id, AboneRedRequest request) {
        Abone abone = findAbone(id);
        if (abone.getDurum() != AboneDurum.BEKLIYOR) {
            throw new BusinessException("Sadece onay bekleyen başvurular reddedilebilir.");
        }

        String redNedeni = request.redNedeni().trim();
        abone.setDurum(AboneDurum.REDDEDILDI);
        abone.setRedNedeni(redNedeni);
        Abone reddedilenAbone = aboneRepository.save(abone);
        bildirimService.kullaniciyaBildirimOlustur(
                abone.getKullanici(),
                "Abonelik Başvurunuz Reddedildi",
                "Abonelik başvurunuz reddedildi. Red nedeni: " + redNedeni,
                BildirimTuru.GENEL
        );
        return toResponse(reddedilenAbone);
    }

    public List<AboneResponse> getAll() {
        return aboneRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public AboneResponse getById(Long id) {
        return toResponse(findAbone(id));
    }

    public List<AboneResponse> getMyAboneler(String email) {
        return aboneRepository.findByKullaniciEmail(email).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public AboneResponse update(Long id, AboneUpdateRequest request) {
        Abone abone = findAbone(id);
        String aboneNo = request.aboneNo().trim();
        if (!abone.getAboneNo().equals(aboneNo)
                && aboneRepository.existsByAboneNoAndIdNot(aboneNo, id)) {
            throw new ConflictException("Bu abone numarası zaten kayıtlı.");
        }

        abone.setKullanici(findKullanici(request.kullaniciId()));
        abone.setAboneNo(aboneNo);
        abone.setAdSoyad(request.adSoyad());
        abone.setTcNo(request.tcNo());
        abone.setTelefon(request.telefon());
        abone.setAdres(request.adres());
        abone.setAboneTipi(request.aboneTipi());
        return toResponse(aboneRepository.save(abone));
    }

    @Transactional
    public void delete(Long id) {
        aboneRepository.delete(findAbone(id));
    }

    private Abone findAbone(Long id) {
        return aboneRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Abone bulunamadı."));
    }

    private Kullanici findKullanici(Long kullaniciId) {
        return kullaniciRepository.findById(kullaniciId)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı."));
    }

    private String nextAboneNo(String prefix) {
        int nextNumber = aboneRepository.findAll().stream()
                .map(Abone::getAboneNo)
                .filter(Objects::nonNull)
                .filter(aboneNo -> aboneNo.startsWith(prefix))
                .mapToInt(aboneNo -> numericSuffix(aboneNo, prefix))
                .max()
                .orElse(1000) + 1;
        String candidate = prefix + nextNumber;
        while (aboneRepository.existsByAboneNo(candidate)) {
            candidate = prefix + ++nextNumber;
        }
        return candidate;
    }

    private int numericSuffix(String aboneNo, String prefix) {
        try {
            return Integer.parseInt(aboneNo.substring(prefix.length()));
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    private AboneResponse toResponse(Abone abone) {
        Kullanici kullanici = abone.getKullanici();
        return new AboneResponse(
                abone.getId(),
                kullanici.getId(),
                kullanici.getEmail(),
                abone.getAboneNo(),
                abone.getAdSoyad(),
                abone.getTcNo(),
                abone.getTelefon(),
                abone.getAdres(),
                abone.getAboneTipi(),
                abone.getDurum(),
                abone.getRedNedeni()
        );
    }
}
