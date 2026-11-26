package com.goski.api.controller;

import com.goski.api.dto.request.ArizaCreateRequest;
import com.goski.api.dto.response.ArizaResponse;
import com.goski.api.service.ArizaService;
import com.goski.api.service.RateLimitService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/arizalar")
@RequiredArgsConstructor
public class ArizaController {

    private final ArizaService arizaService;
    private final RateLimitService rateLimitService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PERSONEL', 'ABONE')")
    public ResponseEntity<List<ArizaResponse>> kullaniciArizalariniGetir(
            Authentication authentication
    ) {
        return ResponseEntity.ok(arizaService.kullaniciArizalariniGetir(authentication.getName()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PERSONEL', 'ABONE')")
    public ResponseEntity<ArizaResponse> arizaGetir(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(arizaService.arizaGetirYetkili(id, authentication.getName()));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PERSONEL', 'ABONE')")
    public ResponseEntity<ArizaResponse> arizaOlustur(
            @Valid @RequestBody ArizaCreateRequest request,
            Authentication authentication
    ) {
        String email = authentication.getName();
        rateLimitService.checkArizaRateLimit(email);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(arizaService.arizaOlustur(request, email));
    }

    @PatchMapping("/{id}/ata")
    @PreAuthorize("hasAnyRole('ADMIN', 'PERSONEL')")
    public ResponseEntity<ArizaResponse> personelAta(
            @PathVariable Long id,
            @RequestParam(required = false) Long personelId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                arizaService.personelAta(id, personelId, authentication.getName())
        );
    }

    @PatchMapping("/{id}/coz")
    @PreAuthorize("hasAnyRole('ADMIN', 'PERSONEL')")
    public ResponseEntity<ArizaResponse> arizaCoz(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(arizaService.arizaCoz(id, authentication.getName()));
    }
}
