package com.retromediaplayer.deck;

final class Needle {
    private static final double OMEGA = 13.5;
    private static final double DAMPING = 0.80;
    private static final double DECAY = DAMPING * OMEGA;
    private static final double FREQUENCY = OMEGA * Math.sqrt(1 - DAMPING * DAMPING);
    private static final double REFERENCE = Math.pow(10, -14.0 / 20);
    double position;
    double velocity;

    static double scale(double vu) {
        return fraction(Math.pow(10, vu / 20));
    }

    private static double fraction(double amplitude) {
        return Math.max(0, Math.min(1, (amplitude - 0.1) / (Math.pow(10, 3.0 / 20) - 0.1)));
    }

    void update(double rectified, double dt) {
        double target = fraction(rectified * Math.PI / (2 * Math.sqrt(2) * REFERENCE));
        double displacement = position - target;
        double sineTerm = (velocity + DECAY * displacement) / FREQUENCY;
        double sine = Math.sin(FREQUENCY * dt);
        double cosine = Math.cos(FREQUENCY * dt);
        double attenuation = Math.exp(-DECAY * dt);
        double oscillation = displacement * cosine + sineTerm * sine;
        position = target + attenuation * oscillation;
        velocity = attenuation * (FREQUENCY * (sineTerm * cosine - displacement * sine)
            - DECAY * oscillation);
        if (position < 0 || position > 1.02) {
            position = Math.max(0, Math.min(1.02, position));
            velocity = 0;
        }
    }
}
