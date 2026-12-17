package com.nextalent.reservation;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nextalent.reservation.EvaluationService.EvaluationResponse;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.List;

public final class HiringDtos {

    private HiringDtos() {
    }

    @JsonIgnoreProperties(ignoreUnknown = false)
    public record PairInput(
            @NotBlank String participantId,
            @NotBlank String vacancyId
    ) {
    }

    public record StageInput(@jakarta.validation.constraints.NotBlank String stage) {
    }

    public record InterestResponse(
            String id,
            String participantId,
            String vacancyId,
            Instant createdAt
    ) {
        public static InterestResponse from(Interest interest) {
            return new InterestResponse(
                    interest.getId(),
                    interest.getParticipantId(),
                    interest.getVacancy().getId(),
                    interest.getCreatedAt()
            );
        }
    }

    public record ReservationResponse(
            String id,
            String participantId,
            String vacancyId,
            ReservationStatus status,
            String stage,
            String stageName,
            Instant createdAt,
            Instant updatedAt,
            String reservedByName,
            EvaluationResponse evaluation
    ) {
        public static ReservationResponse from(Reservation r, String stageName, String reservedByName,
                                               EvaluationResponse evaluation) {
            return new ReservationResponse(
                    r.getId(),
                    r.getParticipantId(),
                    r.getVacancy().getId(),
                    r.getStatus(),
                    r.getStage(),
                    stageName,
                    r.getCreatedAt(),
                    r.getUpdatedAt(),
                    reservedByName,
                    evaluation
            );
        }
    }

    public record AvailabilityResponse(
            String participantId,
            AvailabilityStatus status
    ) {
    }

    public record OpportunityReservationItem(
            String id,
            String vacancyId,
            String vacancyTitle,
            String companyName,
            ReservationStatus status,
            Instant updatedAt
    ) {
        public static OpportunityReservationItem from(Reservation r) {
            return new OpportunityReservationItem(
                    r.getId(),
                    r.getVacancy().getId(),
                    r.getVacancy().getTitle(),
                    r.getVacancy().getCompanyName(),
                    r.getStatus(),
                    r.getUpdatedAt()
            );
        }
    }

    public record ParticipantOpportunitiesResponse(
            String participantId,
            AvailabilityStatus status,
            List<OpportunityReservationItem> reservations
    ) {
    }
}
