package com.nextalent.meeting;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class MeetingDtos {

    private MeetingDtos() {}

    public record MeetingInput(
            @NotBlank @Size(max = 100) String title,
            @Size(max = 1000) String notes,
            @NotNull Instant startsAt,
            @NotNull Integer durationMinutes,
            String participantId,
            String vacancyId,
            @NotNull @Size(max = 10) List<@NotBlank String> attendeeIds
    ) {}

    public record PersonResponse(String id, String name, String jobTitle) {}

    public record MeetingResponse(
            String id,
            String code,
            String title,
            String notes,
            Instant startsAt,
            int durationMinutes,
            MeetingStatus status,
            String hostId,
            String hostName,
            String participantId,
            String participantName,
            String vacancyId,
            Integer vacancyNumber,
            String vacancyTitle,
            List<PersonResponse> attendees,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record InviteResponse(
            String title,
            String hostName,
            Instant startsAt,
            Instant endsAt,
            MeetingState state
    ) {}

    public record JoinInput(@NotBlank @Size(max = 60) String name) {}

    public record VideoAccess(String meetingId, CallRole role, String roomUrl, String token) {}

    public record VideoRoom(String url, String token) {}
}
