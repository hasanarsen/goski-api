package com.goski.api.dto.request;

import jakarta.validation.constraints.NotNull;

public record KullaniciDurumUpdateRequest(
        @NotNull Boolean aktif
) {
}
