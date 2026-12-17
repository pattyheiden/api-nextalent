package com.nextalent.vacancy;

import com.nextalent.common.ApiException;
import com.nextalent.reservation.Reservation;
import com.nextalent.reservation.ReservationRepository;
import com.nextalent.reservation.ReservationStatus;
import com.nextalent.reservation.SelectionLock;
import com.nextalent.waitlist.WaitlistService;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VacancyService {
    public record RequirementInput(String skillId, String category, Integer minLevel) {
    }

    public record VacancyInput(Integer number, String title, String companyName, Integer maxReservations, List<String> stageIds,
                               List<RequirementInput> requirements) {
    }

    private static final List<String> DEFAULT_STAGES = List.of("IN_REVIEW", "INTERVIEW", "OFFER");
    private static final Set<String> TECHNICAL = Set.of("java", "sql", "flutter", "dotnet", "cloud", "linux", "python", "javascript", "docker");
    private static final Set<String> BEHAVIORAL = Set.of("communication", "teamwork", "leadership", "problem_solving", "creativity");
    private final VacancyRepository vacancies;
    private final ReservationRepository reservations;
    private final WaitlistService waitlist;
    private final SelectionLock selectionLock;
    private final JdbcTemplate jdbc;

    public VacancyService(VacancyRepository v, ReservationRepository r, WaitlistService w, SelectionLock s, JdbcTemplate j) {
        vacancies = v;
        reservations = r;
        waitlist = w;
        selectionLock = s;
        jdbc = j;
    }

    public List<VacancyResponse> list() {
        return vacancies.findAllByOrderByIdAsc().stream().map(v -> VacancyResponse.from(v, jdbc)).toList();
    }

    public VacancyResponse get(String id) {
        return VacancyResponse.from(find(id), jdbc);
    }

    @Transactional
    public VacancyResponse create(VacancyInput in, String creator) {
        List<String> stages = validate(in);
        if (vacancies.existsByNumber(in.number())) throw numberInUse();
        Vacancy v = new Vacancy();
        v.initialize("v-" + UUID.randomUUID().toString().substring(0, 8), in.title().trim(), in.companyName().trim(), creator);
        v.setNumber(in.number());
        v.setMaxReservations(in.maxReservations());
        v = vacancies.saveAndFlush(v);
        saveStages(v.getId(), stages);
        saveRequirements(v, in.requirements());
        return get(v.getId());
    }

    @Transactional
    public VacancyResponse update(String id, VacancyInput in) {
        Vacancy v = vacancies.findByIdForUpdate(id).orElseThrow(() -> ApiException.notFound("Vacancy not found: " + id));
        if (v.getStatus() != VacancyStatus.OPEN) throw ApiException.invalidState("Only OPEN vacancies can be edited");
        List<String> stages = validate(in);
        if (vacancies.existsByNumberAndIdNot(in.number(), id)) throw numberInUse();
        int active = reservations.findByVacancyIdAndStatus(id, ReservationStatus.RESERVED).size();
        if (in.maxReservations() != null && in.maxReservations() < active)
            throw ApiException.validation("maxReservations cannot be lower than active reservations");
        Set<String> activeStages = new HashSet<>();
        reservations.findByVacancyIdAndStatus(id, ReservationStatus.RESERVED).forEach(r -> activeStages.add(r.getStage()));
        if (!new HashSet<>(stages).containsAll(activeStages))
            throw ApiException.invalidState("An active reservation uses a removed stage");
        v.setNumber(in.number());
        v.setTitle(in.title().trim());
        v.setCompanyName(in.companyName().trim());
        v.setMaxReservations(in.maxReservations());
        vacancies.saveAndFlush(v);
        jdbc.update("delete from vacancy_stages where vacancy_id=?", id);
        saveStages(id, stages);
        jdbc.update("delete from vacancy_requirements where vacancy_id=?", id);
        saveRequirements(v, in.requirements());
        return get(id);
    }

    @Transactional
    public VacancyResponse close(String id) {
        selectionLock.acquire();
        Vacancy v = vacancies.findByIdForUpdate(id).orElseThrow(() -> ApiException.notFound("Vacancy not found: " + id));
        if (v.getStatus() != VacancyStatus.OPEN) throw ApiException.invalidState("Only OPEN vacancies can be closed");
        reservations.findByVacancyIdAndStatus(id, ReservationStatus.RESERVED).forEach(Reservation::markCancelled);
        v.setStatus(VacancyStatus.CLOSED);
        vacancies.saveAndFlush(v);
        waitlist.refresh();
        return get(id);
    }

    private Vacancy find(String id) {
        return vacancies.findById(id).orElseThrow(() -> ApiException.notFound("Vacancy not found: " + id));
    }

    private ApiException numberInUse() {
        return ApiException.conflict("INVALID_STATE", "VACANCY_NUMBER_IN_USE", "Vacancy number is already in use");
    }

    private List<String> validate(VacancyInput in) {
        if (in == null || in.title() == null || in.title().trim().isEmpty() || in.title().trim().length() > 100 || in.companyName() == null || in.companyName().trim().isEmpty() || in.companyName().trim().length() > 100)
            throw ApiException.validation("title and companyName are required");
        if (in.number() == null || in.number() < 1 || in.number() > 999999)
            throw ApiException.validation("number must be between 1 and 999999");
        if (in.maxReservations() != null && (in.maxReservations() < 1 || in.maxReservations() > 50))
            throw ApiException.validation("maxReservations must be between 1 and 50");
        List<String> stages = in.stageIds() == null ? DEFAULT_STAGES : in.stageIds();
        if (stages.isEmpty() || stages.stream().distinct().count() != stages.size())
            throw ApiException.validation("stageIds must contain unique stages");
        String marks = String.join(",", java.util.Collections.nCopies(stages.size(), "?"));
        Integer known = jdbc.queryForObject("select count(*) from process_stages where id in (" + marks + ")", Integer.class, stages.toArray());
        if (known == null || known != stages.size())
            throw ApiException.validation("stageIds contains an unknown stage");
        if (in.requirements() == null || in.requirements().isEmpty())
            throw ApiException.validation("requirements are required");
        Set<String> ids = new HashSet<>();
        boolean tech = false, behavior = false;
        for (RequirementInput r : in.requirements()) {
            if (r == null || r.skillId() == null || r.skillId().isBlank() || !ids.add(r.skillId()) || r.minLevel() == null || r.minLevel() < 1 || r.minLevel() > 5)
                throw ApiException.validation("Invalid or duplicate requirement");
            if (r.category() == null) throw ApiException.validation("Requirement category is required");
            try {
                SkillCategory c = SkillCategory.valueOf(r.category());
                if ((c == SkillCategory.TECHNICAL && !TECHNICAL.contains(r.skillId())) || (c == SkillCategory.BEHAVIORAL && !BEHAVIORAL.contains(r.skillId())))
                    throw ApiException.validation("Skill id and category do not match the skill catalogue");
                tech |= c == SkillCategory.TECHNICAL;
                behavior |= c == SkillCategory.BEHAVIORAL;
            } catch (IllegalArgumentException e) {
                throw ApiException.validation("Invalid requirement category");
            }
        }
        if (!tech || !behavior)
            throw ApiException.validation("At least one technical and one behavioral requirement are required");
        return stages;
    }

    private void saveStages(String id, List<String> stages) {
        for (int i = 0; i < stages.size(); i++)
            jdbc.update("insert into vacancy_stages(vacancy_id,stage_id,position) values(?,?,?)", id, stages.get(i), i);
    }

    private void saveRequirements(Vacancy v, List<RequirementInput> reqs) {
        for (RequirementInput r : reqs)
            jdbc.update("insert into vacancy_requirements(vacancy_id,skill_id,category,min_level) values(?,?,?,?)", v.getId(), r.skillId(), r.category(), r.minLevel());
    }
}
