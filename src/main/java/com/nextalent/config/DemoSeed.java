package com.nextalent.config;

import java.util.List;
import java.util.UUID;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DemoSeed implements CommandLineRunner {
    private static final List<String> ALL_PERMISSIONS = List.of("USERS_MANAGE", "VACANCIES_MANAGE", "SELECTION_MANAGE",
            "STAGES_MANAGE", "COHORTS_MANAGE", "EVOLUTIONS_MANAGE", "RECOMMENDATIONS_ACCESS", "WAITLIST_ACCESS",
            "FOLLOW_UPS_ACCESS", "AGENDA_ACCESS");

    private final JdbcTemplate jdbc;
    private final DataSource dataSource;
    private final boolean seedUsers, seedData;
    private final String adminName, adminEmail, adminTitle, adminPassword;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public DemoSeed(JdbcTemplate jdbc, DataSource dataSource,
                    @Value("${app.seed-demo-users:false}") boolean seedUsers,
                    @Value("${app.seed-demo-data:false}") boolean seedData,
                    @Value("${BOOTSTRAP_ADMIN_NAME:}") String adminName,
                    @Value("${BOOTSTRAP_ADMIN_EMAIL:}") String adminEmail,
                    @Value("${BOOTSTRAP_ADMIN_JOB_TITLE:}") String adminTitle,
                    @Value("${BOOTSTRAP_ADMIN_PASSWORD:}") String adminPassword) {
        this.jdbc = jdbc;
        this.dataSource = dataSource;
        this.seedUsers = seedUsers;
        this.seedData = seedData;
        this.adminName = adminName.trim();
        this.adminEmail = adminEmail.trim();
        this.adminTitle = adminTitle.trim();
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!adminEmail.isEmpty() && isEmpty("users")) createAdmin();
        if (seedUsers) createDemoUsers();
        if (seedData && isEmpty("participants") && isEmpty("cohorts") && isEmpty("vacancies")) loadDemoData();
    }

    private void createAdmin() {
        if (adminName.isEmpty() || adminTitle.isEmpty() || adminPassword.length() < 6)
            throw new IllegalStateException("BOOTSTRAP_ADMIN_NAME, BOOTSTRAP_ADMIN_JOB_TITLE and a BOOTSTRAP_ADMIN_PASSWORD with at least 6 characters are required");
        String id = "u-" + UUID.randomUUID().toString().substring(0, 8);
        saveUser(id, adminName, adminEmail, adminTitle, "LEADER", encoder.encode(adminPassword), ALL_PERMISSIONS);
    }

    private void createDemoUsers() {
        String hash = encoder.encode("demo123");
        saveUser("u-001", "Marina Carvalho", "tutor@nextalent.dev", "Tutora", "INCUBATOR", hash,
                List.of("COHORTS_MANAGE", "EVOLUTIONS_MANAGE", "STAGES_MANAGE", "RECOMMENDATIONS_ACCESS",
                        "FOLLOW_UPS_ACCESS", "AGENDA_ACCESS"));
        saveUser("u-002", "Rafael Lima", "lider@nextalent.dev", "Líder de área", "LEADER", hash,
                List.of("USERS_MANAGE", "VACANCIES_MANAGE", "SELECTION_MANAGE", "STAGES_MANAGE",
                        "RECOMMENDATIONS_ACCESS", "WAITLIST_ACCESS", "FOLLOW_UPS_ACCESS", "AGENDA_ACCESS"));
        saveUser("u-003", "Paula Mendes", "paula@nextalent.dev", "Líder de dados", "LEADER", hash,
                List.of("VACANCIES_MANAGE", "SELECTION_MANAGE", "STAGES_MANAGE", "RECOMMENDATIONS_ACCESS",
                        "WAITLIST_ACCESS", "FOLLOW_UPS_ACCESS", "AGENDA_ACCESS"));
    }

    private void loadDemoData() {
        ResourceDatabasePopulator script = new ResourceDatabasePopulator(
                new ClassPathResource("db/demo/demo_data.sql"),
                new ClassPathResource("db/demo/talent_flow_data.sql"),
                new ClassPathResource("db/demo/meeting_data.sql"),
                new ClassPathResource("db/demo/message_data.sql"));
        script.setSqlScriptEncoding("UTF-8");
        script.execute(dataSource);
    }

    private void saveUser(String id, String name, String email, String title, String role, String hash, List<String> permissions) {
        int created = jdbc.update("insert into users(id,name,email,job_title,role,active,password_hash) values(?,?,lower(?),?,?,true,?) on conflict do nothing", id, name, email, title, role, hash);
        if (created == 0) return;
        for (String permission : permissions)
            jdbc.update("insert into user_permissions(user_id,permission) values(?,?)", id, permission);
    }

    private boolean isEmpty(String table) {
        return Boolean.TRUE.equals(jdbc.queryForObject("select not exists(select 1 from " + table + ")", Boolean.class));
    }
}
