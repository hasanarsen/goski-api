package com.goski.api.service;

import com.goski.api.dto.request.SayacCreateRequest;
import com.goski.api.dto.request.SayacUpdateRequest;
import com.goski.api.dto.response.SayacResponse;
import com.goski.api.dto.response.TuketimNoktasiResponse;
import com.goski.api.entity.Abone;
import com.goski.api.entity.Okuma;
import com.goski.api.entity.Sayac;
import com.goski.api.entity.enums.AboneDurum;
import com.goski.api.exception.BusinessException;
import com.goski.api.exception.ConflictException;
import com.goski.api.exception.ResourceNotFoundException;
import com.goski.api.repository.AboneRepository;
import com.goski.api.repository.OkumaRepository;
import com.goski.api.repository.SayacRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SayacService {

    private final SayacRepository sayacRepository;
    private final AboneRepository aboneRepository;
    private final OkumaRepository okumaRepository;

    @Transactional
    public SayacResponse create(SayacCreateRequest request) {
        String seriNo = request.seriNo().trim();
        if (sayacRepository.existsBySeriNo(seriNo)) {
            throw new ConflictException("Bu seri numarasına sahip sayaç zaten kayıtlı.");
        }

        Abone abone = findAbone(request.aboneId());
        if (abone.getDurum() != AboneDurum.AKTIF) {
            throw new BusinessException("Sadece aktif abonelere sayaç bağlanabilir.");
        }
        Sayac sayac = Sayac.builder()
                .abone(abone)
                .seriNo(seriNo)
                .konum(request.konum())
                .kurulumTarihi(request.kurulumTarihi())
                .durum(request.durum())
                .kacakSuphesi(false)
                .build();
        return toResponse(sayacRepository.save(sayac));
    }

    public List<SayacResponse> getAll() {
        return sayacRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public List<SayacResponse> getByAboneId(Long aboneId) {
        findAbone(aboneId);
        return sayacRepository.findByAboneId(aboneId).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<SayacResponse> getMySayaclar(String email) {
        return sayacRepository.findByAboneKullaniciEmail(email).stream()
                .map(this::toResponse)
                .toList();
    }

    public SayacResponse getById(Long id, String requesterEmail, boolean isStaff) {
        Sayac sayac = findSayac(id);
        if (!isStaff && !sayac.getAbone().getKullanici().getEmail().equals(requesterEmail)) {
            throw new AccessDeniedException("Bu sayacı görüntüleme yetkiniz yok.");
        }
        return toResponse(sayac);
    }

    @Transactional(readOnly = true)
    public List<TuketimNoktasiResponse> getTuketimGrafigi(
            Long sayacId,
            LocalDate baslangic,
            LocalDate bitis,
            String requesterEmail,
            boolean isStaff
    ) {
        if (baslangic != null && bitis != null && bitis.isBefore(baslangic)) {
            throw new BusinessException("Bitiş tarihi başlangıç tarihinden önce olamaz.");
        }

        Sayac sayac = findSayac(sayacId);
        if (!isStaff && !sayac.getAbone().getKullanici().getEmail().equals(requesterEmail)) {
            throw new AccessDeniedException("Bu sayacın tüketim bilgilerini görüntüleme yetkiniz yok.");
        }

        List<Okuma> okumalar = okumaRepository.findBySayacIdOrderByOkumaZamaniAsc(sayacId);
        List<TuketimNoktasiResponse> noktalar = new ArrayList<>(okumalar.size());
        BigDecimal oncekiEndeks = null;
        for (Okuma okuma : okumalar) {
            BigDecimal tuketimM3 = oncekiEndeks == null
                    ? BigDecimal.ZERO
                    : okuma.getDegerM3().subtract(oncekiEndeks).setScale(3);
            noktalar.add(new TuketimNoktasiResponse(
                    okuma.getOkumaZamani(),
                    okuma.getOkumaZamani().toLocalDate().toString(),
                    okuma.getDegerM3(),
                    tuketimM3
            ));
            oncekiEndeks = okuma.getDegerM3();
        }

        return noktalar.stream()
                .filter(nokta -> {
                    LocalDate okumaTarihi = nokta.okumaZamani().toLocalDate();
                    return (baslangic == null || !okumaTarihi.isBefore(baslangic))
                            && (bitis == null || !okumaTarihi.isAfter(bitis));
                })
                .toList();
    }

    @Transactional
    public SayacResponse update(Long id, SayacUpdateRequest request) {
        Sayac sayac = findSayac(id);
        String seriNo = request.seriNo().trim();
        if (sayacRepository.existsBySeriNoAndIdNot(seriNo, id)) {
            throw new ConflictException("Bu seri numarasına sahip sayaç zaten kayıtlı.");
        }

        sayac.setSeriNo(seriNo);
        sayac.setKonum(request.konum());
        sayac.setKurulumTarihi(request.kurulumTarihi());
        sayac.setDurum(request.durum());
        return toResponse(sayacRepository.save(sayac));
    }

    @Transactional
    public SayacResponse kacakSuphesiTemizle(Long id) {
        Sayac sayac = findSayac(id);
        sayac.setKacakSuphesi(false);
        return toResponse(sayacRepository.save(sayac));
    }

    @Transactional
    public void delete(Long id) {
        sayacRepository.delete(findSayac(id));
    }

    private Sayac findSayac(Long id) {
        return sayacRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sayaç bulunamadı."));
    }

    private Abone findAbone(Long id) {
        return aboneRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Abone bulunamadı."));
    }

    private SayacResponse toResponse(Sayac sayac) {
        Abone abone = sayac.getAbone();
        return new SayacResponse(
                sayac.getId(),
                abone.getId(),
                abone.getAboneNo(),
                abone.getAdSoyad(),
                sayac.getSeriNo(),
                sayac.getKonum(),
                sayac.getKurulumTarihi(),
                sayac.getDurum(),
                sayac.getKacakSuphesi()
        );
    }
}
