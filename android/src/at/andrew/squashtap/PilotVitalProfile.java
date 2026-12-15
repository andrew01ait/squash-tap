package at.andrew.squashtap;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Personal, descriptive reference values. No medical thresholds or missing-data imputation. */
final class PilotVitalProfile {
    static final int WINDOW = 10, MIN_FOR_RATING = 5;
    static final long MAX_INTERVAL_MS = 60_000L;
    static final class Distribution {
        private final List<Double> values = new ArrayList<>();
        void add(double value) { if (Double.isFinite(value) && value >= 0) values.add(value); }
        int count() { return values.size(); }
        double mean() { return values.stream().mapToDouble(Double::doubleValue).average().orElse(Double.NaN); }
        double median() {
            if (values.isEmpty()) return Double.NaN;
            Collections.sort(values);
            int i = values.size()/2;
            return values.size()%2 == 0 ? (values.get(i-1)+values.get(i))/2 : values.get(i);
        }
        double quantile(double q) {
            if (values.isEmpty()) return Double.NaN;
            Collections.sort(values);
            double i = (values.size()-1)*q;
            int lo = (int)i, hi = (int)Math.ceil(i);
            return values.get(lo)+(values.get(hi)-values.get(lo))*(i-lo);
        }
    }

    final Distribution heart = new Distribution(), energyRate = new Distribution(), steps = new Distribution();
    int matches;
    void add(MatchSensorSummary value) {
        if (matches >= WINDOW) return;
        matches++; // A missing report occupies its real place in the ten-match window.
        if (value == null) return;
        if (value.reliable()) heart.add(value.average);
        if (value.steps >= 0) steps.add(value.steps);
        energyRate.add(energyRate(value));
    }
    static double energyRate(MatchSensorSummary value) {
        if (value.calories < 0) return Double.NaN;
        long duration = 0;
        double energy = 0;
        MatchSensorSummary.ChartPoint prior = null;
        for (MatchSensorSummary.ChartPoint point : value.chart()) {
            if (point.calories == null || point.energyMillis == null) continue;
            if (prior != null && point.segment == prior.segment) {
                long dt = point.energyMillis-prior.energyMillis;
                double dkcal = point.calories-prior.calories;
                if (dt > 0 && dt <= MAX_INTERVAL_MS && dkcal >= 0) {
                    duration += dt;
                    energy += dkcal;
                }
            }
            prior = point;
        }
        return duration >= 60_000L ? energy*60_000/duration : Double.NaN;
    }
    enum Level { LOWER, TYPICAL, HIGHER, INSUFFICIENT }
    Level rate(MatchSensorSummary value) {
        if (value == null || !value.reliable()) return Level.INSUFFICIENT;
        return rateBpm(value.average);
    }
    Level rateBpm(int bpm) {
        if (bpm <= 0 || heart.count() < MIN_FOR_RATING) return Level.INSUFFICIENT;
        // A 3 bpm floor avoids labeling normal variation when the personal range is very narrow.
        double low = Math.min(heart.quantile(.2),heart.median()-3);
        double high = Math.max(heart.quantile(.8),heart.median()+3);
        return bpm < low ? Level.LOWER : bpm > high ? Level.HIGHER : Level.TYPICAL;
    }
}
