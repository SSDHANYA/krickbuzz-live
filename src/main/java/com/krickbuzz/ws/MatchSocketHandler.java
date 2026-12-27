package com.krickbuzz.ws;
import com.krickbuzz.chat.ChatMessage;
import com.krickbuzz.ball.Ball;
import com.krickbuzz.ball.BallSimulator;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.ObjectMapper;

@Component
public class MatchSocketHandler extends TextWebSocketHandler {

    // each connected fan -> the last seq we sent them
    private final Map<WebSocketSession, Long> fans = new ConcurrentHashMap<>();
    private final BallSimulator simulator;
    private final ObjectMapper mapper;

    public MatchSocketHandler(BallSimulator simulator, ObjectMapper mapper) {
        this.simulator = simulator;
        this.mapper = mapper;
    }

    // synchronized: a live ball cannot slip in while we send the missed ones
    @Override
    public synchronized void afterConnectionEstablished(WebSocketSession session) throws IOException {
        var params = UriComponentsBuilder.fromUri(session.getUri()).build().getQueryParams();
        if (!"demo".equals(params.getFirst("matchId"))) {
            session.close(CloseStatus.BAD_DATA);
            return;
        }
        String since = params.getFirst("since");
        long last = since == null ? 0 : Long.parseLong(since);
        fans.put(session, last);
        for (Ball ball : simulator.since(last)) {
            send(session, ball);
        }
    }

    @EventListener
    public synchronized void onBall(Ball ball) {
        for (WebSocketSession session : fans.keySet()) {
            send(session, ball);
        }
    }

    private void send(WebSocketSession session, Ball ball) {
        Long last = fans.get(session);
        if (last == null || ball.seq() <= last) return;   // already sent
        try {
            session.sendMessage(new TextMessage(mapper.writeValueAsString(ball)));
            fans.put(session, ball.seq());
        } catch (IOException | IllegalStateException e) {
            fans.remove(session);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        fans.remove(session);
    }
    @EventListener
    public synchronized void onChat(ChatMessage message) {
        for (WebSocketSession session : fans.keySet()) {
            try {
                session.sendMessage(new TextMessage(mapper.writeValueAsString(message)));
            } catch (IOException | IllegalStateException e) {
                fans.remove(session);
            }
        }
    }
    public boolean hasFans() {
        return !fans.isEmpty();
    }
}