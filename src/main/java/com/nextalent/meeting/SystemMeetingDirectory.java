package com.nextalent.meeting;

import com.nextalent.config.AuthPrincipal;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class SystemMeetingDirectory implements MeetingDirectory {

    private static final String AGENDA_ACCESS = "AGENDA_ACCESS";
    private static final String SELECT_USER = """
            select u.id, u.name, u.job_title,
                   exists (select 1 from user_permissions p
                           where p.user_id = u.id and p.permission = 'AGENDA_ACCESS') as agenda_access
            from users u
            """;

    private final JdbcTemplate jdbc;

    public SystemMeetingDirectory(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Person> currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AuthPrincipal user) {
            return Optional.of(new Person(user.identityId(), user.name(), user.jobTitle(), user.can(AGENDA_ACCESS)));
        }
        return Optional.empty();
    }

    @Override
    public List<Person> activeUsers() {
        return jdbc.query(SELECT_USER + "where u.active order by lower(u.name)", this::toPerson);
    }

    @Override
    public Optional<Person> findUser(String id) {
        return jdbc.query(SELECT_USER + "where u.id = ?", this::toPerson, id).stream().findFirst();
    }

    @Override
    public Optional<String> findParticipantName(String id) {
        return jdbc.query("select name from participants where id = ?", (row, index) -> row.getString(1), id)
                .stream().findFirst();
    }

    @Override
    public Optional<VacancyInfo> findVacancy(String id) {
        return jdbc.query("select number, title from vacancies where id = ?",
                        (row, index) -> new VacancyInfo(row.getInt(1), row.getString(2)), id)
                .stream().findFirst();
    }

    private Person toPerson(ResultSet row, int index) throws SQLException {
        return new Person(row.getString("id"), row.getString("name"), row.getString("job_title"),
                row.getBoolean("agenda_access"));
    }
}
