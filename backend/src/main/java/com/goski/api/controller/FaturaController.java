package com.goski.api.controller;

import com.goski.api.dto.response.FaturaResponse;
import com.goski.api.dto.response.FaturaUretimResponse;
import com.goski.api.dto.response.OdemeResponse;
import com.goski.api.entity.enums.FaturaDurum;
import com.goski.api.service.FaturaExportService;
import com.goski.api.service.FaturaService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/faturalar")
@RequiredArgsConstructor
public class FaturaController {

    private final FaturaService faturaService;
    private final FaturaExportService faturaExportService;

    private static final MediaType EXCEL_MEDIA_TYPE = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    );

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

    @GetMapping("/{id}/pdf")
    @PreAuthorize("hasAnyRole('ADMIN', 'PERSONEL', 'ABONE')")
    public ResponseEntity<byte[]> faturaPdfIndir(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"goski-fatura-" + id + ".pdf\"")
                .body(faturaExportService.faturaPdfOlustur(id, authentication.getName()));
    }

    @GetMapping("/excel")
    @PreAuthorize("hasAnyRole('ADMIN', 'PERSONEL', 'ABONE')")
    public ResponseEntity<byte[]> faturalarExcelIndir(
            @RequestParam(required = false) FaturaDurum durum,
            Authentication authentication
    ) {
        return ResponseEntity.ok()
                .contentType(EXCEL_MEDIA_TYPE)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"goski-faturalar.xlsx\"")
                .body(faturaExportService.faturalarExcelOlustur(authentication.getName(), durum));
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
