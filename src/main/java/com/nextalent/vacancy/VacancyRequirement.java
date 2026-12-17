package com.nextalent.vacancy;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "vacancy_requirements")
public class VacancyRequirement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vacancy_id", nullable = false)
    private Vacancy vacancy;

    @Column(name = "skill_id", nullable = false, length = 64)
    private String skillId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SkillCategory category;

    @Column(name = "min_level", nullable = false)
    private int minLevel;

    protected VacancyRequirement() {
    }

    public Long getId() {
        return id;
    }

    public String getSkillId() {
        return skillId;
    }

    public SkillCategory getCategory() {
        return category;
    }

    public int getMinLevel() {
        return minLevel;
    }
}