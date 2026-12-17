package com.nextalent.vacancy;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "vacancies")
public class Vacancy {

    @Id
    @Column(length = 64)
    private String id;

    @Column(nullable = false)
    private Integer number;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(name = "company_name", nullable = false, length = 150)
    private String companyName;

    @Column(name = "leader_id", nullable = false, length = 64)
    private String leaderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VacancyStatus status;

    @Column(name = "max_reservations")
    private Integer maxReservations;

    @Version
    @Column(nullable = false)
    private Long version = 0L;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "vacancy", fetch = FetchType.EAGER)
    @OrderBy("id ASC")
    private List<VacancyRequirement> requirements = new ArrayList<>();

    protected Vacancy() {
    }

    public String getId() {
        return id;
    }

    public Integer getNumber() {
        return number;
    }

    public void setNumber(Integer number) {
        this.number = number;
    }

    public String getTitle() {
        return title;
    }

    public String getCompanyName() {
        return companyName;
    }

    public String getLeaderId() {
        return leaderId;
    }

    public VacancyStatus getStatus() {
        return status;
    }

    public void setStatus(VacancyStatus status) {
        this.status = status;
    }

    public Integer getMaxReservations() {
        return maxReservations;
    }

    public void setMaxReservations(Integer value) {
        this.maxReservations = value;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setCompanyName(String name) {
        this.companyName = name;
    }

    public void initialize(String id, String title, String company, String leaderId) {
        this.id = id;
        this.title = title;
        this.companyName = company;
        this.leaderId = leaderId;
        this.status = VacancyStatus.OPEN;
        this.createdAt = Instant.now();
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<VacancyRequirement> getRequirements() {
        return requirements;
    }
}
