package com.sportmate.backend.operator.presentation.terminal;

import com.sportmate.backend.operator.application.service.OperatorAdministrationService;
import com.sportmate.backend.operator.presentation.constant.OperatorMenuConstant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class OperatorMenuTest {

    private static final String EXIT = "0";
    private static final String RESET_MFA = "9";
    private static final String REVOKE = "12";
    private static final String BAD_OPTION = "invalid";
    private static final String CANCEL = "NO";
    private static final String CONFIRM = "CONFIRMAR";
    private static final UUID USER_ID = UUID.fromString("5cb92b86-72fa-49c7-807b-caa62c0bc541");

    private final OperatorAdministrationService administration = mock(OperatorAdministrationService.class);
    private final OperatorTerminal terminal = mock(OperatorTerminal.class);
    private final OperatorMenu menu = new OperatorMenu(administration);

    @Test
    void invalidInputThenExitDoesNotPerformOperations() {
        when(terminal.read(OperatorMenuConstant.OPTION)).thenReturn(BAD_OPTION, EXIT);
        menu.run(terminal);
        verify(terminal).print(OperatorMenuConstant.INVALID_INPUT);
        verifyNoInteractions(administration);
    }

    @Test
    void resetRequiresExplicitIdentityConfirmation() {
        when(terminal.read(OperatorMenuConstant.OPTION)).thenReturn(RESET_MFA, EXIT);
        when(terminal.read(OperatorMenuConstant.USER_ID)).thenReturn(USER_ID.toString());
        when(terminal.read(OperatorMenuConstant.CONFIRM_IDENTITY)).thenReturn(CANCEL);
        menu.run(terminal);
        verifyNoInteractions(administration);
    }

    @Test
    void confirmedSessionRevocationInvokesExactlyTheSelectedAccount() {
        when(terminal.read(OperatorMenuConstant.OPTION)).thenReturn(REVOKE, EXIT);
        when(terminal.read(OperatorMenuConstant.USER_ID)).thenReturn(USER_ID.toString());
        when(terminal.read(OperatorMenuConstant.CONFIRM)).thenReturn(CONFIRM);
        menu.run(terminal);
        verify(administration).revokeSessions(USER_ID);
    }

    @Test
    void endOfInputDuringConfirmationDoesNotExecute() {
        when(terminal.read(OperatorMenuConstant.OPTION)).thenReturn(RESET_MFA);
        when(terminal.read(OperatorMenuConstant.USER_ID)).thenReturn(USER_ID.toString());
        menu.run(terminal);
        verifyNoInteractions(administration);
    }
}
