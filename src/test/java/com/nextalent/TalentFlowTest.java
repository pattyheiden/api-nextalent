package com.nextalent;

import static org.assertj.core.api.Assertions.assertThat;

import com.nextalent.config.DemoSeed;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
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
class TalentFlowTest extends ApiTestSupport {
    private static final EmbeddedPostgres POSTGRES = startPostgres();

    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    DemoSeed seed;

    String leader, tutor;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        configure(registry, POSTGRES);
    }

    @AfterAll
    static void stop() throws Exception {
        TestClock.ahead = Duration.ZERO;
        POSTGRES.close();
    }

    @BeforeEach
    void reset() {
        TestClock.ahead = Duration.ZERO;
        jdbc.execute("truncate users, vacancies, cohorts, participants, reservations, interests, dossiers, evolutions, meetings cascade");
        seed.run();
        leader = login("lider@nextalent.dev", "demo123").read("$.token");
        tutor = login("tutor@nextalent.dev", "demo123").read("$.token");
    }

    @Test
    void evaluation() {
        Result reservations = get("/reservations?vacancyId=v-001", leader);
        assertThat(this.<List<Integer>>field(reservations, "$[?(@.id=='r-001')].evaluation.interestPercent")).containsExactly(84);
        assertThat(this.<List<Object>>field(reservations, "$[?(@.id=='r-002')].evaluation")).containsOnlyNulls();
        String updatedAt = this.<List<String>>field(reservations, "$[?(@.id=='r-002')].updatedAt").get(0);

        Result saved = put("/reservations/r-002/evaluation", leader, evaluation("Boa conversa", 5, 4, 3, 4, 5));
        assertThat(saved.status()).isEqualTo(200);
        assertThat(saved.<Integer>read("$.evaluation.interestPercent")).isEqualTo(84);
        assertThat(saved.<Integer>read("$.evaluation.ratings.cultureFit")).isEqualTo(4);
        assertThat(saved.<String>read("$.evaluation.authorName")).isEqualTo("Rafael Lima");
        assertThat(saved.<String>read("$.updatedAt")).isEqualTo(updatedAt);

        String paula = login("paula@nextalent.dev", "demo123").read("$.token");
        Result edited = put("/reservations/r-002/evaluation", paula, evaluation("Revisto", 1, 1, 1, 1, 1));
        assertThat(edited.<Integer>read("$.evaluation.interestPercent")).isEqualTo(20);
        assertThat(edited.<String>read("$.evaluation.authorName")).isEqualTo("Paula Mendes");

        String valid = evaluation("ok", 5, 4, 3, 4, 5);
        for (String body : List.of(evaluation(" ", 5, 4, 3, 4, 5), evaluation("ok", 0, 4, 3, 4, 5), evaluation("ok", 6, 4, 3, 4, 5),
                evaluation("a".repeat(4001), 5, 4, 3, 4, 5), valid.replace("\"motivation\":5", "\"outro\":5"),
                valid.replace(",\"motivation\":5", ""), valid.replace("\"motivation\":5", "\"motivation\":4.5"),
                valid.replace("\"notes\"", "\"interestPercent\":100,\"notes\""), "{}"))
            assertThat(put("/reservations/r-002/evaluation", leader, body).status()).as(body).isEqualTo(400);
        assertThat(put("/reservations/r-002/evaluation", tutor, valid).status()).isEqualTo(403);
        assertThat(put("/reservations/r-999/evaluation", leader, valid).status()).isEqualTo(404);
        assertThat(put("/reservations/r-003/evaluation", leader, valid).status()).isEqualTo(409);

        assertThat(post("/reservations/r-001/hire", leader, null).<Integer>read("$.evaluation.interestPercent")).isEqualTo(84);
    }

    @Test
    void recommendations() {
        assertThat(this.<List<String>>field(get("/recommendations", leader), "$[*].id")).containsExactly("rec-001", "rec-002", "rec-003");
        assertThat(recommendationStatus("rec-003")).isEqualTo("IN_PROCESS");
        assertThat(this.<List<String>>field(get("/recommendations?vacancyId=v-009", leader), "$[*].participantId")).containsExactly("p-012");

        Result created = post("/recommendations", tutor, recommendation("p-001", "v-001", "Muito dedicado"));
        assertThat(created.status()).isEqualTo(201);
        assertThat(created.<String>read("$.status")).isEqualTo("SENT");
        assertThat(created.<String>read("$.authorName")).isEqualTo("Marina Carvalho");
        String id = created.read("$.id");

        assertThat(post("/recommendations", leader, recommendation("p-002", "v-001", "x")).status()).isEqualTo(403);
        assertThat(post("/recommendations", tutor, recommendation("p-002", "v-001", " ")).status()).isEqualTo(400);
        assertThat(post("/recommendations", tutor, recommendation("p-002", "v-001", "a".repeat(1001))).status()).isEqualTo(400);
        assertThat(post("/recommendations", tutor, recommendation("p-999", "v-001", "x")).status()).isEqualTo(404);
        assertThat(post("/recommendations", tutor, recommendation("p-002", "v-003", "x")).status()).isEqualTo(409);
        assertError(post("/recommendations", tutor, recommendation("p-008", "v-001", "x")), 409, "INVALID_STATE", "PARTICIPANT_HIRED");
        assertError(post("/recommendations", tutor, recommendation("p-001", "v-001", "x")), 409, "INVALID_STATE", "ALREADY_RECOMMENDED");

        String reservation = post("/reservations", leader, pair("p-001", "v-001")).read("$.id");
        assertThat(recommendationStatus(id)).isEqualTo("IN_PROCESS");
        assertThat(delete("/recommendations/" + id, tutor).status()).isEqualTo(409);
        post("/reservations/" + reservation + "/stage", leader, "{\"stage\":\"REJECTED\"}");
        assertThat(recommendationStatus(id)).isEqualTo("NOT_SELECTED");

        put("/users/u-003", leader, "{\"name\":\"Paula\",\"email\":\"paula@nextalent.dev\",\"jobTitle\":\"Tutora\",\"role\":\"INCUBATOR\",\"permissions\":[\"RECOMMENDATIONS_ACCESS\",\"EVOLUTIONS_MANAGE\"]}");
        String other = login("paula@nextalent.dev", "demo123").read("$.token");
        assertThat(delete("/recommendations/rec-001", other).status()).isEqualTo(403);
        assertThat(delete("/recommendations/rec-001", tutor).status()).isEqualTo(204);
        assertThat(delete("/recommendations/rec-001", tutor).status()).isEqualTo(404);
        post("/vacancies/v-009/close", leader, null);
        assertThat(recommendationStatus("rec-002")).isEqualTo("VACANCY_CLOSED");
    }

    @Test
    void waitlistOrderAndPriority() {
        assertThat(get("/waitlist", tutor).status()).isEqualTo(403);
        assertThat(entry("w-001")).isEqualTo("WAITING 2");
        assertThat(entry("w-002")).isEqualTo("WAITING 2");
        assertThat(entry("w-003")).isEqualTo("READY 1");
        assertThat(this.<List<String>>field(get("/reservations", leader), "$[?(@.id=='r-001')].reservedByName")).containsExactly("Rafael Lima");

        assertError(post("/waitlist", leader, pair("p-001", "v-001")), 409, "INVALID_STATE", "PARTICIPANT_AVAILABLE");
        assertError(post("/waitlist", leader, pair("p-006", "v-001")), 409, "INVALID_STATE", "PARTICIPANT_AVAILABLE");
        assertError(post("/waitlist", leader, pair("p-005", "v-001")), 409, "INVALID_STATE", "ALREADY_IN_PROCESS");
        assertError(post("/waitlist", leader, pair("p-005", "v-002")), 409, "INVALID_STATE", "ALREADY_IN_WAITLIST");
        assertError(post("/waitlist", leader, pair("p-008", "v-001")), 409, "INVALID_STATE", "PARTICIPANT_HIRED");
        assertThat(post("/waitlist", leader, pair("p-005", "v-003")).status()).isEqualTo(409);
        assertThat(post("/waitlist", leader, pair("p-999", "v-001")).status()).isEqualTo(404);
        assertThat(post("/waitlist", leader, "{}").status()).isEqualTo(400);
        Result joined = post("/waitlist", leader, pair("p-005", "v-009"));
        assertThat(joined.status()).isEqualTo(201);
        assertThat(joined.<Integer>read("$.position")).isEqualTo(3);
        assertThat(joined.<String>read("$.requestedByName")).isEqualTo("Rafael Lima");
        String next = joined.read("$.id");

        assertThat(post("/reservations/r-001/stage", leader, "{\"stage\":\"REJECTED\"}").status()).isEqualTo(200);
        assertThat(entry("w-001")).isEqualTo("READY 1");
        assertThat(entry(next)).isEqualTo("WAITING 2");
        assertError(post("/reservations", leader, pair("p-005", "v-009")), 409, "RESERVATION_CONFLICT", "WAITLIST_PRIORITY");

        TestClock.ahead = Duration.ofHours(49);
        assertThat(entry("w-001")).isEqualTo("EXPIRED null");
        assertThat(entry(next)).isEqualTo("READY 1");
        assertThat(post("/reservations", leader, pair("p-005", "v-009")).status()).isEqualTo(201);
        assertThat(entry(next)).isEqualTo("FULFILLED null");
        assertThat(delete("/waitlist/" + next, leader).status()).isEqualTo(409);
        assertThat(delete("/waitlist/w-999", leader).status()).isEqualTo(404);
    }

    @Test
    void waitlistClosesWithHiringAndVacancy() {
        post("/reservations/r-001/hire", leader, null);
        assertThat(entry("w-001")).isEqualTo("CANCELLED null");
        assertThat(entry("w-002")).as("liberado pela vaga preenchida").isEqualTo("READY 1");
        String paula = login("paula@nextalent.dev", "demo123").read("$.token");
        assertThat(delete("/waitlist/w-002", leader).status()).isEqualTo(403);
        assertThat(delete("/waitlist/w-002", paula).status()).isEqualTo(204);
        assertThat(entry("w-002")).isEqualTo("CANCELLED null");
        post("/vacancies/v-002/close", leader, null);
        assertThat(entry("w-003")).isEqualTo("CANCELLED null");
    }

    @Test
    void simultaneousActionsKeepTheQueueConsistent() throws Exception {
        assertThat(together(() -> post("/waitlist", leader, pair("p-005", "v-999")).status(),
                () -> post("/reservations/r-001/stage", leader, "{\"stage\":\"REJECTED\"}").status())).containsExactly(404, 200);
        assertThat(together(() -> post("/reservations", leader, pair("p-005", "v-002")).status(),
                () -> post("/reservations", leader, pair("p-005", "v-009")).status())).containsExactly(201, 409);
        assertThat(together(() -> post("/waitlist", leader, pair("p-005", "v-001")).status(),
                () -> post("/waitlist", leader, pair("p-005", "v-001")).status())).containsExactlyInAnyOrder(201, 409);
        assertThat(together(() -> post("/reservations/r-002/hire", leader, null).status(),
                () -> post("/reservations/r-002/stage", leader, "{\"stage\":\"REJECTED\"}").status())).containsExactlyInAnyOrder(200, 409);
    }

    @Test
    void followUps() {
        assertThat(get("/follow-ups", tutor).status()).isEqualTo(200);
        assertThat(followUp("r-003", "currentDay")).isEqualTo(64);
        assertThat(checkpoints("r-003")).containsExactly("DONE", "DONE", "UPCOMING");
        assertThat(checkpoints("r-004")).containsExactly("LATE", "UPCOMING", "UPCOMING");
        assertThat(checkpoints("r-005")).containsExactly("UPCOMING", "UPCOMING", "UPCOMING");
        assertThat(checkpoints("r-006")).containsExactly("DONE", "OPEN", "UPCOMING");
        assertThat(checkpoints("r-007")).containsExactly("DONE", "DONE", "OPEN");
        assertThat(followUp("r-008", "status")).isEqualTo("CONFIRMED");
        assertThat(followUp("r-008", "currentDay")).isEqualTo(90);

        Result saved = put("/follow-ups/r-004/checkpoints/30", leader, review("", 5, 4, 4, 3, 5));
        assertThat(saved.status()).isEqualTo(200);
        assertThat(saved.<Integer>read("$.checkpoints[0].review.percent")).isEqualTo(84);
        assertThat(put("/follow-ups/r-004/checkpoints/30", leader, review("", 5, 5, 5, 5, 5)).<Integer>read("$.checkpoints[0].review.percent")).isEqualTo(100);

        assertThat(put("/follow-ups/r-006/checkpoints/60", tutor, review("", 5, 4, 4, 3, 5)).status()).isEqualTo(403);
        assertThat(put("/follow-ups/r-006/checkpoints/45", leader, review("", 5, 4, 4, 3, 5)).status()).isEqualTo(404);
        assertThat(put("/follow-ups/r-001/checkpoints/30", leader, review("", 5, 4, 4, 3, 5)).status()).isEqualTo(404);
        assertThat(put("/follow-ups/r-006/checkpoints/60", leader, review("", 5, 4, 4, 3, 6)).status()).isEqualTo(400);
        assertThat(put("/follow-ups/r-006/checkpoints/60", leader, review(",\"decision\":\"CONFIRMED\"", 5, 4, 4, 3, 5)).status()).isEqualTo(400);
        assertError(put("/follow-ups/r-005/checkpoints/30", leader, review("", 5, 4, 4, 3, 5)), 409, "INVALID_STATE", "CHECKPOINT_NOT_OPEN");

        assertThat(put("/follow-ups/r-007/checkpoints/90", leader, review("", 5, 4, 4, 3, 5)).status()).isEqualTo(400);
        String decision = review(",\"decision\":\"CONFIRMED\"", 5, 4, 4, 3, 5);
        assertThat(put("/follow-ups/r-007/checkpoints/90", leader, decision).<String>read("$.status")).isEqualTo("CONFIRMED");
        assertError(put("/follow-ups/r-007/checkpoints/90", leader, decision), 409, "INVALID_STATE", "FOLLOW_UP_FINISHED");
    }

    @Test
    void hiringStartsTheFollowUp() {
        post("/reservations/r-001/hire", leader, null);
        LocalDate today = LocalDate.now(ZoneId.of("America/Sao_Paulo"));
        assertThat(followUp("r-001", "currentDay")).isEqualTo(1);
        assertThat(followUp("r-001", "hiredDate")).isEqualTo(today.toString());
        assertThat(followUp("r-001", "endDate")).isEqualTo(today.plusDays(89).toString());
        TestClock.ahead = Duration.ofDays(21);
        assertThat(checkpoints("r-001")).containsExactly("UPCOMING", "UPCOMING", "UPCOMING");
        TestClock.ahead = Duration.ofDays(22);
        assertThat(checkpoints("r-001")).containsExactly("OPEN", "UPCOMING", "UPCOMING");
        TestClock.ahead = Duration.ofDays(30);
        assertThat(checkpoints("r-001")).containsExactly("LATE", "UPCOMING", "UPCOMING");
        TestClock.ahead = Duration.ZERO;

        assertThat(start("r-001", today.plusDays(5).toString()).<String>read("$.startDate")).isEqualTo(today.plusDays(5).toString());
        assertThat(followUp("r-001", "currentDay")).isEqualTo(0);
        for (String date : List.of(today.minusDays(1).toString(), today.plusDays(181).toString(), "15/12/2026", ""))
            assertThat(start("r-001", date).status()).as(date).isEqualTo(400);
        assertError(start("r-003", followUp("r-003", "hiredDate").toString()), 409, "INVALID_STATE", "FOLLOW_UP_STARTED");
    }

    private Result start(String id, String date) {
        return put("/follow-ups/" + id, leader, "{\"startDate\":\"" + date + "\"}");
    }

    private Object followUp(String id, String field) {
        return this.<List<Object>>field(get("/follow-ups", leader), "$[?(@.id=='" + id + "')]." + field).get(0);
    }

    private List<String> checkpoints(String id) {
        return field(get("/follow-ups", leader), "$[?(@.id=='" + id + "')].checkpoints[*].status");
    }

    private String recommendationStatus(String id) {
        return this.<List<String>>field(get("/recommendations", tutor), "$[?(@.id=='" + id + "')].status").get(0);
    }

    private String entry(String id) {
        Result result = get("/waitlist", leader);
        return this.<List<Object>>field(result, "$[?(@.id=='" + id + "')].status").get(0) + " "
                + this.<List<Object>>field(result, "$[?(@.id=='" + id + "')].position").get(0);
    }

    private String recommendation(String participant, String vacancy, String reason) {
        return pair(participant, vacancy).replace("}", ",\"reason\":\"" + reason + "\"}");
    }

    private String evaluation(String notes, int... r) {
        return "{\"notes\":\"" + notes + "\",\"ratings\":{\"communication\":" + r[0] + ",\"technical\":" + r[1] + ",\"experience\":" + r[2]
                + ",\"cultureFit\":" + r[3] + ",\"motivation\":" + r[4] + "}}";
    }

    private String review(String extra, int... r) {
        return "{\"ratings\":{\"adaptation\":" + r[0] + ",\"delivery\":" + r[1] + ",\"learning\":" + r[2] + ",\"autonomy\":" + r[3]
                + ",\"engagement\":" + r[4] + "},\"notes\":\"Boa evolução\",\"nextSteps\":\"\"" + extra + "}";
    }
}
