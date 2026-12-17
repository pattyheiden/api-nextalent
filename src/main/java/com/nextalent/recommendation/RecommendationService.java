package com.nextalent.recommendation;

import com.nextalent.common.ApiException;
import com.nextalent.config.AuthPrincipal;
import com.nextalent.reservation.ParticipantService;
import com.nextalent.reservation.ReservationRepository;
import com.nextalent.reservation.ReservationStatus;
import com.nextalent.reservation.SelectionLock;
import com.nextalent.vacancy.Vacancy;
import com.nextalent.vacancy.VacancyRepository;
import com.nextalent.vacancy.VacancyStatus;
import jakarta.validation.constraints.NotBlank;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RecommendationService {

    private static final String SELECT = """
            select rec.*, v.status as vacancy_status,
                   (select r.status from reservations r
                    where r.participant_id = rec.participant_id and r.vacancy_id = rec.vacancy_id
                    order by r.status in ('RESERVED', 'HIRED') desc, r.created_at desc
                    limit 1) as reservation_status
            from recommendations rec
            join vacancies v on v.id = rec.vacancy_id
            """;

    private final JdbcTemplate jdbc;
    private final ParticipantService participants;
    private final VacancyRepository vacancies;
    private final ReservationRepository reservations;
    private final SelectionLock lock;
    private final Clock clock;

    public RecommendationService(
            JdbcTemplate jdbc,
            ParticipantService participants,
            VacancyRepository vacancies,
            ReservationRepository reservations,
            SelectionLock lock,
            Clock clock
    ) {
        this.jdbc = jdbc;
        this.participants = participants;
        this.vacancies = vacancies;
        this.reservations = reservations;
        this.lock = lock;
        this.clock = clock;
    }

    public record RecommendationInput(
            @NotBlank String participantId,
            @NotBlank String vacancyId,
            @NotBlank String reason
    ) {
    }

    public record RecommendationResponse(
            String id,
            String participantId,
            String vacancyId,
            String reason,
            String status,
            String authorId,
            String authorName,
            String authorJobTitle,
            Instant createdAt
    ) {
    }

    public List<RecommendationResponse> list(String participantId, String vacancyId) {
        return jdbc.query(SELECT + """
                where (?::text is null or rec.participant_id = ?)
                  and (?::text is null or rec.vacancy_id = ?)
                order by rec.created_at desc, rec.id
                """, this::toResponse, participantId, participantId, vacancyId, vacancyId);
    }

    @Transactional
    public RecommendationResponse create(RecommendationInput input, AuthPrincipal author) {
        String reason = input.reason().trim();
        if (reason.length() > 1000) {
            throw ApiException.validation("reason must have 1 to 1000 characters");
        }
        lock.acquire();
        participants.requireParticipant(input.participantId());
        Vacancy vacancy = vacancies.findById(input.vacancyId())
                .orElseThrow(() -> ApiException.notFound("Vacancy not found: " + input.vacancyId()));
        if (vacancy.getStatus() != VacancyStatus.OPEN) {
            throw ApiException.invalidState("Vacancy is not OPEN");
        }
        if (reservations.existsByParticipantIdAndStatus(input.participantId(), ReservationStatus.HIRED)) {
            throw ApiException.conflict("INVALID_STATE", "PARTICIPANT_HIRED", "Participant already hired");
        }
        if (!list(input.participantId(), input.vacancyId()).isEmpty()) {
            throw ApiException.conflict("INVALID_STATE", "ALREADY_RECOMMENDED", "Participant was already recommended");
        }
        String id = "rec-" + UUID.randomUUID().toString().substring(0, 8);
        jdbc.update("""
                        insert into recommendations(id, participant_id, vacancy_id, reason, author_id, author_name,
                                author_job_title, created_at)
                        values (?, ?, ?, ?, ?, ?, ?, ?)
                        """,
                id, input.participantId(), input.vacancyId(), reason, author.identityId(), author.name(),
                author.jobTitle(), Timestamp.from(clock.instant().truncatedTo(ChronoUnit.SECONDS)));
        return find(id);
    }

    @Transactional
    public void delete(String id, AuthPrincipal author) {
        lock.acquire();
        RecommendationResponse recommendation = find(id);
        if (!recommendation.authorId().equals(author.identityId())) {
            throw ApiException.forbidden("Only the author can delete the recommendation");
        }
        if (!"SENT".equals(recommendation.status())) {
            throw ApiException.invalidState("Recommendation was already used");
        }
        jdbc.update("delete from recommendations where id = ?", id);
    }

    private RecommendationResponse find(String id) {
        return jdbc.query(SELECT + "where rec.id = ?", this::toResponse, id).stream().findFirst()
                .orElseThrow(() -> ApiException.notFound("Recommendation not found: " + id));
    }

    private RecommendationResponse toResponse(ResultSet row, int index) throws SQLException {
        return new RecommendationResponse(
                row.getString("id"),
                row.getString("participant_id"),
                row.getString("vacancy_id"),
                row.getString("reason"),
                status(row.getString("reservation_status"), row.getString("vacancy_status")),
                row.getString("author_id"),
                row.getString("author_name"),
                row.getString("author_job_title"),
                row.getTimestamp("created_at").toInstant()
        );
    }

    private String status(String reservationStatus, String vacancyStatus) {
        if (reservationStatus == null) {
            return "OPEN".equals(vacancyStatus) ? "SENT" : "VACANCY_CLOSED";
        }
        return switch (reservationStatus) {
            case "RESERVED" -> "IN_PROCESS";
            case "HIRED" -> "HIRED";
            default -> "NOT_SELECTED";
        };
    }
}
