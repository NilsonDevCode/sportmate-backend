package com.sportmate.backend.operator.infrastructure.persistence.repository;

import com.sportmate.backend.operator.application.constant.OperatorConstant;
import com.sportmate.backend.operator.application.dto.OperatorAuditDto;
import com.sportmate.backend.operator.application.dto.OperatorMunicipalityDto;
import com.sportmate.backend.operator.application.dto.OperatorStatisticsDto;
import com.sportmate.backend.operator.application.dto.OperatorUserDto;
import com.sportmate.backend.operator.domain.enumeration.OperatorActionEnum;
import com.sportmate.backend.operator.domain.enumeration.OperatorOutcomeEnum;
import com.sportmate.backend.user.domain.enumeration.UserRoleEnum;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class OperatorRepository {

    private final JdbcTemplate jdbc;

    public OperatorRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void append(OperatorAuditDto entry) {
        jdbc.update(OperatorQueryConstant.INSERT_AUDIT, entry.id(), entry.actor(), entry.action().name(),
                entry.targetId(), entry.outcome().name(), Timestamp.from(entry.occurredAt()));
    }

    public List<OperatorAuditDto> audit(int page) {
        return jdbc.query(OperatorQueryConstant.LIST_AUDIT, (row, index) -> mapAudit(row),
                OperatorConstant.PAGE_SIZE, offset(page));
    }

    public List<OperatorUserDto> users(String email, int page) {
        return jdbc.query(OperatorQueryConstant.LIST_USERS, (row, index) -> mapUser(row),
                email, email, OperatorConstant.PAGE_SIZE, offset(page));
    }

    public List<OperatorMunicipalityDto> municipalities(String name) {
        return jdbc.query(OperatorQueryConstant.FIND_MUNICIPALITIES, (row, index) ->
                new OperatorMunicipalityDto(row.getLong(OperatorQueryConstant.ID),
                        row.getString(OperatorQueryConstant.OFFICIAL_NAME),
                        row.getString(OperatorQueryConstant.PROVINCE)), name, OperatorConstant.PAGE_SIZE);
    }

    public OperatorStatisticsDto statistics(Instant now) {
        Timestamp time = Timestamp.from(now);
        return Objects.requireNonNull(jdbc.queryForObject(OperatorQueryConstant.STATISTICS,
                (row, index) -> mapStatistics(row), time, time, time, time), OperatorConstant.MISSING_RESULT);
    }

    private int offset(int page) {
        if (page < OperatorConstant.FIRST_PAGE || page > OperatorConstant.MAX_PAGE) {
            throw new IllegalArgumentException(OperatorConstant.INVALID_PAGE);
        }
        return page * OperatorConstant.PAGE_SIZE;
    }

    private OperatorAuditDto mapAudit(ResultSet row) throws SQLException {
        return new OperatorAuditDto(row.getObject(OperatorQueryConstant.ID, UUID.class),
                row.getString(OperatorQueryConstant.ACTOR),
                OperatorActionEnum.valueOf(row.getString(OperatorQueryConstant.ACTION)),
                row.getString(OperatorQueryConstant.TARGET_ID),
                OperatorOutcomeEnum.valueOf(row.getString(OperatorQueryConstant.OUTCOME)),
                row.getTimestamp(OperatorQueryConstant.OCCURRED_AT).toInstant());
    }

    private OperatorUserDto mapUser(ResultSet row) throws SQLException {
        return new OperatorUserDto(row.getObject(OperatorQueryConstant.ID, UUID.class),
                row.getString(OperatorQueryConstant.EMAIL), row.getString(OperatorQueryConstant.FIRST_NAME),
                row.getString(OperatorQueryConstant.LAST_NAME),
                UserRoleEnum.valueOf(row.getString(OperatorQueryConstant.ROLE)),
                row.getBoolean(OperatorQueryConstant.ENABLED), row.getObject(OperatorQueryConstant.HALL_ID, UUID.class));
    }

    private OperatorStatisticsDto mapStatistics(ResultSet row) throws SQLException {
        return new OperatorStatisticsDto(row.getLong(OperatorQueryConstant.CITIZENS),
                row.getLong(OperatorQueryConstant.MUNICIPAL_ADMINS), row.getLong(OperatorQueryConstant.ENABLED_ACCOUNTS),
                row.getLong(OperatorQueryConstant.ACTIVE_HALLS), row.getLong(OperatorQueryConstant.SPORTS),
                row.getLong(OperatorQueryConstant.UPCOMING_EVENTS), row.getLong(OperatorQueryConstant.UPCOMING_REGISTRATIONS),
                row.getLong(OperatorQueryConstant.PENDING_RECONFIRMATIONS), row.getLong(OperatorQueryConstant.ACTIVE_SESSIONS),
                row.getLong(OperatorQueryConstant.PENDING_PUSH));
    }
}
