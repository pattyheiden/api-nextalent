package com.nextalent.reservation;

import com.nextalent.vacancy.Vacancy;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Entity
@Table(name = "reservations")
public class Reservation {

    @Id
    @Column(length = 64)
    private String id;

    @Column(name = "participant_id", nullable = false, length = 64)
    private String participantId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vacancy_id", nullable = false)
    private Vacancy vacancy;

    @Column(name = "leader_id", nullable = false, length = 64)
    private String leaderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReservationStatus status;

    @Column(name = "stage_id", length = 64)
    private String stage;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(nullable = false)
    private Long version = 0L;

    protected Reservation() {
    }

    public Reservation(String participantId, Vacancy vacancy, String leaderId) {
        this(participantId, vacancy, leaderId, "IN_REVIEW");
    }

    public Reservation(String participantId, Vacancy vacancy, String leaderId, String stage) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        this.id = "r-" + UUID.randomUUID().toString().substring(0, 8);
        this.participantId = participantId;
        this.vacancy = vacancy;
        this.leaderId = leaderId;
        this.status = ReservationStatus.RESERVED;
        this.stage = stage;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public String getId() {
        return id;
    }

    public String getParticipantId() {
        return participantId;
    }

    public Vacancy getVacancy() {
        return vacancy;
    }

    public String getLeaderId() {
        return leaderId;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public String getStage() {
        return stage;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void markCancelled() {
        this.status = ReservationStatus.CANCELLED;
        this.updatedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
    }

    public void markHired() {
        this.status = ReservationStatus.HIRED;
        this.stage = "HIRED";
        this.updatedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
    }

    public void markRejected() {
        this.status = ReservationStatus.REJECTED;
        this.stage = "REJECTED";
        this.updatedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
    }

    public void moveToStage(String stage) {
        this.stage = stage;
        if ("REJECTED".equals(stage)) this.status = ReservationStatus.REJECTED;
        this.updatedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
    }
}
