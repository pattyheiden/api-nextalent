package com.nextalent.reservation;

import com.nextalent.vacancy.Vacancy;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Entity
@Table(name = "interests")
public class Interest {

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

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Interest() {
    }

    public Interest(String participantId, Vacancy vacancy, String leaderId) {
        this.id = "i-" + UUID.randomUUID().toString().substring(0, 8);
        this.participantId = participantId;
        this.vacancy = vacancy;
        this.leaderId = leaderId;
        this.createdAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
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

    public Instant getCreatedAt() {
        return createdAt;
    }
}
