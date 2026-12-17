package com.nextalent.reservation;

import com.nextalent.config.AuthPrincipal;
import com.nextalent.integration.CompatibilityDtos.CompatibilityResult;
import com.nextalent.reservation.EvaluationService.EvaluationInput;
import com.nextalent.reservation.HiringDtos.AvailabilityResponse;
import com.nextalent.reservation.HiringDtos.InterestResponse;
import com.nextalent.reservation.HiringDtos.PairInput;
import com.nextalent.reservation.HiringDtos.ReservationResponse;
import com.nextalent.reservation.HiringDtos.StageInput;
import jakarta.validation.Valid;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
public class HiringController {

    private final HiringService hiringService;

    public HiringController(HiringService hiringService) {
        this.hiringService = hiringService;
    }

    @GetMapping("/availability")
    public List<AvailabilityResponse> listAvailability() {
        return hiringService.listAvailability();
    }

    @GetMapping("/reservations")
    public List<ReservationResponse> listReservations(
            @RequestParam(required = false) String participantId,
            @RequestParam(required = false) String vacancyId,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return hiringService.listReservations(participantId, vacancyId, null);
    }

    @PostMapping("/interests")
    @ResponseStatus(HttpStatus.CREATED)
    public InterestResponse createInterest(
            @Valid @RequestBody PairInput input,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return hiringService.createInterest(input, principal.identityId());
    }

    @PostMapping("/compatibility")
    public CompatibilityResult analyzeCompatibility(
            @Valid @RequestBody PairInput input,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return hiringService.analyzeCompatibility(input, principal.identityId());
    }

    @PostMapping("/reservations")
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationResponse reserve(
            @Valid @RequestBody PairInput input,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return hiringService.reserve(input, principal.identityId());
    }

    @PostMapping("/reservations/{reservationId}/cancel")
    public ReservationResponse cancel(
            @PathVariable String reservationId,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return hiringService.cancel(reservationId, principal.identityId());
    }

    @PostMapping("/reservations/{reservationId}/stage")
    public ReservationResponse stage(@PathVariable String reservationId, @Valid @RequestBody StageInput input,
                                     @AuthenticationPrincipal AuthPrincipal principal) {
        return hiringService.moveToStage(reservationId, input.stage());
    }

    @PutMapping("/reservations/{reservationId}/evaluation")
    public ReservationResponse evaluate(
            @PathVariable String reservationId,
            @RequestBody EvaluationInput input,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return hiringService.evaluate(reservationId, input, principal);
    }

    @PostMapping("/reservations/{reservationId}/hire")
    public ReservationResponse hire(
            @PathVariable String reservationId,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return hiringService.hire(reservationId, principal.identityId());
    }

}
