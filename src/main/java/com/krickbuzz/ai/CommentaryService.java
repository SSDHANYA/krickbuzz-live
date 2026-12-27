package com.krickbuzz.ai;

import com.krickbuzz.ball.Ball;
import com.krickbuzz.chat.ChatMessage;
import com.krickbuzz.ws.MatchSocketHandler;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class CommentaryService {

    private final LlmClient llm;
    private final MatchSocketHandler socket;
    private final ApplicationEventPublisher events;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private long lastCall = 0;
    private int calls = 0;

    public CommentaryService(LlmClient llm, MatchSocketHandler socket,
                             ApplicationEventPublisher events) {
        this.llm = llm;
        this.socket = socket;
        this.events = events;
    }

    @EventListener
    public void onBall(Ball ball) {
        if (socket.hasFans()) {
            worker.submit(() -> comment(ball));
        }
    }

    private void comment(Ball b) {
        String facts = b.bowler() + " to " + b.batter() + ": " + result(b);
        String line = null;
        if (System.currentTimeMillis() - lastCall > 6000 && calls < 500) {
            lastCall = System.currentTimeMillis();
            calls++;
            line = llm.ask("Write one short line of cricket commentary using only the facts "
                    + "given. Do not add scores, names or numbers that are not there.", facts);
        }
        ChatMessage m = new ChatMessage();
        m.type = "comment";
        m.name = "Commentary";
        m.text = line != null ? line : facts;
        events.publishEvent(m);
    }

    private String result(Ball b) {
        if (b.wicket()) return "out, wicket";
        if (b.extraType() != null) return b.extraType() + ", " + b.extras() + " extra";
        return b.runs() + " runs";
    }
}