package com.nextalent.vacancy;

import com.nextalent.config.AuthPrincipal;
import jakarta.validation.Valid;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/vacancies")
public class VacancyController {
    private final VacancyService service;

    public VacancyController(VacancyService service) {
        this.service = service;
    }

    @GetMapping
    public List<VacancyResponse> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public VacancyResponse get(@PathVariable String id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VacancyResponse create(@RequestBody VacancyService.VacancyInput in, @AuthenticationPrincipal AuthPrincipal actor) {
        return service.create(in, actor.identityId());
    }

    @PutMapping("/{id}")
    public VacancyResponse update(@PathVariable String id, @RequestBody VacancyService.VacancyInput in) {
        return service.update(id, in);
    }

    @PostMapping("/{id}/close")
    public VacancyResponse close(@PathVariable String id) {
        return service.close(id);
    }
}
