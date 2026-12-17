package com.nextalent.vacancy;

import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VacancyRepository extends JpaRepository<Vacancy, String> {

    List<Vacancy> findAllByOrderByIdAsc();

    boolean existsByNumber(Integer number);

    boolean existsByNumberAndIdNot(Integer number, String id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT v FROM Vacancy v WHERE v.id = :id")
    Optional<Vacancy> findByIdForUpdate(@Param("id") String id);
}