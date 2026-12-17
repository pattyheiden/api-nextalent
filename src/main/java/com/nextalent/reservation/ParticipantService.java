package com.nextalent.reservation;

import com.nextalent.common.ApiException;
import com.nextalent.integration.CompatibilityDtos.CompatibilityInput;
import com.nextalent.integration.CompatibilityDtos.CompatibilityRequirementInput;
import com.nextalent.integration.CompatibilityDtos.CompatibilityRequirementResult;
import com.nextalent.integration.CompatibilityDtos.CompatibilityResult;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class ParticipantService {
    private final JdbcTemplate jdbc;

    public ParticipantService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<String> participantIds() {
        return jdbc.query("select id from participants order by name", (rs, n) -> rs.getString(1));
    }

    public void requireParticipant(String id) {
        Boolean exists = jdbc.queryForObject("select exists(select 1 from participants where id=?)", Boolean.class, id);
        if (!Boolean.TRUE.equals(exists)) throw ApiException.notFound("Participant not found: " + id);
    }

    public CompatibilityResult compatibility(CompatibilityInput input) {
        requireParticipant(input.participantId());
        List<CompatibilityRequirementResult> results = new ArrayList<>();
        List<BigDecimal> technical = new ArrayList<>(), behavioral = new ArrayList<>();
        for (CompatibilityRequirementInput requirement : input.requirements()) {
            Integer level = jdbc.query("select level from participant_skills where participant_id=? and skill_id=?",
                    rs -> rs.next() ? rs.getInt(1) : 0, input.participantId(), requirement.skillId());
            int actual = level == null ? 0 : level;
            BigDecimal points = BigDecimal.valueOf(100L * Math.min(actual, requirement.minLevel()))
                    .divide(BigDecimal.valueOf(requirement.minLevel()), 10, RoundingMode.HALF_UP);
            String status = actual == 0 ? "NOT_MET" : actual < requirement.minLevel() ? "PARTIAL" : "MET";
            results.add(new CompatibilityRequirementResult(requirement.skillId(), requirement.category(),
                    requirement.minLevel(), actual, status, actual >= requirement.minLevel()
                    ? "Required level met" : "Current level is below required level"));
            ("TECHNICAL".equals(requirement.category()) ? technical : behavioral).add(points);
        }
        if (technical.isEmpty() || behavioral.isEmpty())
            throw ApiException.validation("Both requirement categories are required");
        BigDecimal ts = average(technical), bs = average(behavioral);
        BigDecimal overall = ts.add(bs).divide(BigDecimal.valueOf(2), 10, RoundingMode.HALF_UP);
        return new CompatibilityResult(input.participantId(), input.vacancyId(), round(ts), round(bs), round(overall), results);
    }

    private BigDecimal average(List<BigDecimal> xs) {
        return xs.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(xs.size()), 10, RoundingMode.HALF_UP);
    }

    private BigDecimal round(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
