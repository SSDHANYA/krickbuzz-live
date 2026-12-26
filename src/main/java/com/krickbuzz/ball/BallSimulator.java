package com.krickbuzz.ball;

import java.util.List;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
public class BallSimulator {

    private final List<Ball> balls = new CopyOnWriteArrayList<>();
    private final Random random = new Random();
    private final ApplicationEventPublisher events;

    public BallSimulator(ApplicationEventPublisher events) {
        this.events = events;
    }

    private long seq = 0;            // never resets while the app runs
    private int cycle = 1;
    private int innings = 1;
    private int legalBalls = 0;
    private int wickets = 0;
    private int striker = 1;
    private int nonStriker = 2;

    @Scheduled(fixedRate = 2500)
    public synchronized void bowl() {
        int over = legalBalls / 6 + 1;
        int ballNo = legalBalls % 6 + 1;
        String batting = innings == 1 ? "Chennai" : "Mumbai";
        String bowling = innings == 1 ? "Mumbai" : "Chennai";
        String batter = batting + " Batter " + striker;
        String bowler = bowling + " Bowler " + ((over - 1) % 5 + 1);

        int runs = 0;
        int extras = 0;
        String extraType = null;
        boolean legal = true;
        boolean wicket = false;

        int roll = random.nextInt(100);
        if (roll < 4) {
            extras = 1;
            extraType = "wide";
            legal = false;
        } else if (roll < 6) {
            extras = 1;
            extraType = "noball";
            legal = false;
        } else if (roll < 11) {
            wicket = true;
        } else {
            int[] outcomes = {0, 0, 0, 1, 1, 1, 1, 2, 4, 6};
            runs = outcomes[random.nextInt(outcomes.length)];
        }

        balls.add(new Ball("ball", ++seq, cycle, innings, over, ballNo,
                batter, bowler, runs, extras, extraType, legal, wicket));
        events.publishEvent(balls.get(balls.size() - 1));   // tell the WebSocket

        if (legal) legalBalls++;
        if (wicket) {
            wickets++;
            striker = wickets + 2;               // next batter comes in
        }
        if (runs % 2 == 1) swapStrike();
        if (legal && legalBalls % 6 == 0) swapStrike();   // end of over

        if (wickets == 10 || legalBalls == 120) endInnings();
    }

    private void swapStrike() {
        int temp = striker;
        striker = nonStriker;
        nonStriker = temp;
    }

    private void endInnings() {
        legalBalls = 0;
        wickets = 0;
        striker = 1;
        nonStriker = 2;
        if (innings == 1) {
            innings = 2;
        } else {
            innings = 1;
            cycle++;                 // demo match loops forever
        }
    }

    public List<Ball> since(long after) {
        return balls.stream().filter(b -> b.seq() > after).toList();
    }

    // {cycle, innings, over} of the next over that has not started
    public synchronized int[] nextOver() {
        int over = legalBalls / 6 + 1;
        int current = over;
        boolean started = balls.stream().anyMatch(b ->
                b.cycle() == cycle && b.innings() == innings && b.over() == current);
        return new int[]{cycle, innings, started ? over + 1 : over};
    }
}