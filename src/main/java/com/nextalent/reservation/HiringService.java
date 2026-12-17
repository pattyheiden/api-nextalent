package com.nextalent.reservation;

import com.nextalent.common.ApiException;
import com.nextalent.config.AuthPrincipal;
import com.nextalent.followup.FollowUpService;
import com.nextalent.integration.CompatibilityDtos.CompatibilityInput;
import com.nextalent.integration.CompatibilityDtos.CompatibilityRequirementInput;
import com.nextalent.integration.CompatibilityDtos.CompatibilityResult;
import com.nextalent.reservation.EvaluationService.EvaluationInput;
import com.nextalent.reservation.HiringDtos.AvailabilityResponse;
import com.nextalent.reservation.HiringDtos.InterestResponse;
import com.nextalent.reservation.HiringDtos.PairInput;
import com.nextalent.reservation.HiringDtos.ReservationResponse;
import com.nextalent.vacancy.Vacancy;
import com.nextalent.vacancy.VacancyRepository;
import com.nextalent.vacancy.VacancyStatus;
import com.nextalent.waitlist.WaitlistService;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.jdbc.core.JdbcTemplate;

@Service
public class HiringService {

    private static final Set<ReservationStatus> BLOCKING_STATUSES =
            EnumSet.of(ReservationStatus.RESERVED, ReservationStatus.HIRED);

    private final VacancyRepository vacancyRepository;
    private final InterestRepository interestRepository;
    private final ReservationRepository reservationRepository;
    private final ParticipantService participantService;
    private final EvaluationService evaluationService;
    private final WaitlistService waitlistService;
    private final FollowUpService followUpService;
    private final SelectionLock selectionLock;
    private final TransactionTemplate transactionTemplate;
    private final JdbcTemplate jdbc;

    public HiringService(
            VacancyRepository vacancyRepository,
            InterestRepository interestRepository,
            ReservationRepository reservationRepository,
            ParticipantService participantService,
            EvaluationService evaluationService,
            WaitlistService waitlistService,
            FollowUpService followUpService,
            SelectionLock selectionLock,
            TransactionTemplate transactionTemplate,
            JdbcTemplate jdbc
    ) {
        this.vacancyRepository = vacancyRepository;
        this.interestRepository = interestRepository;
        this.reservationRepository = reservationRepository;
        this.participantService = participantService;
        this.evaluationService = evaluationService;
        this.waitlistService = waitlistService;
        this.followUpService = followUpService;
        this.selectionLock = selectionLock;
        this.transactionTemplate = transactionTemplate;
        this.jdbc = jdbc;
    }

    public List<AvailabilityResponse> listAvailability() {
        List<String> participantIds = participantService.participantIds();
        List<Reservation> blockingReservations = reservationRepository.findByStatusIn(BLOCKING_STATUSES);

        Map<String, AvailabilityStatus> statusByParticipant = new HashMap<>();
        for (Reservation r : blockingReservations) {
            AvailabilityStatus derived = r.getStatus() == ReservationStatus.HIRED
                    ? AvailabilityStatus.HIRED
                    : AvailabilityStatus.RESERVED;
            statusByParticipant.merge(
                    r.getParticipantId(),
                    derived,
                    (current, incoming) -> current == AvailabilityStatus.HIRED ? current : incoming
            );
        }

        return participantIds.stream()
                .map(participantId -> new AvailabilityResponse(
                        participantId,
                        statusByParticipant.getOrDefault(participantId, AvailabilityStatus.AVAILABLE)
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> listReservations(String participantId, String vacancyId, String leaderId) {
        String pFilter = (participantId == null || participantId.isBlank()) ? null : participantId.trim();
        String vFilter = (vacancyId == null || vacancyId.isBlank()) ? null : vacancyId.trim();
        String lFilter = (leaderId == null || leaderId.isBlank()) ? null : leaderId.trim();
        return reservationRepository.findFiltered(pFilter, vFilter, lFilter).stream()
                .map(this::reservationResponse)
                .toList();
    }

    public InterestResponse createInterest(PairInput input, String leaderId) {
        Vacancy vacancy = vacancyRepository.findById(input.vacancyId())
                .orElseThrow(() -> ApiException.notFound("Vacancy not found: " + input.vacancyId()));
        if (vacancy.getStatus() != VacancyStatus.OPEN) {
            throw ApiException.invalidState("Vacancy is not OPEN");
        }

        participantService.requireParticipant(input.participantId());

        return transactionTemplate.execute(status -> {
            Vacancy lockedVacancy = vacancyRepository.findByIdForUpdate(input.vacancyId())
                    .orElseThrow(() -> ApiException.notFound("Vacancy not found: " + input.vacancyId()));
            if (lockedVacancy.getStatus() != VacancyStatus.OPEN) {
                throw ApiException.invalidState("Vacancy is not OPEN");
            }
            if (interestRepository.existsByParticipantIdAndVacancyId(input.participantId(), input.vacancyId())) {
                throw ApiException.reservationConflict("Interest already exists for this participant and vacancy");
            }
            Interest saved = interestRepository.saveAndFlush(
                    new Interest(input.participantId(), lockedVacancy, leaderId)
            );
            return InterestResponse.from(saved);
        });
    }

    public CompatibilityResult analyzeCompatibility(PairInput input, String leaderId) {
        Vacancy vacancy = vacancyRepository.findById(input.vacancyId())
                .orElseThrow(() -> ApiException.notFound("Vacancy not found: " + input.vacancyId()));

        return participantService.compatibility(buildCompatibilityInput(input.participantId(), vacancy));
    }

    public ReservationResponse reserve(PairInput input, String leaderId) {
        Vacancy vacancy = vacancyRepository.findById(input.vacancyId())
                .orElseThrow(() -> ApiException.notFound("Vacancy not found: " + input.vacancyId()));

        participantService.compatibility(buildCompatibilityInput(input.participantId(), vacancy));

        return transactionTemplate.execute(status -> {
            selectionLock.acquire();
            Vacancy lockedVacancy = vacancyRepository.findByIdForUpdate(input.vacancyId())
                    .orElseThrow(() -> ApiException.notFound("Vacancy not found: " + input.vacancyId()));

            if (lockedVacancy.getStatus() != VacancyStatus.OPEN) {
                throw ApiException.invalidState("Vacancy is not OPEN");
            }
            if (reservationRepository.existsByParticipantIdAndStatus(input.participantId(), ReservationStatus.HIRED)) {
                throw new ApiException(org.springframework.http.HttpStatus.CONFLICT, "RESERVATION_CONFLICT", "Participant already hired", Map.of("reason", "PARTICIPANT_HIRED"));
            }
            if (reservationRepository.existsByParticipantIdAndStatus(input.participantId(), ReservationStatus.RESERVED)) {
                boolean same = reservationRepository.findByStatusIn(BLOCKING_STATUSES).stream().anyMatch(r -> r.getParticipantId().equals(input.participantId()) && r.getStatus() == ReservationStatus.RESERVED && r.getVacancy().getId().equals(input.vacancyId()));
                throw new ApiException(org.springframework.http.HttpStatus.CONFLICT, "RESERVATION_CONFLICT", "Participant already in process", Map.of("reason", same ? "ALREADY_IN_PROCESS" : "PARTICIPANT_RESERVED"));
            }
            participantService.requireParticipant(input.participantId());
            waitlistService.requirePriority(input.participantId(), input.vacancyId());
            Integer max = lockedVacancy.getMaxReservations();
            if (max != null && reservationRepository.findByVacancyIdAndStatus(lockedVacancy.getId(), ReservationStatus.RESERVED).size() >= max)
                throw new ApiException(org.springframework.http.HttpStatus.CONFLICT, "RESERVATION_CONFLICT", "Vacancy reservation limit reached", Map.of("reason", "RESERVATION_LIMIT"));

            Reservation saved = reservationRepository.saveAndFlush(
                    new Reservation(input.participantId(), lockedVacancy, leaderId, firstStage(lockedVacancy.getId()))
            );
            waitlistService.fulfill(input.participantId(), input.vacancyId());
            return reservationResponse(saved);
        });
    }

    @Transactional
    public ReservationResponse cancel(String reservationId, String leaderId) {
        selectionLock.acquire();
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> ApiException.notFound("Reservation not found: " + reservationId));

        Vacancy lockedVacancy = vacancyRepository.findByIdForUpdate(reservation.getVacancy().getId())
                .orElseThrow(() -> ApiException.notFound("Vacancy not found"));

        if (reservation.getStatus() != ReservationStatus.RESERVED) {
            throw ApiException.invalidState("Only RESERVED reservations can be cancelled");
        }

        reservation.markCancelled();
        lockedVacancy.setStatus(VacancyStatus.OPEN);
        vacancyRepository.save(lockedVacancy);
        Reservation saved = reservationRepository.saveAndFlush(reservation);
        waitlistService.refresh();
        return reservationResponse(saved);
    }

    public ReservationResponse hire(String reservationId, String leaderId) {
        Reservation preCheck = reservationRepository.findById(reservationId)
                .orElseThrow(() -> ApiException.notFound("Reservation not found: " + reservationId));
        if (preCheck.getStatus() != ReservationStatus.RESERVED) {
            throw ApiException.invalidState("Only RESERVED reservations can be hired");
        }

        Vacancy vacancy = vacancyRepository.findById(preCheck.getVacancy().getId())
                .orElseThrow(() -> ApiException.notFound("Vacancy not found"));

        participantService.compatibility(buildCompatibilityInput(preCheck.getParticipantId(), vacancy));

        return transactionTemplate.execute(status -> {
            selectionLock.acquire();
            Reservation reservation = reservationRepository.findById(reservationId)
                    .orElseThrow(() -> ApiException.notFound("Reservation not found: " + reservationId));

            Vacancy lockedVacancy = vacancyRepository.findByIdForUpdate(reservation.getVacancy().getId())
                    .orElseThrow(() -> ApiException.notFound("Vacancy not found"));

            if (reservation.getStatus() != ReservationStatus.RESERVED) {
                throw ApiException.invalidState("Only RESERVED reservations can be hired");
            }

            reservation.markHired();
            reservationRepository.findByVacancyIdAndStatus(lockedVacancy.getId(), ReservationStatus.RESERVED).stream()
                    .filter(other -> !other.getId().equals(reservation.getId())).forEach(Reservation::markRejected);
            lockedVacancy.setStatus(VacancyStatus.FILLED);
            vacancyRepository.save(lockedVacancy);
            Reservation saved = reservationRepository.saveAndFlush(reservation);
            followUpService.start(saved.getId());
            waitlistService.refresh();
            return reservationResponse(saved);
        });
    }

    private AvailabilityStatus deriveAvailability(List<Reservation> reservations) {
        boolean hasReserved = false;
        for (Reservation r : reservations) {
            if (r.getStatus() == ReservationStatus.HIRED) {
                return AvailabilityStatus.HIRED;
            }
            if (r.getStatus() == ReservationStatus.RESERVED) {
                hasReserved = true;
            }
        }
        return hasReserved ? AvailabilityStatus.RESERVED : AvailabilityStatus.AVAILABLE;
    }

    private CompatibilityInput buildCompatibilityInput(String participantId, Vacancy vacancy) {
        List<CompatibilityRequirementInput> requirements = vacancy.getRequirements().stream()
                .map(r -> new CompatibilityRequirementInput(r.getSkillId(), r.getCategory().name(), r.getMinLevel()))
                .toList();
        return new CompatibilityInput(participantId, vacancy.getId(), requirements);
    }

    @Transactional
    public ReservationResponse evaluate(String reservationId, EvaluationInput input, AuthPrincipal author) {
        selectionLock.acquire();
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> ApiException.notFound("Reservation not found: " + reservationId));
        evaluationService.validate(input);
        if (reservation.getStatus() != ReservationStatus.RESERVED) {
            throw ApiException.invalidState("Only RESERVED reservations can be evaluated");
        }
        evaluationService.save(reservationId, input, author);
        return reservationResponse(reservation);
    }

    @Transactional
    public ReservationResponse moveToStage(String reservationId, String stage) {
        selectionLock.acquire();
        Reservation r = reservationRepository.findById(reservationId).orElseThrow(() -> ApiException.notFound("Reservation not found: " + reservationId));
        if (r.getStatus() != ReservationStatus.RESERVED)
            throw ApiException.invalidState("Only active reservations can move stage");
        if (!"REJECTED".equals(stage)) {
            Boolean valid = jdbc.queryForObject("select exists(select 1 from vacancy_stages where vacancy_id=? and stage_id=?)", Boolean.class, r.getVacancy().getId(), stage);
            if (!Boolean.TRUE.equals(valid)) throw ApiException.validation("Stage is not configured for this vacancy");
        }
        r.moveToStage(stage);
        Reservation saved = reservationRepository.saveAndFlush(r);
        waitlistService.refresh();
        return reservationResponse(saved);
    }

    private String firstStage(String vacancyId) {
        return jdbc.query("select stage_id from vacancy_stages where vacancy_id=? order by position limit 1", rs -> rs.next() ? rs.getString(1) : "IN_REVIEW", vacancyId);
    }

    private ReservationResponse reservationResponse(Reservation r) {
        String name = switch (r.getStage() == null ? "" : r.getStage()) {
            case "HIRED" -> "Contratado";
            case "REJECTED" -> "Não selecionado";
            default ->
                    jdbc.query("select name from process_stages where id=?", rs -> rs.next() ? rs.getString(1) : r.getStage(), r.getStage());
        };
        String reservedByName = jdbc.query("select name from users where id=?", rs -> rs.next() ? rs.getString(1) : "", r.getLeaderId());
        return ReservationResponse.from(r, name, reservedByName, evaluationService.find(r.getId()));
    }
}
