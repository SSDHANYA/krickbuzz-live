package com.krickbuzz.ball;

import com.krickbuzz.auth.AuthController;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class MatchController {

    private final BallSimulator simulator;
    private final AuthController auth;

    public MatchController(BallSimulator simulator, AuthController auth) {
        this.simulator = simulator;
        this.auth = auth;
    }

    @GetMapping("/api/matches")
    public List<Map<String, String>> matches() {
        return List.of(Map.of("id", "demo", "teamA", "Chennai", "teamB", "Mumbai"));
    }

    @GetMapping("/api/matches/{id}/balls")
    public Map<String, List<Ball>> balls(
            @PathVariable("id") String id,
            @RequestParam(name = "since", defaultValue = "0") long since) {
        checkMatch(id);
        return Map.of("balls", simulator.since(since));
    }

    // admin only: bowls one extra ball
    @PostMapping("/api/matches/{id}/simulate")
    public Map<String, Boolean> simulate(
            @PathVariable("id") String id,
            @RequestHeader(value = "Authorization", required = false) String header) {
        if (!"admin".equals(auth.requireUser(header).role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin only");
        }
        checkMatch(id);
        simulator.bowl();
        return Map.of("ok", true);
    }

    private void checkMatch(String id) {
        if (!id.equals("demo")) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }
}