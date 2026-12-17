package com.nextalent.chat;

import com.nextalent.common.ApiException;
import com.nextalent.config.AuthPrincipal;
import jakarta.validation.constraints.NotBlank;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChatService {

    private static final String CONVERSATIONS = """
            with mine as (
                select m.*, case when m.sender_id = ? then m.recipient_id else m.sender_id end as contact_id
                from messages m
                where m.sender_id = ? or m.recipient_id = ?
            ), latest as (
                select distinct on (contact_id) * from mine order by contact_id, id desc
            )
            select u.id, u.name, u.job_title, u.active, l.text, l.sender_id, l.created_at, l.read_at,
                   (select count(*) from mine
                    where mine.sender_id = u.id and mine.read_at is null) as unread_count
            from latest l
            join users u on u.id = l.contact_id
            order by l.id desc
            """;

    private static final String MESSAGES = """
            select * from (
                select * from messages
                where (sender_id = ? and recipient_id = ?) or (sender_id = ? and recipient_id = ?)
                order by id desc
                limit 500
            ) recent
            order by id
            """;

    private final JdbcTemplate jdbc;
    private final Clock clock;

    public ChatService(JdbcTemplate jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    public record Contact(String id, String name, String jobTitle, boolean active) {
    }

    public record Conversation(Contact contact, Message lastMessage, int unreadCount) {
    }

    public record Message(String senderId, String text, Instant createdAt, Instant readAt) {
    }

    public record MessageInput(@NotBlank String text) {
    }

    public List<Contact> contacts(AuthPrincipal user) {
        return jdbc.query("""
                select id, name, job_title, active from users
                where active and id <> ?
                order by lower(name), id
                """, this::toContact, user.identityId());
    }

    public List<Conversation> conversations(AuthPrincipal user) {
        String id = user.identityId();
        return jdbc.query(CONVERSATIONS, (row, index) ->
                new Conversation(toContact(row, index), toMessage(row, index), row.getInt("unread_count")), id, id, id);
    }

    public List<Message> messages(String contactId, AuthPrincipal user) {
        requireContact(contactId, user);
        return jdbc.query(MESSAGES, this::toMessage, user.identityId(), contactId, contactId, user.identityId());
    }

    @Transactional
    public Message send(String contactId, MessageInput input, AuthPrincipal user) {
        String text = input.text().strip();
        if (text.length() > 2000) {
            throw ApiException.validation("text must have 1 to 2000 characters");
        }
        if (!requireContact(contactId, user).active()) {
            throw ApiException.conflict("INVALID_STATE", "USER_INACTIVE", "User is inactive");
        }
        Instant now = now();
        jdbc.update("insert into messages(sender_id, recipient_id, text, created_at) values (?, ?, ?, ?)",
                user.identityId(), contactId, text, Timestamp.from(now));
        return new Message(user.identityId(), text, now, null);
    }

    @Transactional
    public void markAsRead(String contactId, AuthPrincipal user) {
        requireContact(contactId, user);
        jdbc.update("update messages set read_at = ? where sender_id = ? and recipient_id = ? and read_at is null",
                Timestamp.from(now()), contactId, user.identityId());
    }

    private Contact requireContact(String id, AuthPrincipal user) {
        return jdbc.query("select id, name, job_title, active from users where id = ? and id <> ?",
                        this::toContact, id, user.identityId())
                .stream().findFirst()
                .orElseThrow(() -> ApiException.notFound("User not found: " + id));
    }

    private Contact toContact(ResultSet row, int index) throws SQLException {
        return new Contact(row.getString("id"), row.getString("name"), row.getString("job_title"),
                row.getBoolean("active"));
    }

    private Message toMessage(ResultSet row, int index) throws SQLException {
        Timestamp readAt = row.getTimestamp("read_at");
        return new Message(row.getString("sender_id"), row.getString("text"),
                row.getTimestamp("created_at").toInstant(), readAt == null ? null : readAt.toInstant());
    }

    private Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.SECONDS);
    }
}
