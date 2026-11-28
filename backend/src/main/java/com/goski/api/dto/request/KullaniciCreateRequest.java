package com.goski.api.dto.request;

import com.goski.api.entity.enums.Rol;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record KullaniciCreateRequest(
        @NotBlank @Email String email,
        @NotBlank @Size(min = 6, max = 100) String sifre,
        @NotNull Rol rol
) {
}
