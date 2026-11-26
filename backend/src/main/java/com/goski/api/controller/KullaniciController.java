package com.goski.api.controller;

import com.goski.api.dto.response.UserInfoResponse;
import com.goski.api.entity.enums.Rol;
import com.goski.api.service.KullaniciService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/kullanicilar")
@RequiredArgsConstructor
public class KullaniciController {

    private final KullaniciService kullaniciService;

    @GetMapping
    @PreAuthorize("hasAnyRole('PERSONEL', 'ADMIN')")
    public ResponseEntity<List<UserInfoResponse>> getAktifKullanicilar(
            @RequestParam(required = false) Rol rol
    ) {
        return ResponseEntity.ok(kullaniciService.getAktifKullanicilar(rol));
    }
}
