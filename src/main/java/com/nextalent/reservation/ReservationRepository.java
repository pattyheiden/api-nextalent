package com.nextalent.reservation;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservationRepository extends JpaRepository<Reservation, String> {

    boolean existsByParticipantIdAndStatusIn(String participantId, Collection<ReservationStatus> statuses);

    boolean existsByVacancyIdAndStatusIn(String vacancyId, Collection<ReservationStatus> statuses);

    List<Reservation> findByStatusIn(Collection<ReservationStatus> statuses);

    List<Reservation> findByVacancyIdAndStatusIn(String vacancyId, Collection<ReservationStatus> statuses);

    List<Reservation> findByVacancyIdAndStatus(String vacancyId, ReservationStatus status);

    boolean existsByParticipantIdAndStatus(String participantId, ReservationStatus status);

    @Query("""
            SELECT r FROM Reservation r
            JOIN FETCH r.vacancy v
            WHERE r.participantId = :participantId
            ORDER BY r.updatedAt DESC, r.id ASC
            """)
    List<Reservation> findHistoryForParticipant(@Param("participantId") String participantId);

    @Query("""
            SELECT r FROM Reservation r
            JOIN FETCH r.vacancy v
            WHERE (:participantId IS NULL OR r.participantId = :participantId)
              AND (:vacancyId IS NULL OR v.id = :vacancyId)
              AND (:leaderId IS NULL OR r.leaderId = :leaderId)
            ORDER BY r.updatedAt DESC, r.id ASC
            """)
    List<Reservation> findFiltered(
            @Param("participantId") String participantId,
            @Param("vacancyId") String vacancyId,
            @Param("leaderId") String leaderId
    );
}
