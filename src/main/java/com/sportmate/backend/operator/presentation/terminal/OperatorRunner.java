package com.sportmate.backend.operator.presentation.terminal;

import com.sportmate.backend.operator.application.constant.OperatorConstant;
import java.io.Console;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.context.WebApplicationContext;

/** Explicit local process mode; never starts an operator menu in the REST application. */
@Component
@Profile(OperatorConstant.RUN_PROFILE)
public class OperatorRunner implements ApplicationRunner {

    private final ConfigurableApplicationContext context;
    private final OperatorMenu menu;

    public OperatorRunner(ConfigurableApplicationContext context, OperatorMenu menu) {
        this.context = context;
        this.menu = menu;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        if (context instanceof WebApplicationContext) {
            throw new IllegalStateException(OperatorConstant.WEB_FORBIDDEN);
        }
        Console console = System.console();
        if (console == null) {
            throw new IllegalStateException(OperatorConstant.NO_TERMINAL);
        }
        menu.run(new ConsoleOperatorTerminal(console));
        System.exit(SpringApplication.exit(context, () -> OperatorConstant.SUCCESS_EXIT));
    }
}
