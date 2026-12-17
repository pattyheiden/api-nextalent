package com.nextalent.recommendation;

import com.nextalent.config.AuthPrincipal;
import com.nextalent.recommendation.RecommendationService.RecommendationInput;
import com.nextalent.recommendation.RecommendationService.RecommendationResponse;
import jakarta.validation.Valid;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/recommendations")
public class RecommendationController {

    private final RecommendationService service;

    public RecommendationController(RecommendationService service) {
        this.service = service;
    }

    @GetMapping
    public List<RecommendationResponse> list(
            @RequestParam(required = false) String participantId,
            @RequestParam(required = false) String vacancyId
    ) {
        return service.list(participantId, vacancyId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RecommendationResponse create(
            @Valid @RequestBody RecommendationInput input,
            @AuthenticationPrincipal AuthPrincipal author
    ) {
        return service.create(input, author);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id, @AuthenticationPrincipal AuthPrincipal author) {
        service.delete(id, author);
    }
}
