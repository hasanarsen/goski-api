package com.goski.api.service;

import com.goski.api.dto.request.AboneCreateRequest;
import com.goski.api.dto.request.AboneUpdateRequest;
import com.goski.api.dto.response.AboneResponse;
import com.goski.api.entity.Abone;
import com.goski.api.entity.Kullanici;
import com.goski.api.exception.ConflictException;
import com.goski.api.exception.ResourceNotFoundException;
import com.goski.api.repository.AboneRepository;
import com.goski.api.repository.KullaniciRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AboneService {

    private final AboneRepository aboneRepository;
    private final KullaniciRepository kullaniciRepository;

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
                .build();
        return toResponse(aboneRepository.save(abone));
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
                abone.getAboneTipi()
        );
    }
}
