package com.nextalent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;

import java.util.List;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class UpgradeFromV1Test extends ApiTestSupport {
    private static final EmbeddedPostgres POSTGRES = startPostgres();

    @Autowired
    JdbcTemplate jdbc;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        Flyway.configure().dataSource(POSTGRES.getPostgresDatabase()).locations("classpath:db/migration").target("1").load().migrate();
        configure(registry, POSTGRES);
        registry.add("BOOTSTRAP_ADMIN_NAME", () -> "Primeiro Acesso");
        registry.add("BOOTSTRAP_ADMIN_EMAIL", () -> "Admin@Empresa.com");
        registry.add("BOOTSTRAP_ADMIN_JOB_TITLE", () -> "Gestor");
        registry.add("BOOTSTRAP_ADMIN_PASSWORD", () -> "senha-de-teste");
    }

    @AfterAll
    static void stop() throws Exception {
        POSTGRES.close();
    }

    @Test
    void startsWithoutDemoDataAndWithTheFirstUser() {
        for (String table : List.of("vacancies", "cohorts", "participants", "evolutions", "dossiers", "reservations"))
            assertThat(jdbc.queryForObject("select count(*) from " + table, Integer.class)).as(table).isZero();
        assertThat(jdbc.queryForObject("select count(*) from process_stages", Integer.class)).isEqualTo(4);

        Result login = login("admin@empresa.com", "senha-de-teste");
        assertThat(login.status()).isEqualTo(200);
        assertThat(login.<String>read("$.user.role")).isEqualTo("LEADER");
        assertThat(login.<List<String>>read("$.user.permissions")).hasSize(10);
        assertThat(login("lider@nextalent.dev", "demo123").status()).isEqualTo(401);
    }

    @Test
    void doesNotStartWithoutJwtSecret() {
        assertThatThrownBy(() -> new SpringApplicationBuilder(NextalentApplication.class).run(
                "--server.port=0",
                "--spring.datasource.url=" + POSTGRES.getJdbcUrl("postgres", "postgres"),
                "--spring.datasource.username=postgres",
                "--spring.datasource.password=postgres")).hasStackTraceContaining("JWT_SECRET");
    }
}
