package com.nextalent.reservation;

import com.nextalent.common.ApiException;
import com.nextalent.config.AuthPrincipal;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/participants/{participantId}")
public class LearningRecordController {
    public record SkillLevel(String skillId, Integer level) {
    }

    public record EvolutionInput(String cohortId, String activity, BigDecimal score, String feedback,
                                 List<SkillLevel> skillLevels) {
    }

    public record DossierInput(String title, String summary, String strengths, String improvements) {
    }

    private final JdbcTemplate db;

    public LearningRecordController(JdbcTemplate db) {
        this.db = db;
    }

    @GetMapping("/evolutions")
    public List<Map<String, Object>> evolutions(@PathVariable String participantId) {
        requireParticipant(participantId);
        return db.query("select id from evolutions where participant_id=? order by created_at desc", (r, n) -> evolution(participantId, r.getString(1)), participantId);
    }

    @PostMapping("/evolutions")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Map<String, Object> createEvolution(@PathVariable String participantId, @RequestBody EvolutionInput in) {
        validateEvolution(participantId, in);
        String id = "e-" + UUID.randomUUID().toString().substring(0, 8);
        Instant now = Instant.now();
        db.update("insert into evolutions(id,participant_id,cohort_id,activity,score,feedback,created_at,updated_at) values(?,?,?,?,?,?,?,?)", id, participantId, in.cohortId(), in.activity().trim(), in.score(), blank(in.feedback()), Timestamp.from(now), Timestamp.from(now));
        saveLevels(participantId, id, in.skillLevels());
        return evolution(participantId, id);
    }

    @PutMapping("/evolutions/{evolutionId}")
    @Transactional
    public Map<String, Object> updateEvolution(@PathVariable String participantId, @PathVariable String evolutionId, @RequestBody EvolutionInput in) {
        validateEvolution(participantId, in);
        Integer found = db.queryForObject("select count(*) from evolutions where id=? and participant_id=?", Integer.class, evolutionId, participantId);
        if (found == null || found == 0) throw ApiException.notFound("Evolution not found");
        db.update("update evolutions set cohort_id=?,activity=?,score=?,feedback=?,updated_at=? where id=?", in.cohortId(), in.activity().trim(), in.score(), blank(in.feedback()), Timestamp.from(Instant.now()), evolutionId);
        if (in.skillLevels() != null) {
            db.update("delete from evolution_skill_levels where evolution_id=?", evolutionId);
            saveLevels(participantId, evolutionId, in.skillLevels());
        }
        return evolution(participantId, evolutionId);
    }

    @GetMapping("/dossiers")
    public List<Map<String, Object>> dossiers(@PathVariable String participantId) {
        requireParticipant(participantId);
        return db.query("select id from dossiers where participant_id=? order by created_at desc", (r, n) -> dossier(participantId, r.getString(1)), participantId);
    }

    @PostMapping("/dossiers")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Map<String, Object> createDossier(@PathVariable String participantId, @RequestBody DossierInput in, @AuthenticationPrincipal AuthPrincipal author) {
        requireParticipant(participantId);
        if (in == null || in.title() == null || in.title().trim().isEmpty() || in.title().trim().length() > 100 || in.summary() == null || in.summary().trim().isEmpty() || in.summary().trim().length() > 2000 || length(in.strengths()) > 1000 || length(in.improvements()) > 1000)
            throw ApiException.validation("Invalid dossier fields");
        String id = "d-" + UUID.randomUUID().toString().substring(0, 8);
        db.update("insert into dossiers(id,participant_id,title,summary,strengths,improvements,author_name,author_job_title,created_at) values(?,?,?,?,?,?,?,?,?)", id, participantId, in.title().trim(), in.summary().trim(), blank(in.strengths()), blank(in.improvements()), author.name(), author.jobTitle(), Timestamp.from(Instant.now()));
        return dossier(participantId, id);
    }

    private void validateEvolution(String pid, EvolutionInput i) {
        requireParticipant(pid);
        if (i == null || i.cohortId() == null || i.activity() == null || i.activity().isBlank() || i.score() == null || i.score().compareTo(BigDecimal.ZERO) < 0 || i.score().compareTo(BigDecimal.TEN) > 0 || i.score().scale() > 2)
            throw ApiException.validation("Invalid evolution fields");
        Boolean member = db.queryForObject("select exists(select 1 from participant_cohorts where participant_id=? and cohort_id=?)", Boolean.class, pid, i.cohortId());
        if (!Boolean.TRUE.equals(member))
            throw ApiException.validation("cohortId must be one of the participant's cohorts");
        if (i.skillLevels() != null) for (SkillLevel s : i.skillLevels()) {
            if (s == null || s.skillId() == null || s.level() == null || s.level() < 0 || s.level() > 5 || !Boolean.TRUE.equals(db.queryForObject("select exists(select 1 from participant_skills where participant_id=? and skill_id=?)", Boolean.class, pid, s.skillId())))
                throw ApiException.validation("Skill levels must refer to existing participant skills");
        }
    }

    private void saveLevels(String pid, String eid, List<SkillLevel> levels) {
        if (levels == null) return;
        Set<String> seen = new HashSet<>();
        for (SkillLevel s : levels) {
            if (!seen.add(s.skillId())) throw ApiException.validation("Duplicate skill level");
            db.update("insert into evolution_skill_levels(evolution_id,skill_id,level) values(?,?,?)", eid, s.skillId(), s.level());
            db.update("update participant_skills set level=? where participant_id=? and skill_id=?", s.level(), pid, s.skillId());
        }
    }

    private Map<String, Object> evolution(String pid, String id) {
        Map<String, Object> m = db.query("select * from evolutions where id=? and participant_id=?", r -> {
            if (!r.next()) throw ApiException.notFound("Evolution not found");
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("id", id);
            x.put("participantId", pid);
            x.put("cohortId", r.getString("cohort_id"));
            x.put("activity", r.getString("activity"));
            x.put("score", r.getBigDecimal("score"));
            x.put("feedback", r.getString("feedback"));
            x.put("createdAt", r.getTimestamp("created_at").toInstant());
            x.put("updatedAt", r.getTimestamp("updated_at").toInstant());
            return x;
        }, id, pid);
        m.put("skillLevels", db.query("select skill_id,level from evolution_skill_levels where evolution_id=? order by skill_id", (x, n) -> Map.of("skillId", x.getString(1), "level", x.getInt(2)), id));
        return m;
    }

    private Map<String, Object> dossier(String pid, String id) {
        return db.query("select * from dossiers where id=? and participant_id=?", r -> {
            if (!r.next()) throw ApiException.notFound("Dossier not found");
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", id);
            m.put("participantId", pid);
            m.put("title", r.getString("title"));
            m.put("summary", r.getString("summary"));
            m.put("strengths", r.getString("strengths"));
            m.put("improvements", r.getString("improvements"));
            m.put("authorName", r.getString("author_name"));
            m.put("authorJobTitle", r.getString("author_job_title"));
            m.put("createdAt", r.getTimestamp("created_at").toInstant());
            return m;
        }, id, pid);
    }

    private void requireParticipant(String id) {
        Boolean b = db.queryForObject("select exists(select 1 from participants where id=?)", Boolean.class, id);
        if (!Boolean.TRUE.equals(b)) throw ApiException.notFound("Participant not found: " + id);
    }

    private String blank(String s) {
        return s == null ? "" : s.trim();
    }

    private int length(String s) {
        return s == null ? 0 : s.trim().length();
    }
}
