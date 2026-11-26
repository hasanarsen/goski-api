package com.goski.api.controller;

import com.goski.api.dto.request.SayacCreateRequest;
import com.goski.api.dto.request.SayacUpdateRequest;
import com.goski.api.dto.response.SayacResponse;
import com.goski.api.dto.response.TuketimNoktasiResponse;
import com.goski.api.service.SayacService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sayaclar")
@RequiredArgsConstructor
public class SayacController {

    private final SayacService sayacService;

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('ABONE', 'PERSONEL', 'ADMIN')")
    public ResponseEntity<List<SayacResponse>> getMySayaclar(Authentication authentication) {
        return ResponseEntity.ok(sayacService.getMySayaclar(authentication.getName()));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('PERSONEL', 'ADMIN')")
    public ResponseEntity<List<SayacResponse>> getAll() {
        return ResponseEntity.ok(sayacService.getAll());
    }

    @GetMapping("/abone/{aboneId}")
    @PreAuthorize("hasAnyRole('PERSONEL', 'ADMIN')")
    public ResponseEntity<List<SayacResponse>> getByAboneId(@PathVariable Long aboneId) {
        return ResponseEntity.ok(sayacService.getByAboneId(aboneId));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ABONE', 'PERSONEL', 'ADMIN')")
    public ResponseEntity<SayacResponse> getById(
            @PathVariable Long id,
            Authentication authentication
    ) {
        boolean isStaff = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_PERSONEL")
                        || authority.getAuthority().equals("ROLE_ADMIN"));
        return ResponseEntity.ok(sayacService.getById(id, authentication.getName(), isStaff));
    }

    @GetMapping("/{id}/tuketim")
    @PreAuthorize("hasAnyRole('ABONE', 'PERSONEL', 'ADMIN')")
    public ResponseEntity<List<TuketimNoktasiResponse>> getTuketimGrafigi(
            @PathVariable Long id,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis,
            Authentication authentication
    ) {
        boolean isStaff = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_PERSONEL")
                        || authority.getAuthority().equals("ROLE_ADMIN"));
        return ResponseEntity.ok(sayacService.getTuketimGrafigi(
                id,
                baslangic,
                bitis,
                authentication.getName(),
                isStaff
        ));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('PERSONEL', 'ADMIN')")
    public ResponseEntity<SayacResponse> create(@Valid @RequestBody SayacCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(sayacService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('PERSONEL', 'ADMIN')")
    public ResponseEntity<SayacResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody SayacUpdateRequest request
    ) {
        return ResponseEntity.ok(sayacService.update(id, request));
    }

    @PatchMapping("/{id}/kacak-temizle")
    @PreAuthorize("hasAnyRole('PERSONEL', 'ADMIN')")
    public ResponseEntity<SayacResponse> kacakSuphesiTemizle(@PathVariable Long id) {
        return ResponseEntity.ok(sayacService.kacakSuphesiTemizle(id));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        sayacService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
