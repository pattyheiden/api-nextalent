package com.nextalent.waitlist;

import com.nextalent.common.ApiException;
import com.nextalent.config.AuthPrincipal;
import com.nextalent.reservation.HiringDtos.PairInput;
import com.nextalent.reservation.ParticipantService;
import com.nextalent.reservation.ReservationRepository;
import com.nextalent.reservation.ReservationStatus;
import com.nextalent.reservation.SelectionLock;
import com.nextalent.vacancy.Vacancy;
import com.nextalent.vacancy.VacancyRepository;
import com.nextalent.vacancy.VacancyStatus;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WaitlistService {

    private static final Duration PRIORITY = Duration.ofHours(48);
    private static final String SELECT = """
            select * from (
                select w.*, case when w.status in ('WAITING', 'READY') then
                    row_number() over (partition by w.participant_id, w.status in ('WAITING', 'READY')
                                       order by w.created_at, w.sequence)
                    + (select count(*) from reservations r
                       where r.participant_id = w.participant_id and r.status = 'RESERVED') end as position
                from waitlist_entries w
            ) entries
            """;

    private final JdbcTemplate jdbc;
    private final ParticipantService participants;
    private final VacancyRepository vacancies;
    private final ReservationRepository reservations;
    private final SelectionLock lock;
    private final Clock clock;

    public WaitlistService(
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

    public record WaitlistEntry(
            String id,
            String participantId,
            String vacancyId,
            String status,
            Integer position,
            String requestedById,
            String requestedByName,
            Instant createdAt,
            Instant expiresAt
    ) {
    }

    @Transactional
    public List<WaitlistEntry> list() {
        lock.acquire();
        refresh();
        return jdbc.query(SELECT + "order by created_at, sequence", this::toEntry);
    }

    @Transactional
    public WaitlistEntry join(PairInput input, AuthPrincipal user) {
        lock.acquire();
        refresh();
        participants.requireParticipant(input.participantId());
        Vacancy vacancy = vacancies.findById(input.vacancyId())
                .orElseThrow(() -> ApiException.notFound("Vacancy not found: " + input.vacancyId()));
        if (vacancy.getStatus() != VacancyStatus.OPEN) {
            throw ApiException.invalidState("Vacancy is not OPEN");
        }
        if (reservations.existsByParticipantIdAndStatus(input.participantId(), ReservationStatus.HIRED)) {
            throw conflict("PARTICIPANT_HIRED", "Participant already hired");
        }
        boolean inProcess = reservations.findByVacancyIdAndStatus(vacancy.getId(), ReservationStatus.RESERVED).stream()
                .anyMatch(reservation -> reservation.getParticipantId().equals(input.participantId()));
        if (inProcess) {
            throw conflict("ALREADY_IN_PROCESS", "Participant is already in this selection process");
        }
        List<WaitlistEntry> queue = queueOf(input.participantId());
        if (queue.stream().anyMatch(entry -> entry.vacancyId().equals(vacancy.getId()))) {
            throw conflict("ALREADY_IN_WAITLIST", "Vacancy is already in the waitlist");
        }
        if (!reservations.existsByParticipantIdAndStatus(input.participantId(), ReservationStatus.RESERVED)) {
            throw conflict("PARTICIPANT_AVAILABLE", "Only reserved participants have a waitlist");
        }
        String id = "w-" + UUID.randomUUID().toString().substring(0, 8);
        jdbc.update("""
                insert into waitlist_entries(id, participant_id, vacancy_id, requested_by_id, requested_by_name, created_at)
                values (?, ?, ?, ?, ?, ?)
                """, id, input.participantId(), vacancy.getId(), user.identityId(), user.name(), Timestamp.from(now()));
        return find(id);
    }

    @Transactional
    public void leave(String id, AuthPrincipal user) {
        lock.acquire();
        refresh();
        WaitlistEntry entry = find(id);
        if (!entry.requestedById().equals(user.identityId())) {
            throw ApiException.forbidden("Only who joined can leave the waitlist");
        }
        if (entry.position() == null) {
            throw ApiException.invalidState("Waitlist entry is not active");
        }
        close(id, "CANCELLED");
        refresh();
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void requirePriority(String participantId, String vacancyId) {
        refresh();
        boolean blocked = queueOf(participantId).stream()
                .anyMatch(entry -> entry.status().equals("READY") && !entry.vacancyId().equals(vacancyId));
        if (blocked) {
            throw ApiException.conflict("RESERVATION_CONFLICT", "WAITLIST_PRIORITY",
                    "Another vacancy has priority in the waitlist");
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void fulfill(String participantId, String vacancyId) {
        queueOf(participantId).stream()
                .filter(entry -> entry.vacancyId().equals(vacancyId))
                .forEach(entry -> close(entry.id(), "FULFILLED"));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void refresh() {
        jdbc.update("""
                update waitlist_entries w set status = 'CANCELLED', expires_at = null
                where w.status in ('WAITING', 'READY')
                  and (exists (select 1 from reservations r
                               where r.participant_id = w.participant_id and r.status = 'HIRED')
                    or exists (select 1 from vacancies v where v.id = w.vacancy_id and v.status <> 'OPEN'))
                """);
        List<String> available = jdbc.queryForList("""
                select distinct w.participant_id from waitlist_entries w
                where w.status in ('WAITING', 'READY')
                  and not exists (select 1 from reservations r
                                  where r.participant_id = w.participant_id and r.status = 'RESERVED')
                """, String.class);
        available.forEach(this::callNext);
    }

    private void callNext(String participantId) {
        for (WaitlistEntry entry : queueOf(participantId)) {
            if (entry.status().equals("WAITING")) {
                jdbc.update("update waitlist_entries set status = 'READY', expires_at = ? where id = ?",
                        Timestamp.from(now().plus(PRIORITY)), entry.id());
                return;
            }
            if (entry.expiresAt().isAfter(clock.instant())) {
                return;
            }
            close(entry.id(), "EXPIRED");
        }
    }

    private List<WaitlistEntry> queueOf(String participantId) {
        return jdbc.query(SELECT + "where participant_id = ? and position is not null order by position",
                this::toEntry, participantId);
    }

    private WaitlistEntry find(String id) {
        return jdbc.query(SELECT + "where id = ?", this::toEntry, id).stream().findFirst()
                .orElseThrow(() -> ApiException.notFound("Waitlist entry not found: " + id));
    }

    private void close(String id, String status) {
        jdbc.update("update waitlist_entries set status = ?, expires_at = null where id = ?", status, id);
    }

    private ApiException conflict(String reason, String message) {
        return ApiException.conflict("INVALID_STATE", reason, message);
    }

    private Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.SECONDS);
    }

    private WaitlistEntry toEntry(ResultSet row, int index) throws SQLException {
        Timestamp expiresAt = row.getTimestamp("expires_at");
        return new WaitlistEntry(
                row.getString("id"),
                row.getString("participant_id"),
                row.getString("vacancy_id"),
                row.getString("status"),
                row.getObject("position") == null ? null : row.getInt("position"),
                row.getString("requested_by_id"),
                row.getString("requested_by_name"),
                row.getTimestamp("created_at").toInstant(),
                expiresAt == null ? null : expiresAt.toInstant()
        );
    }
}
