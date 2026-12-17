package com.nextalent;

import static org.assertj.core.api.Assertions.assertThat;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

class UpgradeFromFirstScopeTest {

    @Test
    void keepsDataAndGivesTheNewAccess() throws Exception {
        try (EmbeddedPostgres postgres = EmbeddedPostgres.start()) {
            Flyway.configure().dataSource(postgres.getPostgresDatabase()).target("3").load().migrate();
            JdbcTemplate jdbc = new JdbcTemplate(postgres.getPostgresDatabase());
            jdbc.update("insert into users(id,name,email,job_title,role,password_hash) values('u-1','Ana','ana@x.com','Líder','LEADER','x'),('u-2','Bia','bia@x.com','Tutora','INCUBATOR','x')");
            jdbc.update("insert into vacancies(id,number,title,company_name,leader_id,status) values('v-1',1,'Dev','Empresa','u-1','FILLED')");
            jdbc.update("insert into reservations(id,participant_id,vacancy_id,leader_id,status,stage_id,created_at,updated_at,version) values('r-1','p-1','v-1','u-1','HIRED','HIRED',now(),'2026-12-05T01:00:00Z',0)");

            Flyway.configure().dataSource(postgres.getPostgresDatabase()).load().migrate();

            assertThat(jdbc.queryForObject("select start_date::text from follow_ups where reservation_id='r-1'", String.class)).isEqualTo("2026-12-04");
            assertThat(jdbc.queryForList("select permission from user_permissions where user_id='u-1' order by 1", String.class))
                    .containsExactly("AGENDA_ACCESS", "FOLLOW_UPS_ACCESS", "RECOMMENDATIONS_ACCESS", "WAITLIST_ACCESS");
            assertThat(jdbc.queryForList("select permission from user_permissions where user_id='u-2' order by 1", String.class))
                    .containsExactly("AGENDA_ACCESS", "FOLLOW_UPS_ACCESS", "RECOMMENDATIONS_ACCESS");
        }
    }
}
