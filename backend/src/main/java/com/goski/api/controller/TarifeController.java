package com.goski.api.controller;

import com.goski.api.dto.request.TarifeCreateRequest;
import com.goski.api.dto.request.TarifeKademeRequest;
import com.goski.api.dto.request.TarifeKademeleriUpdateRequest;
import com.goski.api.dto.response.TarifeKademeResponse;
import com.goski.api.dto.response.TarifeResponse;
import com.goski.api.service.TarifeService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tarifeler")
@RequiredArgsConstructor
public class TarifeController {

    private final TarifeService tarifeService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ABONE', 'PERSONEL', 'ADMIN')")
    public ResponseEntity<List<TarifeResponse>> getAll() {
        return ResponseEntity.ok(tarifeService.getAll());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ABONE', 'PERSONEL', 'ADMIN')")
    public ResponseEntity<TarifeResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(tarifeService.getById(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TarifeResponse> create(@Valid @RequestBody TarifeCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tarifeService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TarifeResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody TarifeCreateRequest request
    ) {
        return ResponseEntity.ok(tarifeService.update(id, request));
    }

    @PutMapping("/{id}/kademeler")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TarifeResponse> replaceKademeler(
            @PathVariable Long id,
            @Valid @RequestBody TarifeKademeleriUpdateRequest request
    ) {
        return ResponseEntity.ok(tarifeService.replaceKademeler(id, request));
    }

    @PostMapping("/{id}/kademeler")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TarifeKademeResponse> addKademe(
            @PathVariable Long id,
            @Valid @RequestBody TarifeKademeRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tarifeService.addKademe(id, request));
    }
}
