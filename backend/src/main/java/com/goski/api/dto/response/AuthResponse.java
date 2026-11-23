package com.goski.api.dto.response;

import com.goski.api.entity.enums.Rol;

public record AuthResponse(
        String token,
        String tokenType,
        Long userId,
        String email,
        Rol rol
) {
}
