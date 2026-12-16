package com.sportmate.backend.event.infrastructure.persistence.repository;

import com.sportmate.backend.event.application.dto.EventLocationDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class EventLocationRepository {

    private static final String LOCATION_QUERY = """
            SELECT m.name AS municipality_name, l.name AS locality_name, m.province_id
            FROM municipalities m JOIN localities l ON l.municipality_id = m.id
            WHERE m.id = ? AND l.id = ?
            """;
    private static final String MUNICIPALITY_NAME = "municipality_name";
    private static final String LOCALITY_NAME = "locality_name";
    private static final String PROVINCE_ID = "province_id";
    private static final long LAS_PALMAS = 35L;
    private static final long SANTA_CRUZ_DE_TENERIFE = 38L;
    private static final String CANARY_ZONE = "Atlantic/Canary";
    private static final String MAINLAND_ZONE = "Europe/Madrid";

    private final JdbcTemplate jdbc;

    public EventLocationRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public EventLocationDto find(Long municipalityId, Long localityId) {
        return jdbc.queryForObject(LOCATION_QUERY, (row, index) -> new EventLocationDto(
                row.getString(MUNICIPALITY_NAME), row.getString(LOCALITY_NAME), zone(row.getLong(PROVINCE_ID))),
                municipalityId, localityId);
    }

    private String zone(long provinceId) {
        return provinceId == LAS_PALMAS || provinceId == SANTA_CRUZ_DE_TENERIFE ? CANARY_ZONE : MAINLAND_ZONE;
    }
}
