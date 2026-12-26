
package com.krickbuzz.prediction;

import com.krickbuzz.auth.AuthController;
import com.krickbuzz.auth.User;
import com.krickbuzz.ball.Ball;
import com.krickbuzz.ball.BallSimulator;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
        import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/matches/demo")
public class PredictionController {

    public record Request(Integer innings, Integer over, String bucket) {}

    private static final List<String> BUCKETS = List.of("0-5", "6-10", "11+");

    private final PredictionRepository predictions;
    private final AuthController auth;
    private final BallSimulator simulator;
    private Ball previous;

    public PredictionController(PredictionRepository predictions,
                                AuthController auth, BallSimulator simulator) {
        this.predictions = predictions;
        this.auth = auth;
        this.simulator = simulator;
    }

    @GetMapping("/predictions/next")
    public Map<String, Integer> next() {
        int[] n = simulator.nextOver();
        return Map.of("innings", n[1], "over", n[2]);
    }

    @PostMapping("/predictions")
    public Map<String, Object> predict(
            @RequestHeader(value = "Authorization", required = false) String header,
            @RequestBody Request req) {
        User user = auth.requireUser(header);
        if (req.innings() == null || req.over() == null || req.bucket() == null
                || !BUCKETS.contains(req.bucket())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid prediction");
        }
        // lock the simulator so the over cannot start while we save
        synchronized (simulator) {
            int[] n = simulator.nextOver();
            if (req.innings() != n[1] || req.over() != n[2]) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "That over is locked or too far ahead");
            }
            if (predictions.existsByUserIdAndCycleAndInningsAndOverNo(user.id, n[0], n[1], n[2])) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Already predicted");
            }
            Prediction p = new Prediction();
            p.userId = user.id;
            p.userName = user.name;
            p.cycle = n[0];
            p.innings = n[1];
            p.overNo = n[2];
            p.bucket = req.bucket();
            predictions.save(p);
        }
        return Map.of("saved", true);
    }

    // when the first ball of a new over arrives, the previous over is finished
    @EventListener
    public void onBall(Ball ball) {
        if (previous != null && (ball.over() != previous.over()
                || ball.innings() != previous.innings() || ball.cycle() != previous.cycle())) {
            score(previous);
        }
        previous = ball;
    }

    private void score(Ball last) {
        int runs = simulator.since(0).stream()
                .filter(b -> b.cycle() == last.cycle() && b.innings() == last.innings()
                        && b.over() == last.over())
                .mapToInt(b -> b.runs() + b.extras())
                .sum();
        int actual = runs <= 5 ? 0 : runs <= 10 ? 1 : 2;
        for (Prediction p : predictions.findByCycleAndInningsAndOverNo(
                last.cycle(), last.innings(), last.over())) {
            int gap = Math.abs(BUCKETS.indexOf(p.bucket) - actual);
            p.points = gap == 0 ? 10 : gap == 1 ? 3 : 0;
            predictions.save(p);
        }
    }

    @GetMapping("/leaderboard")
    public List<Map<String, Object>> leaderboard() {
        return predictions.findAll().stream()
                .filter(p -> p.points != null)
                .collect(Collectors.groupingBy(p -> p.userId))
                .values().stream()
                .map(list -> Map.<String, Object>of(
                        "name",list.get(0).userName,
                        "points", list.stream().mapToInt(p -> p.points).sum()))
                .sorted(Comparator.comparing((Map<String, Object> m) -> (Integer) m.get("points")).reversed())
                .toList();
    }
}
