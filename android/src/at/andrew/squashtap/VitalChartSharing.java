package at.andrew.squashtap;

import java.util.Map;
import java.util.SortedMap;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;

/** Explicit wire format: only relative minute summaries, never captured sample timestamps,
 * raw counters, personal references, or measurement/session identifiers. */
final class VitalChartSharing {
    static final int MAX_MINUTES = 360;
    static final int MAX_JOURNAL_CHARTS = 12;
    static final int MAX_JOURNAL_CHART_BYTES = 96 * 1024;
    static final long MINUTE = 60_000L;
    static final long MAX_LIVE_AGE = 3 * MINUTE;
    private static final double MAX_STEPS_RATE = 1000, MAX_ENERGY_RATE = 1000;
    private VitalChartSharing() {}

    static long latestCapture(MatchSensorSummary summary) {
        long latest=-1;
        if(summary!=null)for(MatchSensorSummary.ChartPoint p:summary.chart())
            for(int metric:new int[]{0,1,3}){
                Long t=p.capturedAt(metric);if(t!=null&&(metric!=1||p.stepsSource==1))latest=Math.max(latest,t);
            }
        return latest;
    }

    /** Rates use observed same-segment monotonic counter deltas, weighted by observed
     * interval duration. No interpolation across breaks, resets, or gaps. Attribute an
     * interval to its midpoint minute; no rate is inferred from a lone total. */
    static JSONObject aggregate(MatchSensorSummary summary, SortedMap<Integer,Long> ends,
            boolean finished) throws JSONException {
        return aggregate(summary,ends,finished,0);
    }
    static JSONObject aggregate(MatchSensorSummary summary, SortedMap<Integer,Long> ends,boolean finished,long fromMillis) throws JSONException {
        if(summary==null||summary.chart().isEmpty())return null;
        int minutes=(int)Math.min(MAX_MINUTES,finished?(summary.millis+MINUTE-1)/MINUTE:summary.millis/MINUTE);
        if(minutes<1)return null;
        double[][] sums=new double[3][minutes],weights=new double[3][minutes];
        long[] prevTime={-1,-1};double[] prevValue={0,0};int[] prevSegment={-1,-1};int prevStepSource=0;
        for(MatchSensorSummary.ChartPoint p:summary.chart()){
            Long heart=p.pulseMillis;
            if(heart!=null&&heart>=fromMillis&&heart<minutes*MINUTE&&p.bpm!=null&&p.bpm>=1&&p.bpm<=400){
                int minute=(int)(heart/MINUTE);sums[0][minute]+=p.bpm;weights[0][minute]++;
            }
            for(int i=0;i<2;i++){
                Long t=i==0?p.stepsMillis:p.energyMillis;
                Number v=i==0?(Number)p.steps:(Number)p.calories;
                if(t==null||v==null||t<fromMillis||i==0&&p.stepsSource!=1)continue;
                double value=v.doubleValue();long dt=t-prevTime[i];
                if(prevTime[i]>=0&&(i!=0||p.stepsSource==prevStepSource)&&p.segment==prevSegment[i]&&dt>0&&dt<=PilotVitalProfile.MAX_INTERVAL_MS&&value>=prevValue[i]){
                    long midpoint=prevTime[i]+dt/2;int minute=(int)(midpoint/MINUTE);
                    if(minute<minutes && t<=minutes*MINUTE){
                        double rate=(value-prevValue[i])*MINUTE/dt;
                        if(Double.isFinite(rate)&&rate<=(i==0?MAX_STEPS_RATE:MAX_ENERGY_RATE)){
                            sums[i+1][minute]+=value-prevValue[i];weights[i+1][minute]+=dt;
                        }
                    }
                }
                prevTime[i]=t;prevValue[i]=value;prevSegment[i]=p.segment;if(i==0)prevStepSource=p.stepsSource;
            }
        }
        JSONArray rows=new JSONArray();
        for(int m=0;m<minutes;m++){
            if(weights[0][m]==0&&weights[1][m]==0&&weights[2][m]==0)continue;
            rows.put(new JSONArray().put(m)
                .put(weights[0][m]==0?JSONObject.NULL:Math.round(sums[0][m]/weights[0][m]))
                .put(weights[1][m]==0?JSONObject.NULL:Math.round(sums[1][m]*MINUTE/weights[1][m]))
                .put(weights[2][m]==0?JSONObject.NULL:Math.round(sums[2][m]*MINUTE/weights[2][m]*10)/10.0));
        }
        if(rows.length()==0)return null;
        JSONArray markers=new JSONArray();
        if(ends!=null)for(Map.Entry<Integer,Long> marker:ends.entrySet()){
            int i=marker.getKey();long t=marker.getValue();
            if(i>=0&&i<7&&t>=fromMillis&&t>0&&t<=summary.millis&&t<=minutes*MINUTE)
                markers.put(new JSONArray().put(i).put(Math.min(minutes,(t+MINUTE/2)/MINUTE)));
        }
        return new JSONObject().put("schema",1).put("minutes",minutes).put("rows",rows).put("ends",markers);
    }

    private static boolean range(Object object,double lo,double hi,boolean whole) {
        if(!(object instanceof Number))return false;
        double n=((Number)object).doubleValue();
        return Double.isFinite(n)&&n>=lo&&n<=hi&&(!whole||n==Math.rint(n));
    }
    static JSONObject sanitize(JSONObject candidate) throws JSONException {
        if(candidate==null||!range(candidate.opt("schema"),1,1,true)||
                !range(candidate.opt("minutes"),1,MAX_MINUTES,true))return null;
        int minutes=candidate.getInt("minutes");
        JSONArray raw=candidate.optJSONArray("rows"), ends=candidate.optJSONArray("ends");
        if(raw==null||raw.length()<1||raw.length()>minutes||ends==null||ends.length()>7)return null;
        JSONArray clean=new JSONArray(),markers=new JSONArray();
        int last=-1;
        for(int index=0;index<raw.length();index++){
            JSONArray row=raw.optJSONArray(index);
            if(row==null||row.length()!=4||!range(row.opt(0),last+1,minutes-1,true))return null;
            last=row.getInt(0);boolean any=false;
            JSONArray normalized=new JSONArray().put(last);
            for(int j=1;j<=3;j++){
                Object value=row.opt(j);
                if(value==JSONObject.NULL){normalized.put(JSONObject.NULL);continue;}
                if(!range(value,j==1?1:0,j==1?400:1000,j!=3))return null;
                if(j==3&&Math.abs(((Number)value).doubleValue()*10-Math.rint(((Number)value).doubleValue()*10))>1e-6)return null;
                normalized.put(value);any=true;
            }
            if(!any)return null;
            clean.put(normalized);
        }
        last=-1;int time=0;
        for(int i=0;i<ends.length();i++){
            JSONArray row=ends.optJSONArray(i);
            if(row==null||row.length()!=2||!range(row.opt(0),last+1,6,true)||!range(row.opt(1),time,minutes,true))return null;
            last=row.getInt(0);time=row.getInt(1);
            markers.put(new JSONArray().put(last).put(time));
        }
        return new JSONObject().put("schema",1).put("minutes",minutes).put("rows",clean).put("ends",markers);
    }
    /** Public-only allowlist; freshness is tied to actual latest capture, not scoreboard traffic. */
    static JSONObject sanitizePublic(JSONObject candidate, boolean finalScore, long now) throws JSONException {
        if(candidate==null||!range(candidate.opt("observedMinute"),1,now/MINUTE,true))return null;
        long minute=candidate.getLong("observedMinute");
        if(!finalScore&&now-minute*MINUTE>=MAX_LIVE_AGE)return null;
        JSONObject timeline=sanitize(candidate.optJSONObject("timeline"));
        return timeline==null?null:new JSONObject().put("observedMinute",minute).put("timeline",timeline);
    }
}
