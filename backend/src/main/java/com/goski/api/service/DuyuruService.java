package com.goski.api.service;

import com.goski.api.dto.request.DuyuruCreateRequest;
import com.goski.api.dto.request.DuyuruUpdateRequest;
import com.goski.api.dto.response.DuyuruResponse;
import com.goski.api.entity.Duyuru;
import com.goski.api.exception.BusinessException;
import com.goski.api.exception.ResourceNotFoundException;
import com.goski.api.repository.DuyuruRepository;
import com.goski.api.repository.KullaniciRepository;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class DuyuruService {

    private final DuyuruRepository duyuruRepository;
    private final KullaniciRepository kullaniciRepository;

    @Cacheable("duyurular")
    public List<DuyuruResponse> aktifDuyurulariGetir() {
        log.info("Duyuru önbellek kaybı; yayındaki duyurular veritabanından getiriliyor.");
        return duyuruRepository.findByYayindaTrueOrderByBaslangicZamaniDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    public List<DuyuruResponse> tumDuyurulariGetir() {
        return duyuruRepository.findAllByOrderByBaslangicZamaniDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    public DuyuruResponse duyuruGetir(Long id) {
        return toResponse(findDuyuru(id));
    }

    @Transactional
    @CacheEvict(value = "duyurular", allEntries = true)
    public DuyuruResponse duyuruOlustur(DuyuruCreateRequest request, String yayinlayanEmail) {
        validateTimePeriod(request.baslangicZamani(), request.bitisZamani());
        var yayinlayan = kullaniciRepository.findByEmail(yayinlayanEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Duyuruyu yayımlayan kullanıcı bulunamadı."));
        Duyuru duyuru = Duyuru.builder()
                .yayinlayan(yayinlayan)
                .baslik(request.baslik().trim())
                .icerik(request.icerik().trim())
                .tur(request.tur())
                .baslangicZamani(request.baslangicZamani())
                .bitisZamani(request.bitisZamani())
                .yayinda(request.yayinda())
                .build();
        return toResponse(duyuruRepository.save(duyuru));
    }

    @Transactional
    @CacheEvict(value = "duyurular", allEntries = true)
    public DuyuruResponse duyuruGuncelle(Long id, DuyuruUpdateRequest request) {
        validateTimePeriod(request.baslangicZamani(), request.bitisZamani());
        Duyuru duyuru = findDuyuru(id);
        duyuru.setBaslik(request.baslik().trim());
        duyuru.setIcerik(request.icerik().trim());
        duyuru.setTur(request.tur());
        duyuru.setBaslangicZamani(request.baslangicZamani());
        duyuru.setBitisZamani(request.bitisZamani());
        duyuru.setYayinda(request.yayinda());
        return toResponse(duyuruRepository.save(duyuru));
    }

    @Transactional
    @CacheEvict(value = "duyurular", allEntries = true)
    public void duyuruSil(Long id) {
        duyuruRepository.delete(findDuyuru(id));
    }

    private Duyuru findDuyuru(Long id) {
        return duyuruRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Duyuru bulunamadı."));
    }

    private void validateTimePeriod(
            OffsetDateTime baslangicZamani,
            OffsetDateTime bitisZamani
    ) {
        if (bitisZamani != null && bitisZamani.isBefore(baslangicZamani)) {
            throw new BusinessException("Duyuru bitiş zamanı başlangıç zamanından önce olamaz.");
        }
    }

    private DuyuruResponse toResponse(Duyuru duyuru) {
        return new DuyuruResponse(
                duyuru.getId(),
                duyuru.getBaslik(),
                duyuru.getIcerik(),
                duyuru.getTur(),
                duyuru.getBaslangicZamani(),
                duyuru.getBitisZamani(),
                duyuru.getYayinda(),
                duyuru.getYayinlayan().getEmail()
        );
    }
}
