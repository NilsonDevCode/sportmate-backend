package com.sportmate.backend.operator.presentation.terminal;

import com.sportmate.backend.operator.presentation.constant.OperatorMenuConstant;
import java.io.Console;

public class ConsoleOperatorTerminal implements OperatorTerminal {

    private final Console console;

    public ConsoleOperatorTerminal(Console console) {
        this.console = console;
    }

    @Override
    public String read(String prompt) {
        return console.readLine(OperatorMenuConstant.PROMPT_FORMAT, prompt);
    }

    @Override
    public void print(String message) {
        console.printf(OperatorMenuConstant.LINE_FORMAT, message);
    }
}
