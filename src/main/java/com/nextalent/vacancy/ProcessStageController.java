package com.nextalent.vacancy;

import com.nextalent.common.ApiException;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/process-stages")
public class ProcessStageController {
    public record Input(String name, String description) {
    }

    public record Stage(String id, String name, String description, int vacancyCount, Instant createdAt) {
    }

    private static final int MAX_ID_BASE = 50;
    private final JdbcTemplate jdbc;

    public ProcessStageController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping
    public List<Stage> list() {
        return jdbc.query("select p.id,p.name,p.description,p.created_at,(select count(*) from vacancy_stages vs where vs.stage_id=p.id) from process_stages p order by p.created_at,p.id", (r, n) -> new Stage(r.getString(1), r.getString(2), r.getString(3), r.getInt(5), r.getTimestamp(4).toInstant()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Stage create(@RequestBody Input in) {
        validate(in);
        unique(in.name(), null);
        String id = newId(in.name());
        jdbc.update("insert into process_stages(id,name,description) values(?,?,?)", id, in.name().trim(), blank(in.description()));
        return get(id);
    }

    @PutMapping("/{id}")
    public Stage update(@PathVariable String id, @RequestBody Input in) {
        validate(in);
        get(id);
        unique(in.name(), id);
        jdbc.update("update process_stages set name=?,description=? where id=?", in.name().trim(), blank(in.description()), id);
        return get(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        get(id);
        Integer count = jdbc.queryForObject("select count(*) from vacancy_stages where stage_id=?", Integer.class, id);
        if (count != null && count > 0)
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_STATE", "Stage is used by a vacancy", java.util.Map.of("reason", "STAGE_IN_USE"));
        jdbc.update("delete from process_stages where id=?", id);
    }

    private String newId(String name) {
        String base = name.trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_");
        if (base.length() > MAX_ID_BASE) base = base.substring(0, MAX_ID_BASE);
        return base + "_" + UUID.randomUUID().toString().substring(0, 8);
    }

    private Stage get(String id) {
        return jdbc.query("select p.id,p.name,p.description,p.created_at,(select count(*) from vacancy_stages vs where vs.stage_id=p.id) from process_stages p where id=?", r -> {
            if (!r.next()) throw ApiException.notFound("Stage not found: " + id);
            return new Stage(r.getString(1), r.getString(2), r.getString(3), r.getInt(5), r.getTimestamp(4).toInstant());
        }, id);
    }

    private void unique(String name, String id) {
        Integer n = id == null ? jdbc.queryForObject("select count(*) from process_stages where lower(name)=lower(?)", Integer.class, name.trim()) : jdbc.queryForObject("select count(*) from process_stages where lower(name)=lower(?) and id<>?", Integer.class, name.trim(), id);
        if (n != null && n > 0)
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATED", "Stage name already exists", java.util.Map.of());
    }

    private void validate(Input in) {
        if (in == null || in.name() == null || in.name().trim().isEmpty() || in.name().trim().length() > 60 || (in.description() != null && in.description().trim().length() > 300))
            throw ApiException.validation("Invalid stage fields");
    }

    private String blank(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
