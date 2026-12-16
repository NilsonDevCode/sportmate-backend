package com.sportmate.backend.operator.presentation.terminal;

public interface OperatorTerminal {

    String read(String prompt);

    void print(String message);
}
