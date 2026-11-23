package com.goski.api.dto.response;

import com.goski.api.entity.enums.Rol;
import java.time.OffsetDateTime;

public record UserInfoResponse(
        Long id,
        String email,
        Rol rol,
        Boolean aktif,
        OffsetDateTime olusturmaTarihi
) {
}
