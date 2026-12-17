package com.nextalent.meeting;

import com.nextalent.meeting.MeetingDtos.InviteResponse;
import com.nextalent.meeting.MeetingDtos.JoinInput;
import com.nextalent.meeting.MeetingDtos.MeetingInput;
import com.nextalent.meeting.MeetingDtos.MeetingResponse;
import com.nextalent.meeting.MeetingDtos.PersonResponse;
import com.nextalent.meeting.MeetingDtos.VideoAccess;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class MeetingController {

    private final MeetingService service;
    private final VideoRooms videoRooms;

    public MeetingController(MeetingService service, VideoRooms videoRooms) {
        this.service = service;
        this.videoRooms = videoRooms;
    }

    @GetMapping("/meetings")
    public List<MeetingResponse> list(@RequestParam Instant from, @RequestParam Instant to) {
        return service.list(from, to);
    }

    @GetMapping("/meetings/people")
    public List<PersonResponse> people() {
        return service.people();
    }

    @PostMapping("/meetings")
    @ResponseStatus(HttpStatus.CREATED)
    public MeetingResponse create(@Valid @RequestBody MeetingInput input) {
        return service.create(input);
    }

    @PutMapping("/meetings/{id}")
    public MeetingResponse update(@PathVariable String id, @Valid @RequestBody MeetingInput input) {
        return service.update(id, input);
    }

    @PostMapping("/meetings/{id}/cancel")
    public MeetingResponse cancel(@PathVariable String id) {
        MeetingResponse meeting = service.cancel(id);
        videoRooms.close(meeting.code());
        return meeting;
    }

    @PostMapping("/meetings/{id}/end")
    public MeetingResponse end(@PathVariable String id) {
        MeetingResponse meeting = service.end(id);
        videoRooms.close(meeting.code());
        return meeting;
    }

    @GetMapping("/public/meetings/{code}")
    public InviteResponse invite(@PathVariable String code) {
        return service.invite(code);
    }

    @PostMapping("/public/meetings/{code}/join")
    public VideoAccess join(@PathVariable String code, @Valid @RequestBody JoinInput input) {
        return service.join(code, input.name());
    }
}
