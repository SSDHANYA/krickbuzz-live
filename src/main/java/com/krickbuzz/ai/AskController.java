package com.krickbuzz.ai;

import com.krickbuzz.auth.AuthController;
import com.krickbuzz.ball.Ball;
import com.krickbuzz.ball.BallSimulator;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class AskController {

    public record Question(String question) {}

    private final BallSimulator simulator;
    private final AuthController auth;
    private final LlmClient llm;

    public AskController(BallSimulator simulator, AuthController auth, LlmClient llm) {
        this.simulator = simulator;
        this.auth = auth;
        this.llm = llm;
    }

    @PostMapping("/api/matches/demo/ask")
    public Map<String, String> ask(
            @RequestHeader(value = "Authorization", required = false) String header,
            @RequestBody Question q) {
        auth.requireUser(header);
        if (q.question() == null || q.question().isBlank() || q.question().length() > 200) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ask a short question");
        }
        return Map.of("answer", answer(classify(q.question())));
    }

    // the AI only picks a category. It never produces a number.
    private String classify(String question) {
        String label = llm.ask("Classify a question about the current cricket match. Reply with one "
                + "word only: SCORE, TOP_SCORER, TOP_BOWLER, SIXES, FOURS or OTHER. "
                + "Use OTHER for anything else, including past matches or predictions.", question);
        if (label != null) return label.trim().toUpperCase();

        String s = question.toLowerCase();   // fallback when the AI is unavailable
        if (s.contains("top scorer") || s.contains("most runs")) return "TOP_SCORER";
        if (s.contains("most wickets") || s.contains("top bowler")) return "TOP_BOWLER";
        if (s.contains("six")) return "SIXES";
        if (s.contains("four")) return "FOURS";
        if (s.contains("score")) return "SCORE";
        return "OTHER";
    }

    // every number is calculated here from the stored balls
    private String answer(String label) {
        List<Ball> all = simulator.since(0);
        if (all.isEmpty()) return "The match has not started yet.";
        Ball last = all.get(all.size() - 1);
        List<Ball> match = all.stream().filter(b -> b.cycle() == last.cycle()).toList();

        return switch (label) {
            case "SCORE" -> {
                List<Ball> inn = match.stream().filter(b -> b.innings() == last.innings()).toList();
                int runs = inn.stream().mapToInt(b -> b.runs() + b.extras()).sum();
                long wickets = inn.stream().filter(Ball::wicket).count();
                long legal = inn.stream().filter(Ball::legal).count();
                yield (last.innings() == 1 ? "Chennai" : "Mumbai") + " are " + runs + "/" + wickets
                        + " after " + legal / 6 + "." + legal % 6 + " overs.";
            }
            case "TOP_SCORER" -> leader(match, b -> true, Ball::batter, Ball::runs, "runs");
            case "TOP_BOWLER" -> leader(match, Ball::wicket, Ball::bowler, b -> 1, "wickets");
            case "SIXES" -> match.stream().filter(b -> b.runs() == 6).count() + " sixes so far.";
            case "FOURS" -> match.stream().filter(b -> b.runs() == 4).count() + " fours so far.";
            default -> "Sorry, the match data cannot answer that.";
        };
    }

    private String leader(List<Ball> balls, Predicate<Ball> filter,
                          java.util.function.Function<Ball, String> player, ToIntFunction<Ball> value, String unit) {
        return balls.stream().filter(filter)
                .collect(Collectors.groupingBy(player, Collectors.summingInt(value)))
                .entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(e -> e.getKey() + " leads with " + e.getValue() + " " + unit + ".")
                .orElse("No " + unit + " yet.");
    }
}