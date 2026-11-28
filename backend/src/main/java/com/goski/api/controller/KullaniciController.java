package com.goski.api.controller;

import com.goski.api.dto.request.KullaniciCreateRequest;
import com.goski.api.dto.request.KullaniciDurumUpdateRequest;
import com.goski.api.dto.request.KullaniciRolUpdateRequest;
import com.goski.api.dto.response.UserInfoResponse;
import com.goski.api.entity.enums.Rol;
import com.goski.api.service.KullaniciService;
import java.util.List;
import jakarta.validation.Valid;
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
@RequestMapping("/api/kullanicilar")
@RequiredArgsConstructor
public class KullaniciController {

    private final KullaniciService kullaniciService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PERSONEL')")
    public ResponseEntity<List<UserInfoResponse>> getKullanicilar(
            @RequestParam(required = false) Rol rol,
            @RequestParam(required = false) String q,
            Authentication authentication
    ) {
        boolean includeInactive = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
        return ResponseEntity.ok(kullaniciService.getKullanicilar(rol, q, includeInactive));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserInfoResponse> create(@Valid @RequestBody KullaniciCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(kullaniciService.create(request));
    }

    @PatchMapping("/{id}/durum")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserInfoResponse> updateDurum(
            @PathVariable Long id,
            @Valid @RequestBody KullaniciDurumUpdateRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(kullaniciService.updateDurum(id, request, authentication.getName()));
    }

    @PatchMapping("/{id}/rol")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserInfoResponse> updateRol(
            @PathVariable Long id,
            @Valid @RequestBody KullaniciRolUpdateRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(kullaniciService.updateRol(id, request, authentication.getName()));
    }
}
