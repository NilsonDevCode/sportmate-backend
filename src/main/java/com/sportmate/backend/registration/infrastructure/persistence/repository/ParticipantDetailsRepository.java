package com.sportmate.backend.registration.infrastructure.persistence.repository;

import com.sportmate.backend.registration.application.dto.ParticipantDetailsDto;
import com.sportmate.backend.registration.application.dto.RegistrationPageDto;
import com.sportmate.backend.registration.domain.enumeration.RegistrationStatusEnum;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ParticipantDetailsRepository {

    private static final String ACTIVE = """
            FROM event_registrations r JOIN users u ON u.id = r.user_id
            LEFT JOIN municipalities m ON m.id = u.municipality_id
            LEFT JOIN localities l ON l.id = u.locality_id AND l.municipality_id = u.municipality_id
            WHERE r.event_id = ? AND r.status IN ('CONFIRMED','PENDING_RECONFIRMATION')
            """;
    private static final String LIST = """
            SELECT r.id AS registration_id,u.first_name,u.last_name,m.name AS municipality_name,
                l.name AS locality_name,r.status,(? AND u.id <> ?) AS can_expel
            """ + ACTIVE + " ORDER BY r.registered_at,r.id LIMIT ? OFFSET ?";
    private static final String COUNT = "SELECT count(*) " + ACTIVE;
    private static final String REGISTRATION_ID = "registration_id";
    private static final String FIRST_NAME = "first_name";
    private static final String LAST_NAME = "last_name";
    private static final String MUNICIPALITY_NAME = "municipality_name";
    private static final String LOCALITY_NAME = "locality_name";
    private static final String STATUS = "status";
    private static final String CAN_EXPEL = "can_expel";

    private final JdbcTemplate jdbc;

    public ParticipantDetailsRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public RegistrationPageDto<ParticipantDetailsDto> list(UUID eventId, UUID actorId, boolean open, PageRequest page) {
        List<ParticipantDetailsDto> items = jdbc.query(LIST, (row, index) -> map(row), open, actorId,
                eventId, page.getPageSize(), page.getOffset());
        long total = jdbc.queryForObject(COUNT, Long.class, eventId);
        int totalPages = Math.toIntExact(Math.ceilDiv(total, page.getPageSize()));
        return new RegistrationPageDto<>(items, page.getPageNumber(), totalPages, total);
    }

    private ParticipantDetailsDto map(ResultSet row) throws SQLException {
        return new ParticipantDetailsDto(row.getObject(REGISTRATION_ID, UUID.class), row.getString(FIRST_NAME),
                row.getString(LAST_NAME), row.getString(MUNICIPALITY_NAME), row.getString(LOCALITY_NAME),
                RegistrationStatusEnum.valueOf(row.getString(STATUS)), row.getBoolean(CAN_EXPEL));
    }
}
