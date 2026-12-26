package com.krickbuzz.ball;

    public record Ball(
            String type, long seq, int cycle, int innings, int over, int ball,
            String batter, String bowler, int runs, int extras, String extraType,
            boolean legal, boolean wicket) {
    }

