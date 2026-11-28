package com.goski.api.controller;

import com.goski.api.dto.request.OkumaCreateRequest;
import com.goski.api.dto.response.OkumaResponse;
import com.goski.api.service.OkumaService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/okumalar")
@RequiredArgsConstructor
public class OkumaController {

    private final OkumaService okumaService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PERSONEL')")
    public ResponseEntity<List<OkumaResponse>> getAll() {
        return ResponseEntity.ok(okumaService.getAll());
    }

    @GetMapping("/sayac/{sayacId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PERSONEL', 'ABONE')")
    public ResponseEntity<List<OkumaResponse>> getBySayacId(
            @PathVariable Long sayacId,
            Authentication authentication
    ) {
        boolean isStaff = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_PERSONEL")
                        || authority.getAuthority().equals("ROLE_ADMIN"));
        return ResponseEntity.ok(
                okumaService.getBySayacId(sayacId, authentication.getName(), isStaff)
        );
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PERSONEL')")
    public ResponseEntity<OkumaResponse> yeniOkumaEkle(
            @Valid @RequestBody OkumaCreateRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(okumaService.yeniOkumaEkle(request, authentication.getName()));
    }

    @PostMapping(value = "/toplu", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'PERSONEL')")
    public ResponseEntity<List<OkumaResponse>> topluOkumaYukle(
            @RequestParam("file") MultipartFile file,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(okumaService.topluOkumaYukle(file, authentication.getName()));
    }

    @GetMapping("/toplu/sablon")
    @PreAuthorize("hasAnyRole('ADMIN', 'PERSONEL')")
    public ResponseEntity<byte[]> topluOkumaSablonuIndir() {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"goski-okuma-sablonu.csv\"")
                .body(okumaService.topluOkumaSablonuOlustur());
    }
}
