package com.nextalent.followup;

import com.nextalent.common.ApiException;
import com.nextalent.common.Ratings;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FollowUpService {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final List<Integer> DAYS = List.of(30, 60, 90);
    private static final int LAST_DAY = 90;
    private static final int OPEN_DAYS_BEFORE = 7;
    private static final int MAX_START_DELAY = 180;
    private static final Set<String> DECISIONS = Set.of("CONFIRMED", "NOT_CONFIRMED");
    private static final List<String> CRITERIA =
            List.of("adaptation", "delivery", "learning", "autonomy", "engagement");
    private static final String SELECT = """
            select f.*, r.participant_id, r.vacancy_id
            from follow_ups f
            join reservations r on r.id = f.reservation_id
            """;

    private final JdbcTemplate jdbc;
    private final Clock clock;

    public FollowUpService(JdbcTemplate jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    public record StartInput(String startDate) {
    }

    public record ReviewInput(Map<String, Integer> ratings, String notes, String nextSteps, String decision) {
    }

    public record ReviewResponse(
            Map<String, Integer> ratings,
            int percent,
            String notes,
            String nextSteps,
            String authorName,
            Instant updatedAt
    ) {
    }

    public record CheckpointResponse(int day, LocalDate dueDate, String status, ReviewResponse review) {
    }

    public record FollowUpResponse(
            String id,
            String participantId,
            String vacancyId,
            LocalDate hiredDate,
            LocalDate startDate,
            LocalDate endDate,
            int currentDay,
            String status,
            List<CheckpointResponse> checkpoints
    ) {
    }

    private record FollowUpRow(
            String id,
            String participantId,
            String vacancyId,
            LocalDate hiredDate,
            LocalDate startDate,
            String status
    ) {
    }

    @Transactional(readOnly = true)
    public List<FollowUpResponse> list() {
        return jdbc.query(SELECT + "order by f.start_date, f.reservation_id", this::toRow).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void start(String reservationId) {
        Date today = Date.valueOf(today());
        jdbc.update("insert into follow_ups(reservation_id, hired_date, start_date) values (?, ?, ?)",
                reservationId, today, today);
    }

    @Transactional
    public FollowUpResponse changeStart(String id, StartInput input) {
        FollowUpResponse followUp = find(id);
        LocalDate startDate = parseDate(input.startDate());
        LocalDate hiredDate = followUp.hiredDate();
        if (startDate.isBefore(hiredDate) || startDate.isAfter(hiredDate.plusDays(MAX_START_DELAY))) {
            throw ApiException.validation("startDate must be up to 180 days after the hiring date");
        }
        if (followUp.checkpoints().stream().anyMatch(checkpoint -> checkpoint.review() != null)) {
            throw conflict("FOLLOW_UP_STARTED", "Follow-up already has reviews");
        }
        jdbc.update("update follow_ups set start_date = ? where reservation_id = ?", Date.valueOf(startDate), id);
        return find(id);
    }

    @Transactional
    public FollowUpResponse review(String id, String day, ReviewInput input, String authorName) {
        FollowUpResponse followUp = find(id);
        CheckpointResponse checkpoint = followUp.checkpoints().stream()
                .filter(item -> String.valueOf(item.day()).equals(day))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("Checkpoint not found: " + day));
        boolean last = checkpoint.day() == LAST_DAY;
        validate(input, last);
        if (!followUp.status().equals("IN_PROGRESS")) {
            throw conflict("FOLLOW_UP_FINISHED", "Follow-up is finished");
        }
        if (checkpoint.status().equals("UPCOMING")) {
            throw conflict("CHECKPOINT_NOT_OPEN", "Checkpoint is not open yet");
        }
        save(id, checkpoint.day(), input, authorName);
        if (last) {
            jdbc.update("update follow_ups set status = ? where reservation_id = ?", input.decision(), id);
        }
        return find(id);
    }

    private void validate(ReviewInput input, boolean last) {
        Ratings.validate(input.ratings(), CRITERIA);
        String notes = text(input.notes());
        if (notes.isEmpty() || notes.length() > 2000) {
            throw ApiException.validation("notes must have 1 to 2000 characters");
        }
        if (text(input.nextSteps()).length() > 1000) {
            throw ApiException.validation("nextSteps must have at most 1000 characters");
        }
        String decision = input.decision();
        boolean validDecision = last ? decision != null && DECISIONS.contains(decision) : decision == null;
        if (!validDecision) {
            throw ApiException.validation("decision is required only on day 90");
        }
    }

    private void save(String id, int day, ReviewInput input, String authorName) {
        Map<String, Integer> ratings = input.ratings();
        jdbc.update("""
                        insert into follow_up_reviews(reservation_id, day, adaptation, delivery, learning, autonomy,
                                engagement, percent, notes, next_steps, author_name, updated_at)
                        values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        on conflict (reservation_id, day) do update set
                                adaptation = excluded.adaptation,
                                delivery = excluded.delivery,
                                learning = excluded.learning,
                                autonomy = excluded.autonomy,
                                engagement = excluded.engagement,
                                percent = excluded.percent,
                                notes = excluded.notes,
                                next_steps = excluded.next_steps,
                                author_name = excluded.author_name,
                                updated_at = excluded.updated_at
                        """,
                id, day, ratings.get("adaptation"), ratings.get("delivery"), ratings.get("learning"),
                ratings.get("autonomy"), ratings.get("engagement"), Ratings.percent(ratings),
                text(input.notes()), text(input.nextSteps()), authorName,
                Timestamp.from(clock.instant().truncatedTo(ChronoUnit.SECONDS)));
    }

    private FollowUpResponse find(String id) {
        return jdbc.query(SELECT + "where f.reservation_id = ? for update of f", this::toRow, id).stream()
                .findFirst()
                .map(this::toResponse)
                .orElseThrow(() -> ApiException.notFound("Follow-up not found: " + id));
    }

    private FollowUpRow toRow(ResultSet row, int index) throws SQLException {
        return new FollowUpRow(
                row.getString("reservation_id"),
                row.getString("participant_id"),
                row.getString("vacancy_id"),
                row.getObject("hired_date", LocalDate.class),
                row.getObject("start_date", LocalDate.class),
                row.getString("status")
        );
    }

    private FollowUpResponse toResponse(FollowUpRow row) {
        LocalDate startDate = row.startDate();
        Map<Integer, ReviewResponse> reviews = reviewsOf(row.id());
        List<CheckpointResponse> checkpoints = DAYS.stream()
                .map(day -> new CheckpointResponse(day, dueDate(startDate, day),
                        checkpointStatus(startDate, day, reviews), reviews.get(day)))
                .toList();
        long currentDay = ChronoUnit.DAYS.between(startDate, today()) + 1;
        return new FollowUpResponse(
                row.id(),
                row.participantId(),
                row.vacancyId(),
                row.hiredDate(),
                startDate,
                dueDate(startDate, LAST_DAY),
                Math.clamp(currentDay, 0, LAST_DAY),
                row.status(),
                checkpoints
        );
    }

    private Map<Integer, ReviewResponse> reviewsOf(String id) {
        return jdbc.query("select * from follow_up_reviews where reservation_id = ?", row -> {
            Map<Integer, ReviewResponse> reviews = new HashMap<>();
            while (row.next()) {
                Map<String, Integer> ratings = new LinkedHashMap<>();
                for (String criterion : CRITERIA) {
                    ratings.put(criterion, row.getInt(criterion));
                }
                reviews.put(row.getInt("day"), new ReviewResponse(ratings, row.getInt("percent"),
                        row.getString("notes"), row.getString("next_steps"), row.getString("author_name"),
                        row.getTimestamp("updated_at").toInstant()));
            }
            return reviews;
        }, id);
    }

    private String checkpointStatus(LocalDate startDate, int day, Map<Integer, ReviewResponse> reviews) {
        if (reviews.containsKey(day)) {
            return "DONE";
        }
        if (day > 30 && !reviews.containsKey(day - 30)) {
            return "UPCOMING";
        }
        long remaining = ChronoUnit.DAYS.between(today(), dueDate(startDate, day));
        if (remaining < 0) {
            return "LATE";
        }
        return remaining <= OPEN_DAYS_BEFORE ? "OPEN" : "UPCOMING";
    }

    private LocalDate dueDate(LocalDate startDate, int day) {
        return startDate.plusDays(day - 1);
    }

    private LocalDate today() {
        return LocalDate.ofInstant(clock.instant(), ZONE);
    }

    private LocalDate parseDate(String value) {
        try {
            return LocalDate.parse(text(value));
        } catch (DateTimeParseException ex) {
            throw ApiException.validation("startDate must be a valid ISO date");
        }
    }

    private String text(String value) {
        return value == null ? "" : value.trim();
    }

    private ApiException conflict(String reason, String message) {
        return ApiException.conflict("INVALID_STATE", reason, message);
    }
}
