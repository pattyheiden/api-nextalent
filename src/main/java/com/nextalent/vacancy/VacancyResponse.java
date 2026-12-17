package com.nextalent.vacancy;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;

public record VacancyResponse(String id, Integer number, String title, String companyName, String leaderId, VacancyStatus status,
                              Integer maxReservations, int reservedCount, List<String> stageIds, List<StageItem> stages,
                              List<RequirementResponse> requirements) {
    public record RequirementResponse(String skillId, SkillCategory category, int minLevel) {
    }

    public record StageItem(String id, String name) {
    }

    public static VacancyResponse from(Vacancy v, JdbcTemplate jdbc) {
        List<RequirementResponse> reqs = jdbc
                .query("select skill_id,category,min_level from vacancy_requirements where vacancy_id=? order by id", (rs, n) ->
                        new RequirementResponse(rs.getString(1),
                                SkillCategory.valueOf(rs.getString(2)),
                                rs.getInt(3)), v.getId());
        List<StageItem> stages = jdbc
                .query("select p.id,p.name from vacancy_stages vs join process_stages p on p.id=vs.stage_id where vs.vacancy_id=? order by vs.position", (rs, n) ->
                                new StageItem(rs.getString(1),
                                        rs.getString(2)),
                        v.getId());
        int count = jdbc.queryForObject("select count(*) from reservations where vacancy_id=? and status='RESERVED'", Integer.class, v.getId());
        return new VacancyResponse(
                v.getId(),
                v.getNumber(),
                v.getTitle(),
                v.getCompanyName(),
                v.getLeaderId(),
                v.getStatus(),
                v.getMaxReservations(),
                count,
                stages.stream().map(StageItem::id).toList(),
                stages,
                reqs
        );
    }
}
