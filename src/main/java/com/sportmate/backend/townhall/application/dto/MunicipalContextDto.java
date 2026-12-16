package com.sportmate.backend.townhall.application.dto;

import com.sportmate.backend.townhall.domain.enumeration.MunicipalManagementScopeEnum;
import java.util.List;

/** Server-authorized context used by the desktop client to build its filters. */
public record MunicipalContextDto(TownHallDto townHall, MunicipalManagementScopeEnum managementScope,
        Long assignedLocalityId, List<MunicipalLocalityDto> localities) {

    public MunicipalContextDto {
        localities = List.copyOf(localities);
    }
}
