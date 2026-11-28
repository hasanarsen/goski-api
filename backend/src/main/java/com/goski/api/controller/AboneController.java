package com.goski.api.controller;

import com.goski.api.dto.request.AboneCreateRequest;
import com.goski.api.dto.request.AboneBasvuruRequest;
import com.goski.api.dto.request.AboneOnayRequest;
import com.goski.api.dto.request.AboneRedRequest;
import com.goski.api.dto.request.AboneUpdateRequest;
import com.goski.api.dto.response.AboneResponse;
import com.goski.api.service.AboneService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/aboneler")
@RequiredArgsConstructor
public class AboneController {

    private final AboneService aboneService;

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('ABONE', 'PERSONEL', 'ADMIN')")
    public ResponseEntity<List<AboneResponse>> getMyAboneler(Authentication authentication) {
        return ResponseEntity.ok(aboneService.getMyAboneler(authentication.getName()));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('PERSONEL', 'ADMIN')")
    public ResponseEntity<List<AboneResponse>> getAll() {
        return ResponseEntity.ok(aboneService.getAll());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('PERSONEL', 'ADMIN')")
    public ResponseEntity<AboneResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(aboneService.getById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('PERSONEL', 'ADMIN')")
    public ResponseEntity<AboneResponse> create(@Valid @RequestBody AboneCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(aboneService.create(request));
    }

    @PostMapping("/basvuru")
    @PreAuthorize("hasAnyRole('ABONE', 'PERSONEL', 'ADMIN')")
    public ResponseEntity<AboneResponse> basvuruYap(
            @Valid @RequestBody AboneBasvuruRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(aboneService.basvuruYap(request, authentication.getName()));
    }

    @PatchMapping("/{id}/onayla")
    @PreAuthorize("hasAnyRole('PERSONEL', 'ADMIN')")
    public ResponseEntity<AboneResponse> onayla(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) AboneOnayRequest request
    ) {
        return ResponseEntity.ok(aboneService.onayla(id, request));
    }

    @PatchMapping("/{id}/reddet")
    @PreAuthorize("hasAnyRole('PERSONEL', 'ADMIN')")
    public ResponseEntity<AboneResponse> reddet(
            @PathVariable Long id,
            @Valid @RequestBody AboneRedRequest request
    ) {
        return ResponseEntity.ok(aboneService.reddet(id, request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('PERSONEL', 'ADMIN')")
    public ResponseEntity<AboneResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody AboneUpdateRequest request
    ) {
        return ResponseEntity.ok(aboneService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        aboneService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
