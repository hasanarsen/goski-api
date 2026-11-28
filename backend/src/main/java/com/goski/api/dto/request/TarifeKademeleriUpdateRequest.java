package com.goski.api.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record TarifeKademeleriUpdateRequest(
        @NotEmpty(message = "En az bir kademe tanımlanmalıdır.")
        List<@Valid TarifeKademeRequest> kademeler
) {
}
