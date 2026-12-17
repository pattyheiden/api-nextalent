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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"app.seed-demo-users=true", "app.seed-demo-data=true"})
class ApiContractTest extends ApiTestSupport {
    private static final EmbeddedPostgres POSTGRES = startPostgres();
    private static final String REQUIREMENTS = "\"requirements\":[{\"skillId\":\"java\",\"category\":\"TECHNICAL\",\"minLevel\":3},{\"skillId\":\"teamwork\",\"category\":\"BEHAVIORAL\",\"minLevel\":3}]";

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
        POSTGRES.close();
    }

    @BeforeEach
    void reset() {
        jdbc.execute("truncate users, vacancies, cohorts, participants, reservations, interests, dossiers, evolutions, meetings cascade");
        jdbc.update("delete from process_stages where id not in ('IN_REVIEW','INTERVIEW','TECH_TEST','OFFER')");
        seed.run();
        leader = login("lider@nextalent.dev", "demo123").read("$.token");
        tutor = login("tutor@nextalent.dev", "demo123").read("$.token");
    }

    @Test
    void access() {
        assertThat(login("LIDER@nextalent.dev", "demo123").status()).isEqualTo(200);
        assertThat(login("lider@nextalent.dev", "errada").status()).isEqualTo(401);
        assertThat(get("/vacancies", null).status()).isEqualTo(401);
        assertThat(call("GET", "/health", null, null).status()).isEqualTo(200);
        assertThat(this.<String>field(get("/auth/me", leader), "$.email")).isEqualTo("lider@nextalent.dev");
        assertThat(post("/auth/logout", leader, null).status()).isEqualTo(204);
        for (String path : List.of("/vacancies", "/process-stages", "/availability", "/reservations", "/cohorts", "/participants",
                "/participants/p-003/evolutions", "/participants/p-003/dossiers")) {
            assertThat(get(path, leader).status()).as(path).isEqualTo(200);
            assertThat(get(path, tutor).status()).as(path).isEqualTo(200);
        }
        assertThat(get("/users", tutor).status()).isEqualTo(403);
    }

    @Test
    void users() {
        String input = user("Carla", "carla@nextalent.dev", "LEADER", "\"SELECTION_MANAGE\"", "segredo1");
        Result created = post("/users", leader, input);
        assertThat(created.status()).isEqualTo(201);
        assertThat(created.body()).doesNotContain("password", "segredo1");
        String id = created.read("$.id");
        String carla = login("carla@nextalent.dev", "segredo1").read("$.token");

        assertThat(post("/users", tutor, input).status()).isEqualTo(403);
        Result repeated = post("/users", leader, user("Outra", "CARLA@nextalent.dev", "LEADER", "", "segredo1"));
        assertError(repeated, 409, "INVALID_STATE", "EMAIL_IN_USE");
        assertThat(post("/users", leader, user("X", "x@nextalent.dev", "OPERATOR", "", "segredo1")).status()).isEqualTo(400);
        assertThat(post("/users", leader, user("X", "x@nextalent.dev", "LEADER", "\"OUTRA\"", "segredo1")).status()).isEqualTo(400);
        assertThat(post("/users", leader, user("X", "x@nextalent.dev", "LEADER", "", "abc")).status()).isEqualTo(400);
        assertThat(post("/users", leader, user("X", "x@nextalent.dev", "LEADER", "", "a".repeat(80))).status()).isEqualTo(400);

        assertThat(post("/reservations", carla, pair("p-001", "v-001")).status()).isEqualTo(201);
        assertThat(post("/vacancies/v-002/close", carla, null).status()).isEqualTo(403);
        assertThat(post("/process-stages", carla, "{\"name\":\"Nova\"}").status()).isEqualTo(403);

        String edit = "{\"name\":\"Carla\",\"email\":\"carla@nextalent.dev\",\"jobTitle\":\"RH\",\"role\":\"LEADER\",\"permissions\":[]}";
        assertThat(put("/users/" + id, leader, edit).status()).isEqualTo(200);
        assertThat(login("carla@nextalent.dev", "segredo1").status()).isEqualTo(200);
        assertThat(post("/reservations", carla, pair("p-002", "v-001")).status()).isEqualTo(403);

        assertThat(put("/users/" + id, leader, edit.replace("[]", "[],\"active\":false")).status()).isEqualTo(200);
        assertThat(get("/vacancies", carla).status()).isEqualTo(401);
        Result inactive = login("carla@nextalent.dev", "segredo1");
        assertThat(inactive.status()).isEqualTo(403);
        assertThat(inactive.code()).isEqualTo("USER_INACTIVE");

        String own = "{\"name\":\"Rafael\",\"email\":\"lider@nextalent.dev\",\"jobTitle\":\"Líder\",\"role\":\"LEADER\",\"permissions\":[\"VACANCIES_MANAGE\"]}";
        assertError(put("/users/u-002", leader, own), 409, "INVALID_STATE", "OWN_ACCESS");
    }

    @Test
    void vacancies() {
        assertThat(this.<List<Integer>>field(get("/vacancies", leader), "$[*].number")).containsExactly(1001, 1002, 1003, 1004, 1005, 1006, 1007, 1008, 1009);
        Result created = post("/vacancies", leader, vacancy("2001", ""));
        assertThat(created.status()).isEqualTo(201);
        assertThat(created.<List<String>>read("$.stageIds")).containsExactly("IN_REVIEW", "INTERVIEW", "OFFER");
        assertThat((Object) created.read("$.maxReservations")).isNull();
        assertThat(created.<String>read("$.leaderId")).isEqualTo("u-002");

        assertThat(post("/vacancies", leader, vacancy("2001", "").replace("\"number\":2001,", "")).status()).isEqualTo(400);
        assertThat(post("/vacancies", leader, vacancy("0", "")).status()).isEqualTo(400);
        assertThat(post("/vacancies", leader, vacancy("10.5", "")).status()).isEqualTo(400);
        assertThat(post("/vacancies", leader, vacancy("\"3000\"", "")).status()).isEqualTo(400);
        assertError(post("/vacancies", leader, vacancy("1001", "")), 409, "INVALID_STATE", "VACANCY_NUMBER_IN_USE");
        assertError(put("/vacancies/v-002", leader, vacancy("1001", "")), 409, "INVALID_STATE", "VACANCY_NUMBER_IN_USE");
        assertThat(post("/vacancies", leader, vacancy("2002", "\"maxReservations\":0,")).status()).isEqualTo(400);
        assertThat(post("/vacancies", leader, vacancy("2002", "\"stageIds\":[],")).status()).isEqualTo(400);
        assertThat(post("/vacancies", leader, vacancy("2002", "\"stageIds\":[\"NADA\"],")).status()).isEqualTo(400);
        assertThat(post("/vacancies", leader, vacancy("2002", "\"stageIds\":[\"OFFER\",\"OFFER\"],")).status()).isEqualTo(400);
        assertThat(post("/vacancies", leader, vacancy("2002", "\"extra\":1,")).status()).isEqualTo(400);

        assertThat(put("/vacancies/v-001", leader, vacancy("1001", "\"stageIds\":[\"IN_REVIEW\"],")).status()).isEqualTo(409);
        assertThat(put("/vacancies/v-001", leader, vacancy("1001", "\"maxReservations\":1,")).status()).isEqualTo(400);
        Result edited = put("/vacancies/v-001", leader, vacancy("1500", "\"maxReservations\":2,"));
        assertThat(edited.status()).isEqualTo(200);
        assertThat(edited.<Integer>read("$.number")).isEqualTo(1500);
        assertThat(edited.<Integer>read("$.reservedCount")).isEqualTo(2);
        assertError(post("/reservations", leader, pair("p-001", "v-001")), 409, "RESERVATION_CONFLICT", "RESERVATION_LIMIT");

        Result closed = post("/vacancies/v-001/close", leader, null);
        assertThat(closed.<String>read("$.status")).isEqualTo("CLOSED");
        assertThat(this.<List<String>>field(get("/reservations?vacancyId=v-001", leader), "$[*].status")).containsOnly("CANCELLED");
        assertThat(availability("p-005")).isEqualTo("AVAILABLE");
        assertThat(post("/vacancies/v-001/close", leader, null).status()).isEqualTo(409);
        assertThat(put("/vacancies/v-001", leader, vacancy("1500", "")).status()).isEqualTo(409);
    }

    @Test
    void stages() {
        assertThat(this.<List<String>>field(get("/process-stages", leader), "$[*].id"))
                .containsExactly("IN_REVIEW", "INTERVIEW", "TECH_TEST", "OFFER");
        Result created = post("/process-stages", leader, "{\"name\":\"" + "a".repeat(60) + "\",\"description\":\"\"}");
        assertThat(created.status()).isEqualTo(201);
        String id = created.read("$.id");
        assertThat(id.length()).isLessThanOrEqualTo(64);
        assertThat(post("/process-stages", leader, "{\"name\":\"" + "a".repeat(61) + "\"}").status()).isEqualTo(400);
        Result repeated = post("/process-stages", leader, "{\"name\":\"ENTREVISTA\"}");
        assertThat(repeated.status()).isEqualTo(409);
        assertThat(repeated.code()).isEqualTo("DUPLICATED");
        assertThat(put("/process-stages/" + id, leader, "{\"name\":\"Dinâmica\"}").<String>read("$.name")).isEqualTo("Dinâmica");
        assertError(delete("/process-stages/OFFER", leader), 409, "INVALID_STATE", "STAGE_IN_USE");
        assertThat(delete("/process-stages/" + id, leader).status()).isEqualTo(204);
    }

    @Test
    void selection() {
        Result alex = post("/compatibility", leader, pair("p-001", "v-001"));
        assertThat(alex.<Number>read("$.technicalScore").doubleValue()).isEqualTo(100);
        assertThat(alex.<Number>read("$.behavioralScore").doubleValue()).isEqualTo(75);
        assertThat(alex.<Number>read("$.overallScore").doubleValue()).isEqualTo(87.5);
        assertThat(post("/compatibility", leader, pair("p-002", "v-001")).<Number>read("$.overallScore").doubleValue()).isEqualTo(75);
        assertThat(post("/compatibility", leader, pair("p-999", "v-001")).status()).isEqualTo(404);

        assertThat(post("/interests", leader, pair("p-001", "v-001")).status()).isEqualTo(201);
        assertThat(availability("p-001")).isEqualTo("AVAILABLE");
        Result repeated = post("/interests", leader, pair("p-001", "v-001"));
        assertThat(repeated.status()).isEqualTo(409);
        assertThat(repeated.code()).isEqualTo("RESERVATION_CONFLICT");

        Result reserved = post("/reservations", leader, pair("p-001", "v-001"));
        assertThat(reserved.status()).isEqualTo(201);
        assertThat(reserved.<String>read("$.stage")).isEqualTo("IN_REVIEW");
        assertThat(reserved.<String>read("$.stageName")).isEqualTo("Em avaliação");
        assertThat(post("/reservations", leader, pair("p-002", "v-001")).status()).isEqualTo(201);
        assertThat(post("/reservations", leader, pair("p-999", "v-001")).status()).isEqualTo(404);
        assertError(post("/reservations", leader, pair("p-001", "v-001")), 409, "RESERVATION_CONFLICT", "ALREADY_IN_PROCESS");
        assertError(post("/reservations", leader, pair("p-001", "v-002")), 409, "RESERVATION_CONFLICT", "PARTICIPANT_RESERVED");

        String path = "/reservations/" + reserved.read("$.id");
        assertThat(post(path + "/stage", leader, "{\"stage\":\"TECH_TEST\"}").status()).isEqualTo(400);
        assertThat(post(path + "/stage", leader, "{\"stage\":\"INTERVIEW\"}").<String>read("$.stageName")).isEqualTo("Entrevista");
        assertThat(post(path + "/stage", leader, "{\"stage\":\"REJECTED\"}").<String>read("$.status")).isEqualTo("REJECTED");
        assertThat(post(path + "/cancel", leader, null).status()).isEqualTo(409);
        Result again = post("/reservations", leader, pair("p-001", "v-002"));
        assertThat(again.status()).isEqualTo(201);
        assertThat(post("/reservations/" + again.read("$.id") + "/cancel", leader, null).<String>read("$.status")).isEqualTo("CANCELLED");

        assertThat(post("/reservations/r-001/hire", leader, null).<String>read("$.status")).isEqualTo("HIRED");
        assertThat(this.<String>field(get("/vacancies/v-001", leader), "$.status")).isEqualTo("FILLED");
        assertThat(availability("p-005")).isEqualTo("HIRED");
        assertThat(availability("p-007")).isEqualTo("AVAILABLE");
        assertError(post("/reservations", leader, pair("p-005", "v-002")), 409, "RESERVATION_CONFLICT", "PARTICIPANT_HIRED");
        assertThat(post("/reservations/r-001/hire", leader, null).status()).isEqualTo(409);
        assertThat(post("/reservations", leader, pair("p-001", "v-001")).status()).isEqualTo(409);
    }

    @Test
    void simultaneousReservations() throws Exception {
        assertThat(together(() -> post("/reservations", leader, pair("p-001", "v-001")).status(),
                () -> post("/reservations", leader, pair("p-001", "v-002")).status())).containsExactlyInAnyOrder(201, 409);
        String id = post("/vacancies", leader, vacancy("2001", "\"maxReservations\":1,")).read("$.id");
        assertThat(together(() -> post("/reservations", leader, pair("p-002", id)).status(),
                () -> post("/reservations", leader, pair("p-003", id)).status())).containsExactlyInAnyOrder(201, 409);
    }

    @Test
    void cohorts() {
        String input = "{\"name\":\"Turma 11\",\"skills\":[\"java\"],\"capacity\":1,\"completionPoints\":5}";
        assertThat(post("/cohorts", leader, input).status()).isEqualTo(403);
        Result created = post("/cohorts", tutor, input);
        assertThat(created.status()).isEqualTo(201);
        assertThat(created.<String>read("$.status")).isEqualTo("DRAFT");
        String path = "/cohorts/" + created.read("$.id");
        assertThat(post("/cohorts", tutor, input.replace(":5", ":-1")).status()).isEqualTo(400);
        assertThat(post(path + "/start", tutor, null).status()).isEqualTo(409);

        assertThat(post(path + "/participants", tutor, "{}").status()).isEqualTo(400);
        assertThat(post(path + "/participants", tutor, "{\"participantId\":\"p-001\"}").<Integer>read("$.enrolledCount")).isEqualTo(1);
        assertError(post(path + "/participants", tutor, "{\"participantId\":\"p-002\"}"), 409, "INVALID_STATE", "COHORT_FULL");

        assertThat(post(path + "/publish", tutor, null).<String>read("$.status")).isEqualTo("OPEN");
        assertThat(post(path + "/start", tutor, null).<String>read("$.status")).isEqualTo("IN_PROGRESS");
        assertThat((Object) post(path + "/close", tutor, null).read("$.closedAt")).isNotNull();
        assertThat(put(path, tutor, input).status()).isEqualTo(409);
        assertError(post(path + "/participants", tutor, "{\"participantId\":\"p-002\"}"), 409, "INVALID_STATE", "COHORT_CLOSED");

        String member = "{\"participantId\":\"p-002\"}";
        assertThat(post("/cohorts/c-002/participants", tutor, member).status()).isEqualTo(200);
        assertError(post("/cohorts/c-002/participants", tutor, member), 409, "INVALID_STATE", "ALREADY_ENROLLED");
        assertThat(this.<List<String>>field(get("/participants/p-002", tutor), "$.skills[*].skillId")).contains("cloud", "linux");
        assertThat(delete("/cohorts/c-002/participants/p-002", tutor).status()).isEqualTo(204);
        assertThat(this.<List<String>>field(get("/participants/p-002", tutor), "$.skills[*].skillId")).doesNotContain("cloud", "linux");
        assertThat(delete("/cohorts/c-002/participants/p-002", tutor).status()).isEqualTo(404);
        assertError(delete("/cohorts/c-001/participants/p-001", tutor), 409, "INVALID_STATE", "HAS_EVOLUTIONS");
    }

    @Test
    void participants() {
        assertThat(this.<List<String>>field(get("/participants", leader), "$[*].id")).hasSize(16);
        Result created = post("/participants", tutor, participant("nina@example.com", "\"birthDate\":\"2004-03-15\",\"cohortId\":\"c-002\","));
        assertThat(created.status()).isEqualTo(201);
        assertThat(created.<List<Integer>>read("$.skills[*].level")).containsExactly(1, 1);
        assertThat(created.<String>read("$.birthDate")).isEqualTo("2004-03-15");
        String path = "/participants/" + created.read("$.id");

        assertError(post("/participants", tutor, participant("NINA@example.com", "")), 409, "INVALID_STATE", "EMAIL_IN_USE");
        assertThat(post("/participants", tutor, participant("a@example.com", "\"birthDate\":\"2004-02-31\",")).status()).isEqualTo(400);
        assertThat(post("/participants", tutor, participant("a@example.com", "\"cohortId\":\"c-999\",")).status()).isEqualTo(400);
        assertError(post("/participants", tutor, participant("a@example.com", "\"cohortId\":\"c-004\",")), 409, "INVALID_STATE", "COHORT_CLOSED");
        assertThat(jdbc.queryForObject("select count(*) from participants", Integer.class)).isEqualTo(17);

        Result kept = put(path, tutor, "{\"name\":\"Nina S\",\"email\":\"nina@example.com\"}");
        assertThat(kept.<String>read("$.birthDate")).isEqualTo("2004-03-15");
        assertThat(kept.<String>read("$.city")).isEqualTo("Gaspar, SC");
        assertThat((Object) put(path, tutor, participant("nina@example.com", "\"birthDate\":\"\",")).read("$.birthDate")).isNull();
        assertThat(put(path, tutor, participant("nina@example.com", "\"cohortId\":\"c-001\",")).status()).isEqualTo(400);
        assertThat(put(path, leader, participant("nina@example.com", "")).status()).isEqualTo(403);
    }

    @Test
    void learningRecords() {
        String evolution = "{\"cohortId\":\"c-001\",\"activity\":\"REST API\",\"score\":8.75,\"feedback\":\"\",\"skillLevels\":[{\"skillId\":\"communication\",\"level\":4}]}";
        assertThat(post("/participants/p-001/evolutions", leader, evolution).status()).isEqualTo(403);
        Result created = post("/participants/p-001/evolutions", tutor, evolution);
        assertThat(created.status()).isEqualTo(201);
        assertThat(created.<Number>read("$.score").doubleValue()).isEqualTo(8.75);
        assertThat(this.<List<Integer>>field(get("/participants/p-001", tutor), "$.skills[?(@.skillId=='communication')].level")).containsExactly(4);
        String path = "/participants/p-001/evolutions/" + created.read("$.id");
        assertThat(put(path, leader, evolution).status()).isEqualTo(403);
        assertThat(put(path, tutor, evolution.replace("8.75", "10")).<Number>read("$.score").doubleValue()).isEqualTo(10);
        assertThat(post("/participants/p-001/evolutions", tutor, evolution.replace("c-001", "c-002")).status()).isEqualTo(400);
        assertThat(post("/participants/p-001/evolutions", tutor, evolution.replace("\"cohortId\":\"c-001\",", "")).status()).isEqualTo(400);

        Result dossier = post("/participants/p-001/dossiers", tutor, "{\"title\":\"Avaliação\",\"summary\":\"Resumo\"}");
        assertThat(dossier.status()).isEqualTo(201);
        assertThat(dossier.<String>read("$.authorName")).isEqualTo("Marina Carvalho");
        assertThat(dossier.<String>read("$.authorJobTitle")).isEqualTo("Tutora");
        assertThat(post("/participants/p-001/dossiers", tutor, "{\"title\":\"Avaliação\"}").status()).isEqualTo(400);
        assertThat(post("/participants/p-001/dossiers", leader, "{\"title\":\"A\",\"summary\":\"B\"}").status()).isEqualTo(403);
    }

    @Test
    void restartKeepsEditedData() {
        post("/vacancies/v-001/close", leader, null);
        seed.run();
        assertThat(this.<String>field(get("/vacancies/v-001", leader), "$.status")).isEqualTo("CLOSED");
        assertThat(jdbc.queryForObject("select count(*) from participants", Integer.class)).isEqualTo(16);
        assertThat(jdbc.queryForObject("select count(*) from users", Integer.class)).isEqualTo(3);
    }

    private String availability(String id) {
        return this.<List<String>>field(get("/availability", leader), "$[?(@.participantId=='" + id + "')].status").get(0);
    }

    private String vacancy(String number, String extra) {
        return "{\"number\":" + number + ",\"title\":\"Dev\",\"companyName\":\"Empresa\"," + extra + REQUIREMENTS + "}";
    }

    private String participant(String email, String extra) {
        return "{\"name\":\"Nina Souza\",\"email\":\"" + email + "\",\"city\":\"Gaspar, SC\"," + extra + "\"targetRoles\":[\"QA\"]}";
    }

    private String user(String name, String email, String role, String permissions, String password) {
        return "{\"name\":\"" + name + "\",\"email\":\"" + email + "\",\"jobTitle\":\"RH\",\"role\":\"" + role + "\",\"permissions\":[" + permissions + "],\"active\":true,\"password\":\"" + password + "\"}";
    }
}
