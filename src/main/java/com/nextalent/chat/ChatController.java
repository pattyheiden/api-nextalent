package com.nextalent.chat;

import com.nextalent.chat.ChatService.Contact;
import com.nextalent.chat.ChatService.Conversation;
import com.nextalent.chat.ChatService.Message;
import com.nextalent.chat.ChatService.MessageInput;
import com.nextalent.config.AuthPrincipal;
import jakarta.validation.Valid;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/conversations")
public class ChatController {

    private final ChatService service;

    public ChatController(ChatService service) {
        this.service = service;
    }

    @GetMapping
    public List<Conversation> conversations(@AuthenticationPrincipal AuthPrincipal user) {
        return service.conversations(user);
    }

    @GetMapping("/contacts")
    public List<Contact> contacts(@AuthenticationPrincipal AuthPrincipal user) {
        return service.contacts(user);
    }

    @GetMapping("/{contactId}/messages")
    public List<Message> messages(@PathVariable String contactId, @AuthenticationPrincipal AuthPrincipal user) {
        return service.messages(contactId, user);
    }

    @PostMapping("/{contactId}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public Message send(
            @PathVariable String contactId,
            @Valid @RequestBody MessageInput input,
            @AuthenticationPrincipal AuthPrincipal user
    ) {
        return service.send(contactId, input, user);
    }

    @PostMapping("/{contactId}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAsRead(@PathVariable String contactId, @AuthenticationPrincipal AuthPrincipal user) {
        service.markAsRead(contactId, user);
    }
}
