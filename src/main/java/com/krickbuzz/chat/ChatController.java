package com.krickbuzz.chat;

import com.krickbuzz.ai.LlmClient;
import com.krickbuzz.auth.AuthController;
import com.krickbuzz.auth.User;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class ChatController {

    public record Request(String text) {}

    private static final List<String> BAD_WORDS = List.of("idiot", "stupid", "fuck", "bastard","trash","useless");

    private final ChatRepository messages;
    private final AuthController auth;
    private final LlmClient llm;
    private final ApplicationEventPublisher events;
    private final Map<Long, Deque<Long>> recent = new ConcurrentHashMap<>();

    public ChatController(ChatRepository messages, AuthController auth,
                          LlmClient llm, ApplicationEventPublisher events) {
        this.messages = messages;
        this.auth = auth;
        this.llm = llm;
        this.events = events;
    }

    @PostMapping("/api/matches/demo/chat")
    public ChatMessage send(
            @RequestHeader(value = "Authorization", required = false) String header,
            @RequestBody Request req) {
        User user = auth.requireUser(header);
        if (req.text() == null || req.text().isBlank() || req.text().length() > 200) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "1 to 200 characters");
        }
        checkRate(user.id);
        if (isAbuse(req.text())) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, "Blocked as abuse");
        }
        ChatMessage m = new ChatMessage();
        m.name = user.name;
        m.text = req.text();
        messages.save(m);
        events.publishEvent(m);      // the WebSocket sends it to every fan
        return m;
    }

    // at most 5 messages in any 10 seconds, per user
    private void checkRate(Long userId) {
        Deque<Long> times = recent.computeIfAbsent(userId, id -> new ArrayDeque<>());
        synchronized (times) {
            long now = System.currentTimeMillis();
            while (!times.isEmpty() && now - times.peekFirst() > 10_000) times.pollFirst();
            if (times.size() >= 5) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Slow down");
            }
            times.addLast(now);
        }
    }

    // word list first (works even if the AI is down), then the AI
    private boolean isAbuse(String text) {
        String lower = text.toLowerCase();
        if (BAD_WORDS.stream().anyMatch(lower::contains)) return true;
        String verdict = llm.ask("You moderate a cricket fan chat. Reply with only BLOCK if the "
                + "message is abusive, hateful or harassing, otherwise only ALLOW.", text);

        System.out.println("AI verdict: "+ verdict);
        return verdict != null && verdict.toUpperCase().contains("BLOCK");
    }
}