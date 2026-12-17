package com.nextalent.meeting;

import com.nextalent.common.ApiException;
import com.nextalent.meeting.MeetingDirectory.Person;
import com.nextalent.meeting.MeetingDirectory.VacancyInfo;
import com.nextalent.meeting.MeetingDtos.InviteResponse;
import com.nextalent.meeting.MeetingDtos.MeetingInput;
import com.nextalent.meeting.MeetingDtos.MeetingResponse;
import com.nextalent.meeting.MeetingDtos.PersonResponse;
import com.nextalent.meeting.MeetingDtos.VideoAccess;
import com.nextalent.meeting.MeetingDtos.VideoRoom;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MeetingService {

    private static final Set<Integer> DURATIONS = Set.of(15, 30, 45, 60, 90, 120);
    private static final String CODE_CHARS = "abcdefghijkmnpqrstuvwxyz23456789";
    private static final int CODE_LENGTH = 20;

    private final MeetingRepository repository;
    private final MeetingDirectory directory;
    private final VideoRooms videoRooms;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public MeetingService(
            MeetingRepository repository,
            MeetingDirectory directory,
            VideoRooms videoRooms,
            Clock clock
    ) {
        this.repository = repository;
        this.directory = directory;
        this.videoRooms = videoRooms;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<MeetingResponse> list(Instant from, Instant to) {
        Person user = requireUser();
        if (!to.isAfter(from)) {
            throw ApiException.validation("Invalid period");
        }
        return repository.findForUser(user.id(), from, to).stream().map(this::toResponse).toList();
    }

    public List<PersonResponse> people() {
        requireUser();
        return directory.activeUsers().stream().map(this::toPerson).toList();
    }

    @Transactional
    public MeetingResponse create(MeetingInput input) {
        Person user = requireUser();
        repository.lockAgenda();
        Meeting meeting = new Meeting(newCode(), user.id(), now());
        apply(meeting, input, true);
        return toResponse(repository.saveAndFlush(meeting));
    }

    @Transactional
    public MeetingResponse update(String id, MeetingInput input) {
        Person user = requireUser();
        repository.lockAgenda();
        Meeting meeting = requireEditable(id, user);
        apply(meeting, input, !meeting.getStartsAt().equals(input.startsAt().truncatedTo(ChronoUnit.SECONDS)));
        return toResponse(repository.saveAndFlush(meeting));
    }

    @Transactional
    public MeetingResponse cancel(String id) {
        Person user = requireUser();
        repository.lockAgenda();
        Meeting meeting = requireEditable(id, user);
        meeting.cancel(now());
        return toResponse(repository.saveAndFlush(meeting));
    }

    @Transactional
    public MeetingResponse end(String id) {
        Person user = requireUser();
        repository.lockAgenda();
        Meeting meeting = requireHosted(id, user);
        requireOpen(meeting);
        meeting.end(now());
        return toResponse(repository.saveAndFlush(meeting));
    }

    public InviteResponse invite(String code) {
        Meeting meeting = requireByCode(code);
        return new InviteResponse(
                meeting.getTitle(),
                userName(meeting.getHostId()),
                meeting.getStartsAt(),
                meeting.getEndsAt(),
                meeting.stateAt(clock.instant())
        );
    }

    public VideoAccess join(String code, String guestName) {
        Meeting meeting = requireByCode(code);
        requireOpen(meeting);
        Optional<Person> member = directory.currentUser().filter(user -> meeting.includesUser(user.id()));
        String name = member.map(Person::name).orElse(guestName.trim());
        CallRole role = member.map(user -> meeting.roleOf(user.id())).orElse(CallRole.GUEST);
        VideoRoom room = videoRooms.open(meeting.getCode(), name, role, meeting.getClosesAt());
        return new VideoAccess(role == CallRole.GUEST ? null : meeting.getId(), role, room.url(), room.token());
    }

    private void requireOpen(Meeting meeting) {
        switch (meeting.stateAt(clock.instant())) {
            case WAITING -> throw conflict("MEETING_NOT_OPEN", "Meeting room is not open yet");
            case ENDED -> throw conflict("MEETING_ENDED", "Meeting is over");
            case CANCELLED -> throw conflict("MEETING_CANCELLED", "Meeting was cancelled");
            case OPEN -> { }
        }
    }

    private void apply(Meeting meeting, MeetingInput input, boolean moved) {
        Set<String> attendeeIds = new HashSet<>(input.attendeeIds());
        if (!DURATIONS.contains(input.durationMinutes())) {
            throw ApiException.validation("Invalid durationMinutes");
        }
        if (attendeeIds.size() != input.attendeeIds().size() || attendeeIds.contains(meeting.getHostId())) {
            throw ApiException.validation("Invalid attendeeIds");
        }
        Set<String> activeIds = new HashSet<>(directory.activeUsers().stream().map(Person::id).toList());
        if (!activeIds.containsAll(attendeeIds)) {
            throw ApiException.validation("Invalid attendeeIds");
        }
        if (input.participantId() == null && attendeeIds.isEmpty()) {
            throw ApiException.validation("Meeting needs another person");
        }
        if (input.participantId() != null && directory.findParticipantName(input.participantId()).isEmpty()) {
            throw ApiException.notFound("Participant not found");
        }
        if (input.vacancyId() != null && directory.findVacancy(input.vacancyId()).isEmpty()) {
            throw ApiException.notFound("Vacancy not found");
        }
        Instant startsAt = input.startsAt().truncatedTo(ChronoUnit.SECONDS);
        if (moved && startsAt.isBefore(clock.instant().minus(Meeting.TOLERANCE))) {
            throw conflict("MEETING_IN_PAST", "Meeting starts in the past");
        }
        Instant endsAt = startsAt.plus(Duration.ofMinutes(input.durationMinutes()));
        boolean busy = repository.findScheduledBetween(startsAt, endsAt).stream()
                .filter(other -> !other.getId().equals(meeting.getId()))
                .anyMatch(other -> other.includesUser(meeting.getHostId())
                        || attendeeIds.stream().anyMatch(other::includesUser)
                        || (input.participantId() != null && input.participantId().equals(other.getParticipantId())));
        if (busy) {
            throw conflict("MEETING_CONFLICT", "Someone already has a meeting at this time");
        }
        meeting.update(
                input.title().trim(),
                input.notes() == null ? "" : input.notes().trim(),
                startsAt,
                input.durationMinutes(),
                input.participantId(),
                input.vacancyId(),
                attendeeIds,
                now()
        );
    }

    private Person requireUser() {
        Person user = directory.currentUser().orElseThrow(() -> new ApiException(
                HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Missing or invalid authentication token", Map.of()));
        if (!user.agendaAccess()) {
            throw ApiException.forbidden("Insufficient permissions");
        }
        return user;
    }

    private Meeting requireHosted(String id, Person user) {
        Meeting meeting = repository.findById(id)
                .filter(found -> found.includesUser(user.id()))
                .orElseThrow(() -> ApiException.notFound("Meeting not found"));
        if (!meeting.getHostId().equals(user.id())) {
            throw ApiException.forbidden("Only the host can change the meeting");
        }
        return meeting;
    }

    private Meeting requireEditable(String id, Person user) {
        Meeting meeting = requireHosted(id, user);
        if (meeting.getStatus() == MeetingStatus.CANCELLED) {
            throw conflict("MEETING_CANCELLED", "Meeting was cancelled");
        }
        if (meeting.getStatus() == MeetingStatus.ENDED || !clock.instant().isBefore(meeting.getEndsAt())) {
            throw conflict("MEETING_ENDED", "Meeting is over");
        }
        return meeting;
    }

    private Meeting requireByCode(String code) {
        return repository.findByCode(code).orElseThrow(() -> ApiException.notFound("Meeting not found"));
    }

    private ApiException conflict(String reason, String message) {
        return new ApiException(HttpStatus.CONFLICT, "INVALID_STATE", message, Map.of("reason", reason));
    }

    private MeetingResponse toResponse(Meeting meeting) {
        String participantId = meeting.getParticipantId();
        String vacancyId = meeting.getVacancyId();
        VacancyInfo vacancy = vacancyId == null ? null : directory.findVacancy(vacancyId).orElse(null);
        List<PersonResponse> attendees = meeting.getAttendeeIds().stream()
                .map(id -> directory.findUser(id).map(this::toPerson).orElse(new PersonResponse(id, id, "")))
                .sorted(Comparator.comparing(PersonResponse::name))
                .toList();
        return new MeetingResponse(
                meeting.getId(),
                meeting.getCode(),
                meeting.getTitle(),
                meeting.getNotes(),
                meeting.getStartsAt(),
                meeting.getDurationMinutes(),
                meeting.getStatus(),
                meeting.getHostId(),
                userName(meeting.getHostId()),
                participantId,
                participantId == null ? null : directory.findParticipantName(participantId).orElse(null),
                vacancyId,
                vacancy == null ? null : vacancy.number(),
                vacancy == null ? null : vacancy.title(),
                attendees,
                meeting.getCreatedAt(),
                meeting.getUpdatedAt()
        );
    }

    private PersonResponse toPerson(Person person) {
        return new PersonResponse(person.id(), person.name(), person.jobTitle());
    }

    private String userName(String id) {
        return directory.findUser(id).map(Person::name).orElse(id);
    }

    private Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.SECONDS);
    }

    private String newCode() {
        StringBuilder code = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            code.append(CODE_CHARS.charAt(random.nextInt(CODE_CHARS.length())));
        }
        return code.toString();
    }
}
