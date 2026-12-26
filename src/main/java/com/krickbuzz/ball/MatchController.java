package com.krickbuzz.ball;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class MatchController {

    private final BallSimulator simulator;

    public MatchController(BallSimulator simulator) {
        this.simulator = simulator;
    }

    @GetMapping("/api/matches")
    public List<Map<String, String>> matches() {
        return List.of(Map.of("id", "demo", "teamA", "Chennai", "teamB", "Mumbai"));
    }

    @GetMapping("/api/matches/{id}/balls")
    public Map<String, List<Ball>> balls(
            @PathVariable("id") String id,
            @RequestParam(name = "since", defaultValue = "0") long since) {
        if (!id.equals("demo")) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return Map.of("balls", simulator.since(since));
    }
}