package com.nextalent.reservation;

import com.nextalent.common.ApiException;

import java.sql.Date;
import java.time.LocalDate;
import java.util.*;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/participants")
public class ParticipantController {
    public record Input(String name, String email, String birthDate, String city, String bio, String linkedinUrl,
                        String portfolioUrl, List<String> targetRoles, String cohortId) {
    }

    private final JdbcTemplate db;
    private final CohortController cohorts;

    public ParticipantController(JdbcTemplate db, CohortController cohorts) {
        this.db = db;
        this.cohorts = cohorts;
    }

    @GetMapping
    public List<Map<String, Object>> list(@RequestParam(required = false) String cohortId) {
        List<String> ids = cohortId == null ? db.query("select id from participants order by name", (r, n) -> r.getString(1)) : db.query("select p.id from participants p join participant_cohorts pc on pc.participant_id=p.id where pc.cohort_id=? order by p.name", (r, n) -> r.getString(1), cohortId);
        return ids.stream().map(this::participant).toList();
    }

    @GetMapping("/{id}")
    public Map<String, Object> get(@PathVariable String id) {
        return participant(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Map<String, Object> create(@RequestBody Input in) {
        validate(in);
        String email = in.email().trim().toLowerCase(Locale.ROOT);
        if (count("select count(*) from participants where lower(email)=?", email) > 0)
            throw emailInUse();
        if (in.cohortId() != null && !in.cohortId().isBlank() && count("select count(*) from cohorts where id=?", in.cohortId()) == 0)
            throw ApiException.validation("Unknown cohortId");
        String id = "p-" + UUID.randomUUID().toString().substring(0, 8);
        db.update("insert into participants(id,name,email,birth_date,city,bio,linkedin_url,portfolio_url,photo_url) values(?,?,?,?,?,?,?,?, '')", id, in.name().trim(), email, date(in.birthDate()) == null ? null : Date.valueOf(date(in.birthDate())), blank(in.city()), blank(in.bio()), blank(in.linkedinUrl()), blank(in.portfolioUrl()));
        saveRoles(id, in.targetRoles());
        if (in.cohortId() != null && !in.cohortId().isBlank())
            cohorts.enroll(in.cohortId(), new CohortController.EnrollInput(id));
        return participant(id);
    }

    @PutMapping("/{id}")
    @Transactional
    public Map<String, Object> update(@PathVariable String id, @RequestBody Input in) {
        participant(id);
        if (in.cohortId() != null)
            throw ApiException.validation("cohortId is only accepted when creating a participant");
        validate(in);
        String name = in.name().trim(), email = in.email().trim().toLowerCase(Locale.ROOT);
        if (count("select count(*) from participants where lower(email)=? and id<>?", email, id) > 0)
            throw emailInUse();
        LocalDate birth = date(in.birthDate());
        db.update("update participants set name=?,email=?,birth_date=case when ? then ? else birth_date end,city=coalesce(?,city),bio=coalesce(?,bio),linkedin_url=coalesce(?,linkedin_url),portfolio_url=coalesce(?,portfolio_url) where id=?", name, email, in.birthDate() != null, birth == null ? null : Date.valueOf(birth), optional(in.city()), optional(in.bio()), optional(in.linkedinUrl()), optional(in.portfolioUrl()), id);
        if (in.targetRoles() != null) {
            db.update("delete from participant_target_roles where participant_id=?", id);
            saveRoles(id, in.targetRoles());
        }
        return participant(id);
    }

    private Map<String, Object> participant(String id) {
        Map<String, Object> m = db.query("select * from participants where id=?", rs -> {
            if (!rs.next()) throw ApiException.notFound("Participant not found: " + id);
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("id", id);
            x.put("name", rs.getString("name"));
            x.put("email", rs.getString("email"));
            x.put("bio", value(rs.getString("bio")));
            x.put("birthDate", rs.getDate("birth_date") == null ? null : rs.getDate("birth_date").toLocalDate());
            x.put("city", value(rs.getString("city")));
            x.put("linkedinUrl", value(rs.getString("linkedin_url")));
            x.put("portfolioUrl", value(rs.getString("portfolio_url")));
            x.put("photoUrl", value(rs.getString("photo_url")));
            return x;
        }, id);
        m.put("targetRoles", db.query("select target_role from participant_target_roles where participant_id=? order by position", (r, n) -> r.getString(1), id));
        m.put("cohortIds", db.query("select cohort_id from participant_cohorts where participant_id=? order by cohort_id", (r, n) -> r.getString(1), id));
        m.put("skills", db.query("select skill_id,level from participant_skills where participant_id=? order by skill_id", (r, n) -> Map.of("skillId", r.getString(1), "name", skillName(r.getString(1)), "category", skillCategory(r.getString(1)), "level", r.getInt(2)), id));
        return m;
    }

    private ApiException emailInUse() {
        return ApiException.conflict("INVALID_STATE", "EMAIL_IN_USE", "Email is already in use");
    }

    private void validate(Input i) {
        if (i.name() == null || i.name().trim().isEmpty() || i.name().trim().length() > 100 || i.email() == null || !i.email().trim().matches("(?i)^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$") || i.email().trim().length() > 254 || (i.city() != null && i.city().trim().length() > 80) || (i.bio() != null && i.bio().trim().length() > 500) || !url(i.linkedinUrl()) || !url(i.portfolioUrl()) || (i.targetRoles() != null && (i.targetRoles().size() > 10 || i.targetRoles().stream().anyMatch(x -> x == null || x.trim().isEmpty() || x.trim().length() > 100))))
            throw ApiException.validation("Invalid participant fields");
        LocalDate birth = date(i.birthDate());
        if (birth != null && birth.isAfter(LocalDate.now()))
            throw ApiException.validation("birthDate cannot be in the future");
    }

    private LocalDate date(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return LocalDate.parse(value);
        } catch (Exception ex) {
            throw ApiException.validation("birthDate must be a valid ISO date");
        }
    }

    private boolean url(String s) {
        if (s == null || s.isBlank()) return true;
        String v = s.trim();
        return v.length() <= 300 && (v.startsWith("http://") || v.startsWith("https://"));
    }

    private void saveRoles(String id, List<String> roles) {
        if (roles != null) for (int i = 0; i < roles.size(); i++)
            db.update("insert into participant_target_roles(participant_id,position,target_role) values(?,?,?)", id, i, roles.get(i).trim());
    }

    private String skillName(String s) {
        return Map.ofEntries(Map.entry("java", "Java"), Map.entry("sql", "SQL"), Map.entry("flutter", "Flutter"), Map.entry("dotnet", ".NET"), Map.entry("cloud", "Cloud"), Map.entry("linux", "Linux"), Map.entry("python", "Python"), Map.entry("javascript", "JavaScript"), Map.entry("docker", "Docker"), Map.entry("communication", "Comunicação"), Map.entry("teamwork", "Trabalho em equipe"), Map.entry("leadership", "Liderança"), Map.entry("problem_solving", "Resolução de problemas"), Map.entry("creativity", "Criatividade")).getOrDefault(s, s);
    }

    private String skillCategory(String s) {
        return Set.of("communication", "teamwork", "leadership", "problem_solving", "creativity").contains(s) ? "BEHAVIORAL" : "TECHNICAL";
    }

    private String blank(String s) {
        return s == null ? "" : s.trim();
    }

    private String optional(String s) {
        return s == null ? null : s.trim();
    }

    private String value(String s) {
        return s == null ? "" : s;
    }

    private int count(String q, Object... a) {
        return db.queryForObject(q, Integer.class, a);
    }
}
