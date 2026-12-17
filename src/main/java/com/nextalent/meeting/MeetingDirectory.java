package com.nextalent.meeting;

import java.util.List;
import java.util.Optional;

public interface MeetingDirectory {

    Optional<Person> currentUser();

    List<Person> activeUsers();

    Optional<Person> findUser(String id);

    Optional<String> findParticipantName(String id);

    Optional<VacancyInfo> findVacancy(String id);

    record Person(String id, String name, String jobTitle, boolean agendaAccess) {}

    record VacancyInfo(Integer number, String title) {}
}
