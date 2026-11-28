package com.goski.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AboneRedRequest(
        @NotBlank @Size(max = 500) String redNedeni
) {
}
