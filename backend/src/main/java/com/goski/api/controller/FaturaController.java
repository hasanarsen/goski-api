package com.goski.api.controller;

import com.goski.api.dto.response.FaturaResponse;
import com.goski.api.dto.response.FaturaUretimResponse;
import com.goski.api.dto.response.OdemeResponse;
import com.goski.api.service.FaturaService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/faturalar")
@RequiredArgsConstructor
public class FaturaController {

    private final FaturaService faturaService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PERSONEL', 'ABONE')")
    public ResponseEntity<List<FaturaResponse>> kullaniciFaturalariniGetir(
            Authentication authentication
    ) {
        return ResponseEntity.ok(faturaService.kullaniciFaturalariniGetir(authentication.getName()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PERSONEL', 'ABONE')")
    public ResponseEntity<FaturaResponse> faturaGetir(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(faturaService.faturaGetirYetkili(id, authentication.getName()));
    }

    @PostMapping("/olustur/{sayacId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PERSONEL')")
    public ResponseEntity<FaturaResponse> sayacIcinFaturaOlustur(@PathVariable Long sayacId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(faturaService.sayacIcinFaturaOlustur(sayacId));
    }

    @PostMapping("/toplu-uret")
    @PreAuthorize("hasAnyRole('ADMIN', 'PERSONEL')")
    public ResponseEntity<FaturaUretimResponse> tumAktifSayaclarIcinFaturaUret() {
        return ResponseEntity.ok(
                new FaturaUretimResponse(faturaService.tumAktifSayaclarIcinFaturaUret())
        );
    }

    @PostMapping("/{id}/ode")
    @PreAuthorize("hasAnyRole('ADMIN', 'PERSONEL', 'ABONE')")
    public ResponseEntity<OdemeResponse> faturaOde(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(faturaService.faturaOde(id, authentication.getName()));
    }
}
