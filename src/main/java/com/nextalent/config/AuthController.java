package com.nextalent.config;

import com.nextalent.common.ApiException;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class AuthController {
    private static final Set<String> ROLES = Set.of("LEADER", "INCUBATOR");
    private static final Set<String> PERMISSIONS = Set.of("USERS_MANAGE", "VACANCIES_MANAGE", "SELECTION_MANAGE", "STAGES_MANAGE", "COHORTS_MANAGE", "EVOLUTIONS_MANAGE",
            "RECOMMENDATIONS_ACCESS", "WAITLIST_ACCESS", "FOLLOW_UPS_ACCESS", "AGENDA_ACCESS");
    private static final int MAX_PASSWORD_BYTES = 72;
    private final JdbcTemplate jdbc;
    private final JwtTokenService tokens;
    private final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder();

    public AuthController(JdbcTemplate jdbc, JwtTokenService tokens) {
        this.jdbc = jdbc;
        this.tokens = tokens;
    }

    public record Credentials(String email, String password) {
    }

    public record UserInput(String name, String email, String jobTitle, String role, List<String> permissions,
                            Boolean active, String password) {
    }

    public record UserView(String id, String name, String email, String jobTitle, String role, List<String> permissions,
                           boolean active) {
    }

    public record LoginResponse(String token, UserView user) {
    }

    private record CredentialRow(String id, String passwordHash, boolean active) {
    }

    @PostMapping("/auth/login")
    public LoginResponse login(@RequestBody Credentials input) {
        if (input.email() == null || input.password() == null)
            throw ApiException.validation("Email and password are required");
        String email = input.email().trim().toLowerCase(Locale.ROOT);
        List<CredentialRow> rows = jdbc.query("select id,password_hash,active from users where lower(email)=?", (rs, n) -> new CredentialRow(rs.getString(1), rs.getString(2), rs.getBoolean(3)), email);
        if (rows.isEmpty() || !passwords.matches(input.password(), rows.get(0).passwordHash()))
            throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Invalid email or password", Map.of());
        if (!rows.get(0).active())
            throw new ApiException(HttpStatus.FORBIDDEN, "USER_INACTIVE", "User is inactive", Map.of());
        UserView user = view(rows.get(0).id());
        AuthPrincipal p = new AuthPrincipal(user.role(), user.id(), user.name(), user.jobTitle(), Set.copyOf(user.permissions()));
        return new LoginResponse(tokens.issue(p), user);
    }

    @PostMapping("/auth/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout() {
    }

    @GetMapping("/auth/me")
    public UserView me(@AuthenticationPrincipal AuthPrincipal p) {
        return view(p.identityId());
    }

    @GetMapping("/users")
    public List<UserView> users() {
        return jdbc.query("select id from users order by lower(name)", (rs, n) -> rs.getString(1)).stream().map(this::view).toList();
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public UserView create(@RequestBody UserInput in) {
        validate(in, true);
        String id = "u-" + UUID.randomUUID().toString().substring(0, 8);
        String email = in.email().trim().toLowerCase(Locale.ROOT);
        if (count("select count(*) from users where lower(email)=?", email) > 0)
            throw emailInUse();
        jdbc.update("insert into users(id,name,email,job_title,role,active,password_hash) values(?,?,?,?,?,?,?)", id, in.name().trim(), email, in.jobTitle().trim(), in.role(), in.active() == null || in.active(), passwords.encode(in.password()));
        savePermissions(id, in.permissions());
        return view(id);
    }

    @PutMapping("/users/{id}")
    @Transactional
    public UserView update(@PathVariable String id, @RequestBody UserInput in, @AuthenticationPrincipal AuthPrincipal actor) {
        UserView current = view(id);
        validate(in, false);
        String name = in.name().trim(), email = in.email().trim().toLowerCase(Locale.ROOT), title = in.jobTitle().trim(), role = in.role();
        List<String> perms = in.permissions();
        boolean active = in.active() == null ? current.active() : in.active();
        if (count("select count(*) from users where lower(email)=? and id<>?", email, id) > 0)
            throw emailInUse();
        if (id.equals(actor.identityId()) && (!active || !perms.contains("USERS_MANAGE")))
            throw ApiException.conflict("INVALID_STATE", "OWN_ACCESS", "Cannot remove own user management access");
        if (in.password() == null || in.password().isBlank())
            jdbc.update("update users set name=?,email=?,job_title=?,role=?,active=? where id=?", name, email, title, role, active, id);
        else
            jdbc.update("update users set name=?,email=?,job_title=?,role=?,active=?,password_hash=? where id=?", name, email, title, role, active, passwords.encode(in.password()), id);
        jdbc.update("delete from user_permissions where user_id=?", id);
        savePermissions(id, perms);
        return view(id);
    }

    private void validate(UserInput in, boolean create) {
        String name = in.name(), email = in.email(), title = in.jobTitle(), role = in.role(), password = in.password();
        List<String> permissions = in.permissions();
        if (name == null || name.trim().isEmpty() || name.trim().length() > 100 || email == null || !email.trim().matches("(?i)^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$") || email.trim().length() > 254 || title == null || title.trim().isEmpty() || title.trim().length() > 80 || role == null || !ROLES.contains(role) || permissions == null || permissions.stream().anyMatch(p -> p == null || !PERMISSIONS.contains(p)) || permissions.stream().distinct().count() != permissions.size() || (create && (password == null || password.length() < 6)) || (!create && password != null && !password.isBlank() && password.length() < 6) || (password != null && password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES))
            throw ApiException.validation("Invalid user fields");
    }

    private ApiException emailInUse() {
        return ApiException.conflict("INVALID_STATE", "EMAIL_IN_USE", "Email is already in use");
    }

    private void savePermissions(String id, List<String> ps) {
        for (String p : ps) jdbc.update("insert into user_permissions(user_id,permission) values(?,?)", id, p);
    }

    private UserView view(String id) {
        List<UserView> rows = jdbc.query("select id,name,email,job_title,role,active from users where id=?", (rs, n) -> new UserView(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5), List.of(), rs.getBoolean(6)), id);
        if (rows.isEmpty()) throw ApiException.notFound("User not found: " + id);
        UserView u = rows.get(0);
        return view(u.id(), u.name(), u.email(), u.jobTitle(), u.role(), u.active());
    }

    private UserView view(String id, String n, String e, String j, String r, boolean a) {
        List<String> ps = jdbc.query("select permission from user_permissions where user_id=? order by permission", (rs, k) -> rs.getString(1), id);
        return new UserView(id, n, e, j, r, ps, a);
    }

    private int count(String sql, Object... args) {
        return jdbc.queryForObject(sql, Integer.class, args);
    }
}
