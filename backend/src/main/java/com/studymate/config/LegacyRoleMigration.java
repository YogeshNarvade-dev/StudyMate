package com.studymate.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class LegacyRoleMigration implements ApplicationRunner {
    private final JdbcTemplate jdbc;

    public LegacyRoleMigration(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        jdbc.update("UPDATE users SET role = 'STUDENT' WHERE role = 'MODERATOR'");
    }
}
