package com.sportmate.backend.event.application.dto;

import com.sportmate.backend.event.application.constant.EventConstant;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EventCancellationRequestDto(@NotBlank @Size(max = EventConstant.REASON_LENGTH) String reason) {
}
