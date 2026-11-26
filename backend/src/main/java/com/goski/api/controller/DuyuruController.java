package com.goski.api.controller;

import com.goski.api.dto.request.DuyuruCreateRequest;
import com.goski.api.dto.request.DuyuruUpdateRequest;
import com.goski.api.dto.response.DuyuruResponse;
import com.goski.api.service.DuyuruService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/duyurular")
@RequiredArgsConstructor
public class DuyuruController {

    private final DuyuruService duyuruService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ABONE', 'PERSONEL', 'ADMIN')")
    public ResponseEntity<List<DuyuruResponse>> aktifDuyurulariGetir() {
        return ResponseEntity.ok(duyuruService.aktifDuyurulariGetir());
    }

    @GetMapping("/tumu")
    @PreAuthorize("hasAnyRole('ADMIN', 'PERSONEL')")
    public ResponseEntity<List<DuyuruResponse>> tumDuyurulariGetir() {
        return ResponseEntity.ok(duyuruService.tumDuyurulariGetir());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ABONE', 'PERSONEL', 'ADMIN')")
    public ResponseEntity<DuyuruResponse> duyuruGetir(@PathVariable Long id) {
        return ResponseEntity.ok(duyuruService.duyuruGetir(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PERSONEL')")
    public ResponseEntity<DuyuruResponse> duyuruOlustur(
            @Valid @RequestBody DuyuruCreateRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(duyuruService.duyuruOlustur(request, authentication.getName()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PERSONEL')")
    public ResponseEntity<DuyuruResponse> duyuruGuncelle(
            @PathVariable Long id,
            @Valid @RequestBody DuyuruUpdateRequest request
    ) {
        return ResponseEntity.ok(duyuruService.duyuruGuncelle(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PERSONEL')")
    public ResponseEntity<Void> duyuruSil(@PathVariable Long id) {
        duyuruService.duyuruSil(id);
        return ResponseEntity.noContent().build();
    }
}
