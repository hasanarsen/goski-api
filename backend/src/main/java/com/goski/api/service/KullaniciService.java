package com.goski.api.service;

import com.goski.api.dto.response.UserInfoResponse;
import com.goski.api.entity.Kullanici;
import com.goski.api.entity.enums.Rol;
import com.goski.api.repository.KullaniciRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class KullaniciService {

    private final KullaniciRepository kullaniciRepository;

    public List<UserInfoResponse> getAktifKullanicilar(Rol rol) {
        List<Kullanici> kullanicilar = rol == null
                ? kullaniciRepository.findByAktifTrueOrderByEmailAsc()
                : kullaniciRepository.findByRolAndAktifTrueOrderByEmailAsc(rol);
        return kullanicilar.stream()
                .map(kullanici -> new UserInfoResponse(
                        kullanici.getId(),
                        kullanici.getEmail(),
                        kullanici.getRol(),
                        kullanici.getAktif(),
                        kullanici.getOlusturmaTarihi()
                ))
                .toList();
    }
}
