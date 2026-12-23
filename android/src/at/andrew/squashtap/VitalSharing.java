package at.andrew.squashtap;

import java.util.List;
import java.util.function.Function;
import org.json.JSONException;
import org.json.JSONObject;

/** Explicit wire allowlists; raw samples and personal baselines never leave the watch. */
final class VitalSharing {
    static final long LIVE_MAX_AGE_MS = 15_000L;
    static final int MAX_REPORTS = 40;

    private VitalSharing() {}

    static JSONObject journal(List<MatchResult> selected, Function<String,MatchSensorPilot.Report> reports,
            Function<MatchResult,PilotVitalProfile> profiles) throws JSONException {
        return journal(selected,reports,profiles,false);
    }

    static JSONObject journal(List<MatchResult> selected, Function<String,MatchSensorPilot.Report> reports,
            Function<MatchResult,PilotVitalProfile> profiles, boolean charts) throws JSONException {
        JSONObject out = new JSONObject();
        int chartCount=0, chartBudget=VitalChartSharing.MAX_JOURNAL_CHART_BYTES;
        for (MatchResult match : selected) {
            if (out.length() >= MAX_REPORTS) break;
            MatchSensorPilot.Report report = reports.apply(match.id);
            if (!hasCompleteJournalReport(report)) continue;
            MatchSensorSummary totals = report.totals;
            JSONObject summary = new JSONObject();
            if (totals.samples > 0) {
                summary.put("avgBpm", totals.average).put("minBpm", totals.minimum).put("maxBpm", totals.peak);
            }
            if (totals.steps >= 0) summary.put("steps", totals.steps);
            if (Double.isFinite(totals.calories) && totals.calories >= 0) summary.put("kcal", totals.calories);
            String intensity = level(profiles.apply(match).rate(totals));
            if (!intensity.isEmpty()) summary.put("intensity", intensity);
            if(charts){
                java.util.SortedMap<Integer,Long> ends=new java.util.TreeMap<>();
                for(java.util.Map.Entry<Integer,Long> end:report.setEnds.entrySet())
                    if(end.getKey()<match.gameCount()&&match.setComplete(end.getKey()))ends.put(end.getKey(),end.getValue());
                JSONObject timeline=VitalChartSharing.aggregate(totals,ends,true);
                if(timeline!=null){
                    int bytes=timeline.toString().length()+20;
                    if(chartCount<VitalChartSharing.MAX_JOURNAL_CHARTS&&bytes<=chartBudget){
                        summary.put("timeline",timeline);chartCount++;chartBudget-=bytes;
                    }else summary.put("timelineOmitted",true);
                }else summary.put("timelineUnavailable",true);
            }
            if (summary.length() > 0) out.put(match.id, summary);
        }
        return out;
    }

    static boolean hasCompleteJournalReport(MatchSensorPilot.Report report) {
        return report != null && report.finished &&
            (report.totals.samples > 0 || report.totals.steps >= 0 || report.totals.calories >= 0);
    }

    static JSONObject journalFields(JSONObject candidate) throws JSONException {
        JSONObject out = new JSONObject();
        if (candidate == null) return out;
        for (String key : new String[]{"avgBpm","minBpm","maxBpm","steps","kcal"}) {
            Object value = candidate.opt(key);
            if (!(value instanceof Number)) continue;
            double n = ((Number) value).doubleValue();
            double min = key.endsWith("Bpm") ? 1 : 0;
            double max = key.endsWith("Bpm") ? 400 : 100_000;
            if (Double.isFinite(n) && n >= min && n <= max && ("kcal".equals(key) || n == Math.rint(n)))
                out.put(key,value);
        }
        JSONObject timeline=VitalChartSharing.sanitize(candidate.optJSONObject("timeline"));
        if(timeline!=null)out.put("timeline",timeline);
        else if(Boolean.TRUE.equals(candidate.opt("timelineOmitted")))out.put("timelineOmitted",true);
        else if(Boolean.TRUE.equals(candidate.opt("timelineUnavailable")))out.put("timelineUnavailable",true);
        Object label = candidate.opt("intensity");
        if ("below".equals(label) || "typical".equals(label) || "above".equals(label)) out.put("intensity",label);
        return out;
    }

    static String level(PilotVitalProfile.Level intensity) {
        switch (intensity) {
            case LOWER: return "below";
            case TYPICAL: return "typical";
            case HIGHER: return "above";
            default: return "";
        }
    }

    static JSONObject freshLiveIntensity(JSONObject signal, long now) throws JSONException {
        if (signal == null) return null;
        String level = signal.optString("level");
        Object stamp = signal.opt("sampledAtMs");
        if (!(stamp instanceof Number) || !("below".equals(level) || "typical".equals(level) || "above".equals(level))) return null;
        double exact = ((Number) stamp).doubleValue();
        long sampledAtMs = ((Number) stamp).longValue();
        if (sampledAtMs <= 0 || exact != sampledAtMs || sampledAtMs > now || now-sampledAtMs >= LIVE_MAX_AGE_MS) return null;
        return new JSONObject().put("level", level).put("sampledAtMs", sampledAtMs);
    }
}
