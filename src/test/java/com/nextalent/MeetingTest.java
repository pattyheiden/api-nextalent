package com.nextalent;

import static org.assertj.core.api.Assertions.assertThat;

import com.nextalent.config.DemoSeed;
import com.sun.net.httpserver.HttpServer;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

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
class MeetingTest extends ApiTestSupport {
    private static final EmbeddedPostgres POSTGRES = startPostgres();
    private static final List<String> VIDEO_CALLS = new CopyOnWriteArrayList<>();
    private static final HttpServer VIDEO = startVideo();
    private static boolean videoFails;

    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    DemoSeed seed;

    String leader, tutor, paula;
    Instant start;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        configure(registry, POSTGRES);
        registry.add("app.video.daily-api-key", () -> "chave-de-teste");
        registry.add("app.video.daily-api-url", () -> "http://localhost:" + VIDEO.getAddress().getPort());
    }

    @AfterAll
    static void stop() throws Exception {
        TestClock.ahead = Duration.ZERO;
        VIDEO.stop(0);
        POSTGRES.close();
    }

    @BeforeEach
    void reset() {
        TestClock.ahead = Duration.ZERO;
        videoFails = false;
        VIDEO_CALLS.clear();
        jdbc.execute("truncate users, vacancies, cohorts, participants, reservations, interests, dossiers, evolutions, meetings cascade");
        seed.run();
        leader = login("lider@nextalent.dev", "demo123").read("$.token");
        tutor = login("tutor@nextalent.dev", "demo123").read("$.token");
        paula = login("paula@nextalent.dev", "demo123").read("$.token");
        start = Instant.now().truncatedTo(ChronoUnit.HOURS).plus(5, ChronoUnit.DAYS);
    }

    @Test
    void demoMeetings() {
        Instant now = Instant.now();
        String period = "?from=" + now.minus(3, ChronoUnit.DAYS) + "&to=" + now.plus(3, ChronoUnit.DAYS);
        assertThat(this.<List<String>>field(get("/meetings" + period, leader), "$[*].id")).containsExactly("m-003", "m-001", "m-002");
        assertThat(this.<List<String>>field(get("/meetings" + period, paula), "$[*].id")).containsExactly("m-002");
        String code = jdbc.queryForObject("select code from meetings where id = 'm-001'", String.class);
        assertThat(code).hasSize(20);
        assertThat(this.<String>field(get("/public/meetings/" + code, null), "$.state")).isEqualTo("OPEN");
    }

    @Test
    void eachPersonSeesOnlyTheirMeetings() {
        Result created = post("/meetings", leader, input(start, 60, "p-001", "u-001"));
        assertThat(created.status()).isEqualTo(201);
        assertThat(created.<String>read("$.hostName")).isEqualTo("Rafael Lima");
        assertThat(created.<String>read("$.participantName")).isEqualTo("Alex Demo");
        assertThat(created.<Integer>read("$.vacancyNumber")).isEqualTo(1001);
        assertThat(created.<String>read("$.attendees[0].name")).isEqualTo("Marina Carvalho");
        assertThat(created.<String>read("$.startsAt")).isEqualTo(start.toString());
        assertThat(listDay(leader)).hasSize(1);
        assertThat(listDay(tutor)).hasSize(1);
        assertThat(listDay(paula)).isEmpty();
        assertThat(get("/meetings/people", leader).<List<String>>read("$[*].id")).containsExactly("u-001", "u-003", "u-002");
        assertThat(get("/meetings/people", null).status()).isEqualTo(401);
        put("/users/u-003", leader, "{\"name\":\"Paula\",\"email\":\"paula@nextalent.dev\",\"jobTitle\":\"Líder\",\"role\":\"LEADER\",\"permissions\":[]}");
        assertThat(get("/meetings/people", paula).status()).isEqualTo(403);
    }

    @Test
    void validationAndConflicts() throws Exception {
        assertThat(post("/meetings", leader, input(start, 60, null)).status()).isEqualTo(400);
        assertThat(post("/meetings", leader, input(start, 20, "p-001")).status()).isEqualTo(400);
        assertThat(post("/meetings", leader, input(start, 60, "p-001", "u-002")).status()).isEqualTo(400);
        assertThat(post("/meetings", leader, "{}").status()).isEqualTo(400);
        assertThat(post("/meetings", leader, input(start, 60, "p-999")).status()).isEqualTo(404);
        assertError(post("/meetings", leader, input(start.minus(10, ChronoUnit.DAYS), 60, "p-001")), 409, "INVALID_STATE", "MEETING_IN_PAST");

        assertThat(together(() -> post("/meetings", leader, input(start, 60, "p-001")).status(),
                () -> post("/meetings", tutor, input(start.plusSeconds(1800), 60, "p-001")).status())).containsExactlyInAnyOrder(201, 409);
        assertError(post("/meetings", paula, input(start.plusSeconds(1800), 30, "p-001")), 409, "INVALID_STATE", "MEETING_CONFLICT");
        assertThat(post("/meetings", paula, input(start.plusSeconds(7200), 30, "p-001")).status()).isEqualTo(201);
    }

    @Test
    void onlyTheHostChangesTheMeeting() {
        String path = "/meetings/" + post("/meetings", leader, input(start, 60, "p-001", "u-001")).read("$.id");
        assertThat(post(path + "/cancel", tutor, null).status()).isEqualTo(403);
        assertThat(post(path + "/cancel", paula, null).status()).isEqualTo(404);
        Result edited = put(path, leader, input(start, 30, "p-001", "u-003"));
        assertThat(edited.<Integer>read("$.durationMinutes")).isEqualTo(30);
        assertThat(edited.<String>read("$.attendees[0].id")).isEqualTo("u-003");
        assertThat(post(path + "/cancel", leader, null).<String>read("$.status")).isEqualTo("CANCELLED");
        assertThat(VIDEO_CALLS).anyMatch(call -> call.startsWith("DELETE /rooms/nextalent-"));
        assertError(put(path, leader, input(start, 60, "p-001")), 409, "INVALID_STATE", "MEETING_CANCELLED");
    }

    @Test
    void guestJoinsWithoutLogin() {
        String path = "/public/meetings/" + post("/meetings", leader, input(start, 60, "p-001")).read("$.code");
        assertThat(get(path, null).<String>read("$.state")).isEqualTo("WAITING");
        assertError(post(path + "/join", null, "{\"name\":\"Alex\"}"), 409, "INVALID_STATE", "MEETING_NOT_OPEN");

        TestClock.ahead = Duration.between(Instant.now(), start).minusMinutes(14);
        assertThat(post(path + "/join", null, "{\"name\":\" \"}").status()).isEqualTo(400);
        Result guest = post(path + "/join", null, "{\"name\":\"Alex\"}");
        assertThat(guest.<String>read("$.roomUrl")).isEqualTo("https://exemplo.daily.co/sala");
        assertThat(guest.<String>read("$.token")).isEqualTo("acesso");
        assertThat(VIDEO_CALLS).anyMatch(call -> call.startsWith("POST /rooms ") && call.contains("\"private\""));
        assertThat(VIDEO_CALLS.getLast()).contains("\"user_name\":\"Alex\"", "\"is_owner\":false", "\"knocking\":true");
        assertThat(VIDEO_CALLS).anyMatch(call -> call.startsWith("POST /rooms ") && call.contains("\"enable_knocking\":true"));
        assertThat(guest.<String>read("$.role")).isEqualTo("GUEST");
        assertThat(guest.<String>read("$.meetingId")).isNull();

        assertThat(post(path + "/join", leader, "{\"name\":\"Outro\"}").status()).isEqualTo(200);
        assertThat(VIDEO_CALLS.getLast()).contains("\"user_name\":\"Rafael Lima\"", "\"is_owner\":true", "\"knocking\":false");

        videoFails = true;
        assertError(post(path + "/join", null, "{\"name\":\"Alex\"}"), 503, "DEPENDENCY_UNAVAILABLE", "VIDEO_UNAVAILABLE");

        TestClock.ahead = TestClock.ahead.plusHours(2);
        assertError(post(path + "/join", null, "{\"name\":\"Alex\"}"), 409, "INVALID_STATE", "MEETING_ENDED");
        assertThat(get("/public/meetings/nao-existe", null).status()).isEqualTo(404);
    }

    @Test
    void hostEndsTheCallForEveryone() {
        Result created = post("/meetings", leader, input(start, 60, "p-001", "u-001"));
        String path = "/meetings/" + created.read("$.id");
        String room = "/public/meetings/" + created.read("$.code");
        assertError(post(path + "/end", leader, null), 409, "INVALID_STATE", "MEETING_NOT_OPEN");

        TestClock.ahead = Duration.between(Instant.now(), start).plusMinutes(20);
        assertThat(post(room + "/join", tutor, "{\"name\":\"Marina\"}").<String>read("$.role")).isEqualTo("MEMBER");
        assertThat(VIDEO_CALLS.getLast()).contains("\"canAdmin\":[\"participants\"]", "\"knocking\":false");
        assertThat(post(room + "/join", paula, "{\"name\":\"Paula\"}").<String>read("$.role")).isEqualTo("GUEST");
        assertThat(post(path + "/end", tutor, null).status()).isEqualTo(403);
        assertThat(post(path + "/end", paula, null).status()).isEqualTo(404);
        assertThat(post(path + "/end", null, null).status()).isEqualTo(401);

        Result ended = post(path + "/end", leader, null);
        assertThat(ended.<String>read("$.status")).isEqualTo("ENDED");
        assertThat(ended.<Integer>read("$.durationMinutes")).isBetween(19, 21);
        assertThat(VIDEO_CALLS.getLast()).startsWith("DELETE /rooms/nextalent-");
        assertThat(get(room, null).<String>read("$.state")).isEqualTo("ENDED");
        assertError(post(room + "/join", leader, "{\"name\":\"Rafael\"}"), 409, "INVALID_STATE", "MEETING_ENDED");
        assertError(post(path + "/cancel", leader, null), 409, "INVALID_STATE", "MEETING_ENDED");
        assertThat(post("/meetings", leader, input(start.plusSeconds(1800), 30, "p-001")).status()).isEqualTo(201);
    }

    private static HttpServer startVideo() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            server.createContext("/", exchange -> {
                String path = exchange.getRequestURI().getPath();
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                VIDEO_CALLS.add(exchange.getRequestMethod() + " " + path + " " + body);
                boolean missing = path.startsWith("/rooms/") && "POST".equals(exchange.getRequestMethod());
                String reply = path.equals("/meeting-tokens") ? "{\"token\":\"acesso\"}" : "{\"url\":\"https://exemplo.daily.co/sala\"}";
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(videoFails ? 500 : missing ? 404 : 200, reply.length());
                exchange.getResponseBody().write(reply.getBytes(StandardCharsets.UTF_8));
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private List<Object> listDay(String token) {
        return get("/meetings?from=" + start.minusSeconds(3600) + "&to=" + start.plusSeconds(7200), token).read("$");
    }

    private String input(Instant startsAt, int minutes, String participant, String... attendees) {
        String people = attendees.length == 0 ? "" : "\"" + String.join("\",\"", attendees) + "\"";
        return "{\"title\":\"Entrevista\",\"notes\":\"\",\"startsAt\":\"" + startsAt + "\",\"durationMinutes\":" + minutes
                + ",\"participantId\":" + (participant == null ? "null" : "\"" + participant + "\"")
                + ",\"vacancyId\":\"v-001\",\"attendeeIds\":[" + people + "]}";
    }
}
