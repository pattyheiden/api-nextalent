package com.nextalent.followup;

import com.nextalent.config.AuthPrincipal;
import com.nextalent.followup.FollowUpService.FollowUpResponse;
import com.nextalent.followup.FollowUpService.ReviewInput;
import com.nextalent.followup.FollowUpService.StartInput;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/follow-ups")
public class FollowUpController {

    private final FollowUpService service;

    public FollowUpController(FollowUpService service) {
        this.service = service;
    }

    @GetMapping
    public List<FollowUpResponse> list() {
        return service.list();
    }

    @PutMapping("/{id}")
    public FollowUpResponse changeStart(@PathVariable String id, @RequestBody StartInput input) {
        return service.changeStart(id, input);
    }

    @PutMapping("/{id}/checkpoints/{day}")
    public FollowUpResponse review(
            @PathVariable String id,
            @PathVariable String day,
            @RequestBody ReviewInput input,
            @AuthenticationPrincipal AuthPrincipal author
    ) {
        return service.review(id, day, input, author.name());
    }
}
