package com.nextalent.reservation;

import org.springframework.data.jpa.repository.JpaRepository;

public interface InterestRepository extends JpaRepository<Interest, String> {
    boolean existsByParticipantIdAndVacancyId(String participantId, String vacancyId);
}