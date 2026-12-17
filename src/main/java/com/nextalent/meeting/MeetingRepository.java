package com.nextalent.meeting;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MeetingRepository extends JpaRepository<Meeting, String> {

    Optional<Meeting> findByCode(String code);

    @Query("""
        SELECT m FROM Meeting m
        WHERE m.startsAt < :to AND m.endsAt > :from
          AND (m.hostId = :userId OR :userId MEMBER OF m.attendeeIds)
        ORDER BY m.startsAt, m.id
        """)
    List<Meeting> findForUser(@Param("userId") String userId, @Param("from") Instant from, @Param("to") Instant to);

    @Query("""
        SELECT m FROM Meeting m
        WHERE m.status = com.nextalent.meeting.MeetingStatus.SCHEDULED
          AND m.startsAt < :to AND m.endsAt > :from
        """)
    List<Meeting> findScheduledBetween(@Param("from") Instant from, @Param("to") Instant to);

    @Query(value = "SELECT id FROM meeting_lock WHERE id = 1 FOR UPDATE", nativeQuery = true)
    Integer lockAgenda();
}
