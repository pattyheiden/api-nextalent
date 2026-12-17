package com.nextalent.reservation;

import com.nextalent.common.ApiException;
import com.nextalent.common.Ratings;
import com.nextalent.config.AuthPrincipal;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class EvaluationService {

    private static final List<String> CRITERIA =
            List.of("communication", "technical", "experience", "cultureFit", "motivation");

    private final JdbcTemplate jdbc;
    private final Clock clock;

    public EvaluationService(JdbcTemplate jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    public record EvaluationInput(String notes, Map<String, Integer> ratings) {
    }

    public record EvaluationResponse(
            String notes,
            Map<String, Integer> ratings,
            int interestPercent,
            String authorName,
            String authorJobTitle,
            Instant updatedAt
    ) {
    }

    public void validate(EvaluationInput input) {
        String notes = input.notes() == null ? "" : input.notes().trim();
        if (notes.isEmpty() || notes.length() > 4000) {
            throw ApiException.validation("notes must have 1 to 4000 characters");
        }
        Ratings.validate(input.ratings(), CRITERIA);
    }

    public void save(String reservationId, EvaluationInput input, AuthPrincipal author) {
        Map<String, Integer> ratings = input.ratings();
        jdbc.update("""
                        insert into reservation_evaluations(reservation_id, notes, communication, technical, experience,
                                culture_fit, motivation, interest_percent, author_name, author_job_title, updated_at)
                        values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        on conflict (reservation_id) do update set
                                notes = excluded.notes,
                                communication = excluded.communication,
                                technical = excluded.technical,
                                experience = excluded.experience,
                                culture_fit = excluded.culture_fit,
                                motivation = excluded.motivation,
                                interest_percent = excluded.interest_percent,
                                author_name = excluded.author_name,
                                author_job_title = excluded.author_job_title,
                                updated_at = excluded.updated_at
                        """,
                reservationId, input.notes().trim(), ratings.get("communication"), ratings.get("technical"),
                ratings.get("experience"), ratings.get("cultureFit"), ratings.get("motivation"),
                Ratings.percent(ratings), author.name(), author.jobTitle(),
                Timestamp.from(clock.instant().truncatedTo(ChronoUnit.SECONDS)));
    }

    public EvaluationResponse find(String reservationId) {
        return jdbc.query("select * from reservation_evaluations where reservation_id = ?",
                row -> row.next() ? toResponse(row) : null, reservationId);
    }

    private EvaluationResponse toResponse(ResultSet row) throws SQLException {
        Map<String, Integer> ratings = new LinkedHashMap<>();
        ratings.put("communication", row.getInt("communication"));
        ratings.put("technical", row.getInt("technical"));
        ratings.put("experience", row.getInt("experience"));
        ratings.put("cultureFit", row.getInt("culture_fit"));
        ratings.put("motivation", row.getInt("motivation"));
        return new EvaluationResponse(row.getString("notes"), ratings, row.getInt("interest_percent"),
                row.getString("author_name"), row.getString("author_job_title"),
                row.getTimestamp("updated_at").toInstant());
    }
}
