package com.nextalent.meeting;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "meetings")
public class Meeting {

    public static final Duration TOLERANCE = Duration.ofMinutes(15);

    @Id
    @Column(length = 64)
    private String id;

    @Column(nullable = false, length = 32, unique = true)
    private String code;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(nullable = false, length = 1000)
    private String notes;

    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Column(name = "ends_at", nullable = false)
    private Instant endsAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MeetingStatus status;

    @Column(name = "host_id", nullable = false, length = 64)
    private String hostId;

    @Column(name = "participant_id", length = 64)
    private String participantId;

    @Column(name = "vacancy_id", length = 64)
    private String vacancyId;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "meeting_attendees", joinColumns = @JoinColumn(name = "meeting_id"))
    @Column(name = "user_id", nullable = false, length = 64)
    private Set<String> attendeeIds = new HashSet<>();

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(nullable = false)
    private Long version;

    protected Meeting() {}

    public Meeting(String code, String hostId, Instant now) {
        this.id = "m-" + UUID.randomUUID();
        this.code = code;
        this.hostId = hostId;
        this.status = MeetingStatus.SCHEDULED;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public String getId() { return id; }
    public String getCode() { return code; }
    public String getTitle() { return title; }
    public String getNotes() { return notes; }
    public Instant getStartsAt() { return startsAt; }
    public Instant getEndsAt() { return endsAt; }
    public MeetingStatus getStatus() { return status; }
    public String getHostId() { return hostId; }
    public String getParticipantId() { return participantId; }
    public String getVacancyId() { return vacancyId; }
    public Set<String> getAttendeeIds() { return attendeeIds; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public int getDurationMinutes() {
        return (int) Duration.between(startsAt, endsAt).toMinutes();
    }

    public Instant getClosesAt() {
        return endsAt.plus(TOLERANCE);
    }

    public CallRole roleOf(String userId) {
        if (hostId.equals(userId)) {
            return CallRole.HOST;
        }
        return attendeeIds.contains(userId) ? CallRole.MEMBER : CallRole.GUEST;
    }

    public boolean includesUser(String userId) {
        return hostId.equals(userId) || attendeeIds.contains(userId);
    }

    public MeetingState stateAt(Instant now) {
        if (status == MeetingStatus.CANCELLED) {
            return MeetingState.CANCELLED;
        }
        if (status == MeetingStatus.ENDED) {
            return MeetingState.ENDED;
        }
        if (now.isBefore(startsAt.minus(TOLERANCE))) {
            return MeetingState.WAITING;
        }
        return now.isBefore(getClosesAt()) ? MeetingState.OPEN : MeetingState.ENDED;
    }

    public void update(
            String title,
            String notes,
            Instant startsAt,
            int durationMinutes,
            String participantId,
            String vacancyId,
            Set<String> attendeeIds,
            Instant now
    ) {
        this.title = title;
        this.notes = notes;
        this.startsAt = startsAt;
        this.endsAt = startsAt.plus(Duration.ofMinutes(durationMinutes));
        this.participantId = participantId;
        this.vacancyId = vacancyId;
        this.attendeeIds.retainAll(attendeeIds);
        this.attendeeIds.addAll(attendeeIds);
        this.updatedAt = now;
    }

    public void end(Instant now) {
        Instant firstMinute = startsAt.plus(Duration.ofMinutes(1));
        if (now.isBefore(endsAt)) {
            this.endsAt = now.isAfter(firstMinute) ? now : firstMinute;
        }
        this.status = MeetingStatus.ENDED;
        this.updatedAt = now;
    }

    public void cancel(Instant now) {
        this.status = MeetingStatus.CANCELLED;
        this.updatedAt = now;
    }
}
