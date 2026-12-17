package com.nextalent;

import static org.assertj.core.api.Assertions.assertThat;

import com.nextalent.config.DemoSeed;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;

import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"app.seed-demo-users=true", "app.seed-demo-data=true"})
@Import(TestClock.class)
class ChatTest extends ApiTestSupport {
    private static final EmbeddedPostgres POSTGRES = startPostgres();

    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    DemoSeed seed;

    String leader, tutor, paula;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        configure(registry, POSTGRES);
    }

    @AfterAll
    static void stop() throws Exception {
        POSTGRES.close();
    }

    @BeforeEach
    void reset() {
        jdbc.execute("truncate users, vacancies, cohorts, participants, reservations, interests, dossiers, evolutions, meetings cascade");
        seed.run();
        leader = login("lider@nextalent.dev", "demo123").read("$.token");
        tutor = login("tutor@nextalent.dev", "demo123").read("$.token");
        paula = login("paula@nextalent.dev", "demo123").read("$.token");
    }

    @Test
    void demoConversations() {
        Result list = get("/conversations", leader);
        assertThat(list.<List<String>>read("$[*].contact.name")).containsExactly("Paula Mendes", "Marina Carvalho");
        assertThat(list.<List<Integer>>read("$[*].unreadCount")).containsExactly(1, 1);
        assertThat(get("/conversations/u-001/messages", leader).<List<String>>read("$[*].senderId"))
                .containsExactly("u-002", "u-001", "u-002", "u-001");
        assertThat(get("/conversations/contacts", leader).<List<String>>read("$[*].id")).containsExactly("u-001", "u-003");
    }

    @Test
    void sendAndRead() {
        Result sent = post("/conversations/u-001/messages", paula, "{\"text\":\"  Oi, Marina!  \"}");
        assertThat(sent.status()).isEqualTo(201);
        assertThat(sent.<String>read("$.text")).isEqualTo("Oi, Marina!");
        assertThat(sent.<String>read("$.readAt")).isNull();

        Result inbox = get("/conversations", tutor);
        assertThat(inbox.<String>read("$[0].contact.id")).isEqualTo("u-003");
        assertThat(inbox.<String>read("$[0].lastMessage.text")).isEqualTo("Oi, Marina!");
        assertThat(inbox.<Integer>read("$[0].unreadCount")).isEqualTo(1);
        assertThat(get("/conversations/u-001/messages", paula).<String>read("$[0].readAt")).isNull();

        assertThat(post("/conversations/u-001/read", paula, null).status()).isEqualTo(204);
        assertThat(get("/conversations", tutor).<Integer>read("$[0].unreadCount")).isEqualTo(1);
        assertThat(post("/conversations/u-003/read", tutor, null).status()).isEqualTo(204);
        assertThat(get("/conversations", tutor).<Integer>read("$[0].unreadCount")).isZero();
        assertThat(get("/conversations/u-001/messages", paula).<String>read("$[0].readAt")).isNotNull();
    }

    @Test
    void conversationsArePrivate() {
        post("/conversations/u-001/messages", leader, "{\"text\":\"Assunto reservado\"}");
        assertThat(get("/conversations/u-001/messages", paula).<List<String>>read("$[*].text")).isEmpty();
        assertThat(get("/conversations/u-002/messages", paula).<List<String>>read("$[*].text"))
                .containsExactly("Rafael, podemos alinhar as reservas amanhã?");
        assertThat(get("/conversations", null).status()).isEqualTo(401);
        assertThat(get("/conversations/u-001/messages", null).status()).isEqualTo(401);
    }

    @Test
    void validation() {
        assertThat(post("/conversations/u-001/messages", leader, "{\"text\":\"  \"}").status()).isEqualTo(400);
        assertThat(post("/conversations/u-001/messages", leader, "{\"text\":\"" + "a".repeat(2001) + "\"}").status()).isEqualTo(400);
        assertThat(post("/conversations/u-002/messages", leader, "{\"text\":\"Eu\"}").status()).isEqualTo(404);
        assertThat(post("/conversations/u-999/messages", leader, "{\"text\":\"Oi\"}").status()).isEqualTo(404);

        jdbc.update("update users set active = false where id = 'u-003'");
        assertError(post("/conversations/u-003/messages", leader, "{\"text\":\"Oi\"}"), 409, "INVALID_STATE", "USER_INACTIVE");
        assertThat(get("/conversations/u-003/messages", leader).status()).isEqualTo(200);
        assertThat(get("/conversations/contacts", leader).<List<String>>read("$[*].id")).containsExactly("u-001");
        assertThat(get("/conversations", paula).status()).isEqualTo(401);
    }
}
