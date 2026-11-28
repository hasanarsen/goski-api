package com.goski.api.dto.request;

import jakarta.validation.constraints.Size;

public record AboneOnayRequest(
        @Size(max = 50) String aboneNo
) {
}
