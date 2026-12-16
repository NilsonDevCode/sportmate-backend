package com.sportmate.backend.townhall.infrastructure.persistence.repository;

/** Defines municipal catalogue projection queries. */
final class TownHallQueryConstant {

    static final String TOWN_HALL_ID_PARAMETER = "townHallId";
    private static final String DETAILS = """
            SELECT new com.sportmate.backend.townhall.application.dto.TownHallDto(
                t.id, m.id, m.ineCode, m.officialName, p.id, p.name, t.active)
            FROM TownHallEntity t, MunicipalityEntity m, ProvinceEntity p
            WHERE t.municipalityId = m.id AND m.provinceId = p.id
            """;
    private static final String ORDER_BY_NAME = " ORDER BY m.officialName, t.id";

    static final String FIND_DETAILS = DETAILS + " AND t.id = :" + TOWN_HALL_ID_PARAMETER;
    static final String LIST_ACTIVE_DETAILS = DETAILS + " AND t.active = true" + ORDER_BY_NAME;
    static final String LIST_ALL_DETAILS = DETAILS + ORDER_BY_NAME;

    static final String USER_ID_PARAMETER = "userId";
    static final String MUNICIPALITY_ID_PARAMETER = "municipalityId";
    static final String LOCALITY_ID_PARAMETER = "localityId";
    static final String ACTIVE_MEMBERSHIP = """
            SELECT membership FROM TownHallMembershipEntity membership, TownHallEntity hall
            WHERE membership.userId = :userId AND membership.townHallId = hall.id
            AND hall.active = true
            """;
    private static final String LOCALITIES = """
            SELECT new com.sportmate.backend.townhall.application.dto.MunicipalLocalityDto(
                locality.id, locality.name, locality.ineCode, locality.parentId, locality.kind)
            FROM LocalityEntity locality WHERE locality.municipalityId = :municipalityId
            """;
    private static final String ORDER_LOCALITIES = " ORDER BY locality.name, locality.id";
    static final String MUNICIPAL_LOCALITIES = LOCALITIES + ORDER_LOCALITIES;
    static final String ASSIGNED_LOCALITY = LOCALITIES + " AND locality.id = :localityId";

    private TownHallQueryConstant() {
        // no-op
    }
}
