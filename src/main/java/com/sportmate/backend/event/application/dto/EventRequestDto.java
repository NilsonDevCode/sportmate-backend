package com.sportmate.backend.event.application.dto;

import com.sportmate.backend.event.application.constant.EventConstant;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record EventRequestDto(
        @NotNull @Positive Long sportId,
        @NotNull @Positive Long municipalityId,
        @NotNull @Positive Long localityId,
        @NotBlank @Size(max = EventConstant.TITLE_LENGTH) String title,
        @NotBlank @Size(max = EventConstant.DESCRIPTION_LENGTH) String description,
        @NotBlank @Size(max = EventConstant.MAPS_URL_LENGTH) String mapsUrl,
        @NotNull @Min(EventConstant.MIN_CAPACITY) Integer capacity,
        @NotNull Instant startsAt,
        @NotNull Instant endsAt,
        @Size(max = EventConstant.REASON_LENGTH) String changeReason
) {
}
