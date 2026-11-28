package com.goski.api.controller;

import com.goski.api.dto.request.BildirimCreateRequest;
import com.goski.api.dto.request.FcmTokenRequest;
import com.goski.api.dto.response.BildirimResponse;
import com.goski.api.dto.response.OkunmamisBildirimSayisiResponse;
import com.goski.api.service.BildirimService;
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
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bildirimler")
@RequiredArgsConstructor
public class BildirimController {

    private final BildirimService bildirimService;

    @GetMapping("/benimkiler")
    @PreAuthorize("hasAnyRole('ABONE', 'PERSONEL', 'ADMIN')")
    public ResponseEntity<List<BildirimResponse>> benimBildirimlerim(Authentication authentication) {
        return ResponseEntity.ok(bildirimService.benimBildirimlerim(authentication.getName()));
    }

    @GetMapping("/okunmamis-sayisi")
    @PreAuthorize("hasAnyRole('ABONE', 'PERSONEL', 'ADMIN')")
    public ResponseEntity<OkunmamisBildirimSayisiResponse> okunmamisSayisi(Authentication authentication) {
        return ResponseEntity.ok(bildirimService.okunmamisSayisi(authentication.getName()));
    }

    @PatchMapping("/{id}/okundu")
    @PreAuthorize("hasAnyRole('ABONE', 'PERSONEL', 'ADMIN')")
    public ResponseEntity<BildirimResponse> okunduIsaretle(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(bildirimService.okunduIsaretle(id, authentication.getName()));
    }

    @PatchMapping("/tumunu-oku")
    @PreAuthorize("hasAnyRole('ABONE', 'PERSONEL', 'ADMIN')")
    public ResponseEntity<Void> tumunuOkunduIsaretle(Authentication authentication) {
        bildirimService.tumunuOkunduIsaretle(authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PERSONEL')")
    public ResponseEntity<List<BildirimResponse>> bildirimGonder(
            @Valid @RequestBody BildirimCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bildirimService.bildirimGonder(request));
    }

    @PostMapping("/fcm-token")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> fcmTokenKaydet(
            @Valid @RequestBody FcmTokenRequest request,
            Authentication authentication
    ) {
        bildirimService.fcmTokenKaydet(authentication.getName(), request.token());
        return ResponseEntity.noContent().build();
    }
}
