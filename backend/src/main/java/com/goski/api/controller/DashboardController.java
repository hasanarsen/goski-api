package com.goski.api.controller;

import com.goski.api.dto.response.DashboardResponse;
import com.goski.api.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PERSONEL')")
    public ResponseEntity<DashboardResponse> dashboardGetir() {
        return ResponseEntity.ok(dashboardService.dashboardGetir());
    }
}
