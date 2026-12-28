package com.mlconf.adapters.in.config;

import com.mlconf.core.application.team.Team;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/** Creates the first account, because only a manager can create the others. Does nothing when someone already exists. */
@Component
@ConditionalOnExpression("!'${mlconf.manager-password:}'.isEmpty()")
class FirstManager implements ApplicationRunner {

    private final Team team;
    private final String password;

    FirstManager(Team team, Environment environment) {
        this.team = team;
        this.password = environment.getRequiredProperty("mlconf.manager-password");
    }

    @Override
    public void run(ApplicationArguments args) {
        team.createFirstManager("manager", password);
    }
}
