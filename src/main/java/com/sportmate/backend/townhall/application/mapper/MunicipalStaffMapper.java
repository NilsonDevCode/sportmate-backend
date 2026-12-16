package com.sportmate.backend.townhall.application.mapper;

import com.sportmate.backend.townhall.application.dto.MunicipalStaffDto;
import com.sportmate.backend.townhall.infrastructure.persistence.entity.TownHallMembershipEntity;
import com.sportmate.backend.user.infrastructure.persistence.entity.UserEntity;
import org.springframework.stereotype.Component;

/** Maps staff records without exposing credentials. */
@Component
public class MunicipalStaffMapper {

    public MunicipalStaffDto toDto(UserEntity user, TownHallMembershipEntity membership) {
        return new MunicipalStaffDto(user.getId(), membership.getTownHallId(), user.getEmail(),
                user.getFirstName(), user.getLastName(), membership.getManagementScope(),
                membership.getLocalityId(), user.isEnabled(), user.getMunicipalAccessState());
    }
}
