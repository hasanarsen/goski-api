package com.goski.api.service;

import com.goski.api.dto.request.TarifeCreateRequest;
import com.goski.api.dto.request.TarifeKademeRequest;
import com.goski.api.dto.response.TarifeKademeResponse;
import com.goski.api.dto.response.TarifeResponse;
import com.goski.api.entity.Tarife;
import com.goski.api.entity.TarifeKademe;
import com.goski.api.exception.BusinessException;
import com.goski.api.exception.ResourceNotFoundException;
import com.goski.api.repository.TarifeKademeRepository;
import com.goski.api.repository.TarifeRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TarifeService {

    private final TarifeRepository tarifeRepository;
    private final TarifeKademeRepository tarifeKademeRepository;

    @Cacheable("tarifeler")
    public List<TarifeResponse> getAll() {
        return tarifeRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public TarifeResponse getById(Long id) {
        return toResponse(findTarife(id));
    }

    @Transactional
    @CacheEvict(value = "tarifeler", allEntries = true)
    public TarifeResponse create(TarifeCreateRequest request) {
        validateValidityPeriod(request);
        Tarife tarife = Tarife.builder()
                .ad(request.ad().trim())
                .aboneTipi(request.aboneTipi())
                .gecerlilikBaslangic(request.gecerlilikBaslangic())
                .gecerlilikBitis(request.gecerlilikBitis())
                .sabitBedel(request.sabitBedel())
                .build();
        return toResponse(tarifeRepository.save(tarife));
    }

    @Transactional
    @CacheEvict(value = "tarifeler", allEntries = true)
    public TarifeResponse update(Long id, TarifeCreateRequest request) {
        validateValidityPeriod(request);
        Tarife tarife = findTarife(id);
        tarife.setAd(request.ad().trim());
        tarife.setAboneTipi(request.aboneTipi());
        tarife.setGecerlilikBaslangic(request.gecerlilikBaslangic());
        tarife.setGecerlilikBitis(request.gecerlilikBitis());
        tarife.setSabitBedel(request.sabitBedel());
        return toResponse(tarifeRepository.save(tarife));
    }

    @Transactional
    @CacheEvict(value = "tarifeler", allEntries = true)
    public TarifeKademeResponse addKademe(Long tarifeId, TarifeKademeRequest request) {
        if (request.ustLimitM3() != null
                && request.ustLimitM3().compareTo(request.altLimitM3()) <= 0) {
            throw new BusinessException("Kademe üst limiti alt limitinden büyük olmalıdır.");
        }

        Tarife tarife = findTarife(tarifeId);
        boolean duplicateAltLimit = tarifeKademeRepository
                .findByTarifeIdOrderByAltLimitM3Asc(tarifeId).stream()
                .anyMatch(kademe -> kademe.getAltLimitM3().compareTo(request.altLimitM3()) == 0);
        if (duplicateAltLimit) {
            throw new BusinessException("Bu tarife için aynı alt limitte bir kademe zaten kayıtlı.");
        }

        TarifeKademe kademe = TarifeKademe.builder()
                .tarife(tarife)
                .altLimitM3(request.altLimitM3())
                .ustLimitM3(request.ustLimitM3())
                .birimFiyat(request.birimFiyat())
                .build();
        return toKademeResponse(tarifeKademeRepository.save(kademe));
    }

    private Tarife findTarife(Long id) {
        return tarifeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tarife bulunamadı."));
    }

    private void validateValidityPeriod(TarifeCreateRequest request) {
        if (request.gecerlilikBitis() != null
                && request.gecerlilikBitis().isBefore(request.gecerlilikBaslangic())) {
            throw new BusinessException("Tarife geçerlilik bitiş tarihi başlangıç tarihinden önce olamaz.");
        }
    }

    private TarifeResponse toResponse(Tarife tarife) {
        List<TarifeKademeResponse> kademeler = tarifeKademeRepository
                .findByTarifeIdOrderByAltLimitM3Asc(tarife.getId()).stream()
                .map(this::toKademeResponse)
                .toList();
        return new TarifeResponse(
                tarife.getId(),
                tarife.getAd(),
                tarife.getAboneTipi(),
                tarife.getGecerlilikBaslangic(),
                tarife.getGecerlilikBitis(),
                tarife.getSabitBedel(),
                kademeler
        );
    }

    private TarifeKademeResponse toKademeResponse(TarifeKademe kademe) {
        return new TarifeKademeResponse(
                kademe.getId(),
                kademe.getAltLimitM3(),
                kademe.getUstLimitM3(),
                kademe.getBirimFiyat()
        );
    }
}
