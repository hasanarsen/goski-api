package com.goski.api.dto.request;

import com.goski.api.entity.enums.Rol;
import jakarta.validation.constraints.NotNull;

public record KullaniciRolUpdateRequest(
        @NotNull Rol rol
) {
}
