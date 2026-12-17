package com.nextalent.reservation;

import com.nextalent.common.ApiException;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/cohorts")
public class CohortController {
    private static final Set<String> CATALOG = Set.of("java", "sql", "flutter", "dotnet", "cloud", "linux", "python", "javascript", "docker", "communication", "teamwork", "leadership", "problem_solving", "creativity");

    public record Input(String name, String description, String syllabus, List<String> skills, Instant enrollmentStart,
                        Instant enrollmentEnd, Integer capacity, Integer completionPoints) {
    }

    public record EnrollInput(String participantId) {
    }

    private final JdbcTemplate db;

    public CohortController(JdbcTemplate db) {
        this.db = db;
    }

    @GetMapping
    public List<Map<String, Object>> list() {
        return db.query("select id from cohorts order by id", (r, n) -> cohort(r.getString(1)));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Map<String, Object> create(@RequestBody Input in) {
        validate(in);
        String id = "c-" + UUID.randomUUID().toString().substring(0, 8);
        db.update("insert into cohorts(id,name,description,syllabus,enrollment_start,enrollment_end,capacity,completion_points,status) values(?,?,?,?,?,?,?,?, 'DRAFT')", id, in.name().trim(), blank(in.description()), blank(in.syllabus()), in.enrollmentStart() == null ? null : Timestamp.from(in.enrollmentStart()), in.enrollmentEnd() == null ? null : Timestamp.from(in.enrollmentEnd()), in.capacity(), in.completionPoints() == null ? 10 : in.completionPoints());
        saveSkills(id, in.skills());
        return cohort(id);
    }

    @PutMapping("/{id}")
    @Transactional
    public Map<String, Object> update(@PathVariable String id, @RequestBody Input in) {
        validate(in);
        lock(id);
        String status = scalar("select status from cohorts where id=?", String.class, id);
        if ("CLOSED".equals(status)) throw ApiException.invalidState("Closed cohort cannot be edited");
        Integer enrolled = scalar("select count(*) from participant_cohorts where cohort_id=?", Integer.class, id);
        if (in.capacity() != null && in.capacity() < (enrolled == null ? 0 : enrolled))
            throw ApiException.validation("Capacity is below enrolled count");
        db.update("update cohorts set name=?,description=?,syllabus=?,enrollment_start=?,enrollment_end=?,capacity=?,completion_points=? where id=?", in.name().trim(), blank(in.description()), blank(in.syllabus()), in.enrollmentStart() == null ? null : Timestamp.from(in.enrollmentStart()), in.enrollmentEnd() == null ? null : Timestamp.from(in.enrollmentEnd()), in.capacity(), in.completionPoints() == null ? 10 : in.completionPoints(), id);
        db.update("delete from cohort_skills where cohort_id=?", id);
        saveSkills(id, in.skills());
        return cohort(id);
    }

    @PostMapping("/{id}/publish")
    @Transactional
    public Map<String, Object> publish(@PathVariable String id) {
        return transition(id, "DRAFT", "OPEN", false);
    }

    @PostMapping("/{id}/start")
    @Transactional
    public Map<String, Object> start(@PathVariable String id) {
        return transition(id, "OPEN", "IN_PROGRESS", false);
    }

    @PostMapping("/{id}/close")
    @Transactional
    public Map<String, Object> close(@PathVariable String id) {
        return transition(id, null, "CLOSED", true);
    }

    @PostMapping("/{id}/participants")
    @Transactional
    public Map<String, Object> enroll(@PathVariable String id, @RequestBody EnrollInput input) {
        Map<String, Object> c = lock(id);
        String state = (String) c.get("status");
        if ("CLOSED".equals(state)) throw conflict("COHORT_CLOSED");
        if (input.participantId() == null || input.participantId().isBlank())
            throw ApiException.validation("participantId is required");
        participant(input.participantId());
        Boolean exists = db.queryForObject("select exists(select 1 from participant_cohorts where cohort_id=? and participant_id=?)", Boolean.class, id, input.participantId());
        if (Boolean.TRUE.equals(exists)) throw conflict("ALREADY_ENROLLED");
        Integer cap = (Integer) c.get("capacity");
        if (cap != null && ((Integer) c.get("enrolledCount")) >= cap) throw conflict("COHORT_FULL");
        db.update("insert into participant_cohorts(participant_id,cohort_id) values(?,?)", input.participantId(), id);
        db.update("insert into participant_skills(participant_id,skill_id,level) select ?,skill_id,1 from cohort_skills where cohort_id=? on conflict(participant_id,skill_id) do nothing", input.participantId(), id);
        return cohort(id);
    }

    @DeleteMapping("/{id}/participants/{participantId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void unenroll(@PathVariable String id, @PathVariable String participantId) {
        Map<String, Object> c = lock(id);
        if ("CLOSED".equals(c.get("status"))) throw conflict("COHORT_CLOSED");
        Boolean enrolled = db.queryForObject("select exists(select 1 from participant_cohorts where cohort_id=? and participant_id=?)", Boolean.class, id, participantId);
        if (!Boolean.TRUE.equals(enrolled)) throw ApiException.notFound("Participant is not in cohort");
        Integer ev = scalar("select count(*) from evolutions where cohort_id=? and participant_id=?", Integer.class, id, participantId);
        if (ev != null && ev > 0) throw conflict("HAS_EVOLUTIONS");
        db.update("delete from participant_cohorts where cohort_id=? and participant_id=?", id, participantId);
        db.update("delete from participant_skills ps using cohort_skills cs where ps.participant_id=? and ps.skill_id=cs.skill_id and cs.cohort_id=? and ps.level=1 and not exists(select 1 from participant_cohorts pc join cohort_skills other on other.cohort_id=pc.cohort_id where pc.participant_id=ps.participant_id and other.skill_id=ps.skill_id)", participantId, id);
    }

    private Map<String, Object> transition(String id, String expected, String next, boolean close) {
        Map<String, Object> c = lock(id);
        String status = (String) c.get("status");
        if (close ? !("OPEN".equals(status) || "IN_PROGRESS".equals(status)) : !expected.equals(status))
            throw ApiException.invalidState("Invalid cohort status transition");
        if (close)
            db.update("update cohorts set status=?,closed_at=? where id=?", next, Timestamp.from(Instant.now()), id);
        else db.update("update cohorts set status=? where id=?", next, id);
        return cohort(id);
    }

    private Map<String, Object> lock(String id) {
        String found = db.query("select id from cohorts where id=? for update", r -> r.next() ? r.getString(1) : null, id);
        if (found == null) throw ApiException.notFound("Cohort not found: " + id);
        return cohort(id);
    }

    private Map<String, Object> cohort(String id) {
        Map<String, Object> m = db.query("select * from cohorts where id=?", r -> {
            if (!r.next()) throw ApiException.notFound("Cohort not found: " + id);
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("id", id);
            x.put("name", r.getString("name"));
            x.put("description", r.getString("description"));
            x.put("syllabus", r.getString("syllabus"));
            x.put("enrollmentStart", r.getTimestamp("enrollment_start") == null ? null : r.getTimestamp("enrollment_start").toInstant());
            x.put("enrollmentEnd", r.getTimestamp("enrollment_end") == null ? null : r.getTimestamp("enrollment_end").toInstant());
            x.put("capacity", r.getObject("capacity"));
            x.put("completionPoints", r.getInt("completion_points"));
            x.put("status", r.getString("status"));
            x.put("closedAt", r.getTimestamp("closed_at") == null ? null : r.getTimestamp("closed_at").toInstant());
            return x;
        }, id);
        m.put("skills", db.query("select skill_id from cohort_skills where cohort_id=? order by skill_id", (x, n) -> x.getString(1), id));
        m.put("enrolledCount", scalar("select count(*) from participant_cohorts where cohort_id=?", Integer.class, id));
        return m;
    }

    private void validate(Input i) {
        if (i == null || i.name() == null || i.name().trim().isEmpty() || i.name().trim().length() > 100 || (i.description() != null && i.description().trim().length() > 500) || (i.syllabus() != null && i.syllabus().trim().length() > 2000) || (i.capacity() != null && i.capacity() < 1) || (i.completionPoints() != null && (i.completionPoints() < 0 || i.completionPoints() > 1000)) || (i.enrollmentStart() != null && i.enrollmentEnd() != null && i.enrollmentEnd().isBefore(i.enrollmentStart())))
            throw ApiException.validation("Invalid cohort fields");
    }

    private void saveSkills(String id, List<String> skills) {
        if (skills == null) return;
        if (skills.stream().distinct().count() != skills.size())
            throw ApiException.validation("Duplicate cohort skill");
        for (String s : skills) {
            if (s == null || !CATALOG.contains(s)) throw ApiException.validation("Unknown cohort skill");
            db.update("insert into cohort_skills(cohort_id,skill_id) values(?,?)", id, s);
        }
    }

    private void participant(String id) {
        Boolean x = db.queryForObject("select exists(select 1 from participants where id=?)", Boolean.class, id);
        if (!Boolean.TRUE.equals(x)) throw ApiException.notFound("Participant not found: " + id);
    }

    private ApiException conflict(String reason) {
        return ApiException.conflict("INVALID_STATE", reason, reason);
    }

    private String blank(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private <T> T scalar(String q, Class<T> t, Object... a) {
        return db.queryForObject(q, t, a);
    }
}
