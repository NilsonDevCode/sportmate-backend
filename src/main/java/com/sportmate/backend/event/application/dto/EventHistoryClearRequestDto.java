package com.sportmate.backend.event.application.dto;

import com.sportmate.backend.event.domain.enumeration.EventHistoryScopeEnum;
import jakarta.validation.constraints.NotNull;

public record EventHistoryClearRequestDto(@NotNull EventHistoryScopeEnum scope) {
}
