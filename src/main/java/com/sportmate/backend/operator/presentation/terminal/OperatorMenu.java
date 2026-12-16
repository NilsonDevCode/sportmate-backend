package com.sportmate.backend.operator.presentation.terminal;

import com.sportmate.backend.operator.application.service.OperatorAdministrationService;
import com.sportmate.backend.operator.presentation.constant.OperatorMenuConstant;
import com.sportmate.backend.townhall.application.dto.MunicipalStaffProvisionDto;
import com.sportmate.backend.townhall.application.dto.MunicipalStaffRequestDto;
import com.sportmate.backend.townhall.domain.enumeration.MunicipalManagementScopeEnum;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class OperatorMenu {

    private final OperatorAdministrationService administration;

    public OperatorMenu(OperatorAdministrationService administration) {
        this.administration = administration;
    }

    public void run(OperatorTerminal terminal) {
        terminal.print(OperatorMenuConstant.WARNING);
        try {
            while (Boolean.TRUE) {
                terminal.print(OperatorMenuConstant.MENU);
                if (!next(terminal)) {
                    return;
                }
            }
        } catch (OperatorInputClosedException closed) {
            // End of input exits without performing the incomplete command.
        }
    }

    private boolean next(OperatorTerminal terminal) {
        try {
            int option = Integer.parseInt(read(terminal, OperatorMenuConstant.OPTION));
            if (option == OperatorMenuConstant.EXIT) {
                return Boolean.FALSE;
            }
            dispatch(terminal, option);
        } catch (OperatorInputClosedException closed) {
            throw closed;
        } catch (IllegalArgumentException invalid) {
            terminal.print(OperatorMenuConstant.INVALID_INPUT);
        } catch (RuntimeException failure) {
            // Do not display exception messages that could contain credential or SQL data.
            terminal.print(OperatorMenuConstant.FAILED);
        }
        return Boolean.TRUE;
    }

    private void dispatch(OperatorTerminal terminal, int option) {
        switch (option) {
            case OperatorMenuConstant.REGISTER_HALL -> registerHall(terminal);
            case OperatorMenuConstant.LIST_HALLS -> printRows(terminal, administration.halls());
            case OperatorMenuConstant.RETIRE_HALL -> retireHall(terminal);
            case OperatorMenuConstant.CREATE_STAFF -> createStaff(terminal);
            case OperatorMenuConstant.UPDATE_STAFF -> updateStaff(terminal);
            case OperatorMenuConstant.DISABLE_STAFF -> changeStaff(terminal, Boolean.FALSE);
            case OperatorMenuConstant.DELETE_STAFF -> changeStaff(terminal, Boolean.TRUE);
            case OperatorMenuConstant.RESET_PASSWORD -> resetPassword(terminal);
            case OperatorMenuConstant.RESET_MFA -> resetMfa(terminal);
            case OperatorMenuConstant.LIST_USERS -> listUsers(terminal);
            case OperatorMenuConstant.DISABLE_USER -> disableUser(terminal);
            case OperatorMenuConstant.REVOKE_SESSIONS -> revokeSessions(terminal);
            case OperatorMenuConstant.STATISTICS -> terminal.print(administration.statistics().toString());
            case OperatorMenuConstant.AUDIT -> printRows(terminal, administration.audit(page(terminal)));
            default -> terminal.print(OperatorMenuConstant.UNKNOWN_OPTION);
        }
    }

    private void registerHall(OperatorTerminal terminal) {
        printRows(terminal, administration.municipalities(read(terminal, OperatorMenuConstant.MUNICIPALITY_QUERY)));
        long municipalityId = Long.parseLong(read(terminal, OperatorMenuConstant.MUNICIPALITY_ID));
        if (confirmed(terminal, OperatorMenuConstant.CONFIRM)) {
            terminal.print(administration.registerHall(municipalityId).toString());
        }
    }

    private void retireHall(OperatorTerminal terminal) {
        UUID hallId = hallId(terminal);
        if (confirmed(terminal, OperatorMenuConstant.CONFIRM)) {
            administration.retireHall(hallId);
            terminal.print(OperatorMenuConstant.DONE);
        }
    }

    private void createStaff(OperatorTerminal terminal) {
        UUID hallId = hallId(terminal);
        MunicipalStaffRequestDto request = staffRequest(terminal, hallId);
        if (confirmed(terminal, OperatorMenuConstant.CONFIRM_IDENTITY)) {
            MunicipalStaffProvisionDto created = administration.createStaff(hallId, request);
            terminal.print(safeDisplay(created.staff().toString()));
            showPassword(terminal, created.temporaryPassword());
        }
    }

    private void updateStaff(OperatorTerminal terminal) {
        UUID hallId = hallId(terminal);
        UUID userId = staffId(terminal, hallId);
        MunicipalStaffRequestDto request = staffRequest(terminal, hallId);
        if (confirmed(terminal, OperatorMenuConstant.CONFIRM_IDENTITY)) {
            terminal.print(safeDisplay(administration.updateStaff(hallId, userId, request).toString()));
        }
    }

    private void changeStaff(OperatorTerminal terminal, boolean delete) {
        UUID hallId = hallId(terminal);
        UUID userId = staffId(terminal, hallId);
        if (confirmed(terminal, OperatorMenuConstant.CONFIRM_IDENTITY)) {
            if (delete) {
                administration.deleteStaff(hallId, userId);
            } else {
                administration.disableStaff(hallId, userId);
            }
            terminal.print(OperatorMenuConstant.DONE);
        }
    }

    private void resetPassword(OperatorTerminal terminal) {
        UUID userId = userId(terminal);
        if (confirmed(terminal, OperatorMenuConstant.CONFIRM_IDENTITY)) {
            showPassword(terminal, administration.resetPassword(userId));
        }
    }

    private void resetMfa(OperatorTerminal terminal) {
        UUID userId = userId(terminal);
        if (confirmed(terminal, OperatorMenuConstant.CONFIRM_IDENTITY)) {
            administration.resetMfa(userId);
            terminal.print(OperatorMenuConstant.DONE);
        }
    }

    private void listUsers(OperatorTerminal terminal) {
        String email = read(terminal, OperatorMenuConstant.EMAIL_SEARCH);
        printRows(terminal, administration.users(email, page(terminal)));
    }

    private void disableUser(OperatorTerminal terminal) {
        UUID userId = userId(terminal);
        if (confirmed(terminal, OperatorMenuConstant.CONFIRM)) {
            administration.disableUser(userId);
            terminal.print(OperatorMenuConstant.DONE);
        }
    }

    private void revokeSessions(OperatorTerminal terminal) {
        UUID userId = userId(terminal);
        if (confirmed(terminal, OperatorMenuConstant.CONFIRM)) {
            administration.revokeSessions(userId);
            terminal.print(OperatorMenuConstant.DONE);
        }
    }

    private MunicipalStaffRequestDto staffRequest(OperatorTerminal terminal, UUID hallId) {
        String email = read(terminal, OperatorMenuConstant.EMAIL);
        String firstName = read(terminal, OperatorMenuConstant.FIRST_NAME);
        String lastName = read(terminal, OperatorMenuConstant.LAST_NAME);
        MunicipalManagementScopeEnum scope = scope(terminal);
        Long locality = scope == MunicipalManagementScopeEnum.LOCALITY ? locality(terminal, hallId) : null;
        return new MunicipalStaffRequestDto(email, firstName, lastName, scope, locality);
    }

    private MunicipalManagementScopeEnum scope(OperatorTerminal terminal) {
        return switch (Integer.parseInt(read(terminal, OperatorMenuConstant.SCOPE))) {
            case OperatorMenuConstant.MUNICIPALITY_SCOPE -> MunicipalManagementScopeEnum.MUNICIPALITY;
            case OperatorMenuConstant.LOCALITY_SCOPE -> MunicipalManagementScopeEnum.LOCALITY;
            default -> throw new IllegalArgumentException(OperatorMenuConstant.INVALID_INPUT);
        };
    }

    private Long locality(OperatorTerminal terminal, UUID hallId) {
        printRows(terminal, administration.localities(hallId));
        return Long.valueOf(read(terminal, OperatorMenuConstant.LOCALITY_ID));
    }

    private UUID hallId(OperatorTerminal terminal) {
        return UUID.fromString(read(terminal, OperatorMenuConstant.HALL_ID));
    }

    private UUID userId(OperatorTerminal terminal) {
        return UUID.fromString(read(terminal, OperatorMenuConstant.USER_ID));
    }

    private UUID staffId(OperatorTerminal terminal, UUID hallId) {
        printRows(terminal, administration.staff(hallId));
        return userId(terminal);
    }

    private int page(OperatorTerminal terminal) {
        return Integer.parseInt(read(terminal, OperatorMenuConstant.PAGE));
    }

    private boolean confirmed(OperatorTerminal terminal, String prompt) {
        boolean accepted = OperatorMenuConstant.CONFIRM_VALUE.equals(read(terminal, prompt));
        if (!accepted) {
            terminal.print(OperatorMenuConstant.CANCELLED);
        }
        return accepted;
    }

    private String read(OperatorTerminal terminal, String prompt) {
        String value = terminal.read(prompt);
        if (value == null) {
            throw new OperatorInputClosedException();
        }
        return value.strip();
    }

    private void printRows(OperatorTerminal terminal, List<?> rows) {
        if (rows.isEmpty()) {
            terminal.print(OperatorMenuConstant.EMPTY);
        }
        rows.forEach(row -> terminal.print(safeDisplay(row.toString())));
    }

    private String safeDisplay(String value) {
        return value.replaceAll(OperatorMenuConstant.CONTROL_CHARACTERS, OperatorMenuConstant.SAFE_REPLACEMENT);
    }

    private void showPassword(OperatorTerminal terminal, String temporary) {
        terminal.print(OperatorMenuConstant.TEMPORARY_PASSWORD + temporary);
    }
}
