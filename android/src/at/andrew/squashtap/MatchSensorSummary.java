package at.andrew.squashtap;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collections;
import java.util.List;

/** Local-only summaries of actual sensor readings. No inferred intensity or fill across gaps. */
final class MatchSensorSummary {
    static final long BUCKET_MS=15_000L, MAX_MS=6*60*60*1000L;
    static final long CHART_MS=30_000L;
    static final double ESTIMATED_METERS_PER_STEP=0.70;
    private static final int CHART_CAP=(int)(MAX_MS/CHART_MS);
    static final class ChartPoint {
        final long millis;
        final int segment;
        final Integer bpm;
        final Long steps;
        final Double calories;
        final Long pulseMillis,stepsMillis,energyMillis;
        final int stepsSource; // 0 legacy ambiguous; 1 cumulative; 2 interval-only accumulated
        ChartPoint(long millis,int segment,Integer bpm,Long steps,Double calories,
                Long pulseMillis,Long stepsMillis,Long energyMillis){
            this(millis,segment,bpm,steps,calories,pulseMillis,stepsMillis,energyMillis,0);
        }
        ChartPoint(long millis,int segment,Integer bpm,Long steps,Double calories,Long pulseMillis,Long stepsMillis,Long energyMillis,int stepsSource){
            this.millis=millis;this.segment=segment;this.bpm=bpm;this.steps=steps;this.calories=calories;
            this.pulseMillis=pulseMillis;this.stepsMillis=stepsMillis;this.energyMillis=energyMillis;this.stepsSource=stepsSource;
        }
        Long capturedAt(int metric){
            if(metric==0)return pulseMillis;
            if(metric==3)return energyMillis;
            return stepsMillis;
        }
    }
    static final double CALORIES_NOT_REQUESTED=-2, CALORIES_UNAVAILABLE=-1;
    static final class Reading {
        final long start;
        private long last=-1, stepTime=-1;
        private int count=0, peak=0, minimum=401, current=0;
        private double sum=0;
        private long steps=-1, deltaSteps=-1, deltaEnd=-1, calorieTime=-1;
        private double calories=CALORIES_NOT_REQUESTED;
        private boolean calorieReset;
        private final BitSet observed=new BitSet();
        private final ChartPoint[] chart;
        Reading(long start){this(start,true);}
        Reading(long start,boolean withChart){this.start=start;chart=withChart?new ChartPoint[CHART_CAP]:null;}
        private void record(long time,int segment,Integer bpm,Long steps,Double calories){record(time,segment,bpm,steps,calories,0);}
        private void record(long time,int segment,Integer bpm,Long steps,Double calories,int source){
            if(chart==null)return;
            long elapsed=time-start;
            int slot=(int)(elapsed/CHART_MS);
            ChartPoint prior=chart[slot];
            if(prior!=null&&prior.segment>segment)return;
            boolean same=prior!=null&&prior.segment==segment;
            // Prefer a cumulative source in this bucket; interval totals cannot retimestamp it.
            if(source==2&&same&&prior.stepsSource==1){steps=null;source=0;}
            chart[slot]=new ChartPoint(same?Math.max(elapsed,prior.millis):elapsed,segment,
                bpm!=null||!same?bpm:prior.bpm,steps!=null||!same?steps:prior.steps,calories!=null||!same?calories:prior.calories,
                bpm!=null?Long.valueOf(elapsed):same?prior.pulseMillis:null,
                steps!=null?Long.valueOf(elapsed):same?prior.stepsMillis:null,
                calories!=null?Long.valueOf(elapsed):same?prior.energyMillis:null,
                steps!=null?source:same?prior.stepsSource:0);
        }
        void pulse(long time,double bpm,long until){pulse(time,bpm,until,0);}
        void pulse(long time,double bpm,long until,int segment){
            if(time<start||time<=last||time>until||time-start>=MAX_MS||!Double.isFinite(bpm)||bpm<=0||bpm>400)return;
            last=time;count++;sum+=bpm;current=(int)Math.round(bpm);peak=Math.max(peak,current);minimum=Math.min(minimum,current);
            observed.set((int)((time-start)/BUCKET_MS));
            record(time,segment,current,null,null);
        }
        void steps(long time,long value,long until){steps(time,value,until,0);}
        void steps(long time,long value,long until,int segment){
            if(time>=start&&time<=until&&time-start<MAX_MS&&time>=stepTime&&value>=0&&value<=100_000&&value>=steps){
                stepTime=time;steps=value;record(time,segment,null,value,null,1);
            }
        }
        void stepDelta(long from,long time,long value,long until,int segment){
            // Interval deltas are not totals. Reject duplicate/overlapping intervals as well as rollover.
            if(from<start||time<=from||from<deltaEnd||time>until||time-start>=MAX_MS||value<0||value>100_000)return;
            long total=Math.max(0,deltaSteps)+value;
            if(total>100_000)return;
            deltaEnd=time;deltaSteps=total;
            if(steps<0)record(time,segment,null,deltaSteps,null,2);
        }
        void expectCalories(){calories=CALORIES_UNAVAILABLE;}
        void calories(long time,double value,long until){calories(time,value,until,0);}
        void calories(long time,double value,long until,int segment){
            if(calories==CALORIES_NOT_REQUESTED||calorieReset||time<start||time>until||time-start>=MAX_MS
                    ||time<=calorieTime||!Double.isFinite(value)||value<0)return;
            calorieTime=time;
            if(calories>=0&&value<calories){calories=CALORIES_UNAVAILABLE;calorieReset=true;return;}
            calories=value;record(time,segment,null,null,value);
        }
        // The same exercise may supply cumulative and interval views of the same steps. Never add them together.
        long steps(){return Math.max(steps,deltaSteps);}
        boolean hasPulse(){return count>0;}
        int current(long now){return current(now,start);}
        int current(long now,long since){return last>=since&&now>=last&&now-last<=BUCKET_MS?current:0;}
        long currentTime(){return last;}
        MatchSensorSummary summarize(long end){return summarize(end,end-start);}
        MatchSensorSummary summarize(long end,long activeMillis){
            long duration=Math.max(0,Math.min(end-start,MAX_MS));
            long covered=Math.max(0,Math.min(activeMillis,duration));
            int buckets=Math.max(1,(int)(covered/BUCKET_MS)+(covered%BUCKET_MS==0?0:1));
            buckets=Math.max(buckets,covered==duration?observed.length():observed.cardinality());
            List<ChartPoint> points=new ArrayList<>();
            if(chart!=null)for(ChartPoint p:chart)if(p!=null&&p.millis<=duration)
                points.add(calorieReset?new ChartPoint(p.millis,p.segment,p.bpm,p.steps,null,p.pulseMillis,p.stepsMillis,null,p.stepsSource):p);
            return new MatchSensorSummary(count,count==0?0:(int)Math.round(sum/count),peak,count==0?0:minimum,
                steps(),observed.cardinality(),buckets,duration,calories,points);
        }
    }
    final int samples,average,peak,minimum,buckets, totalBuckets;
    final long steps,millis;
    final double calories;
    private final List<ChartPoint> series;
    MatchSensorSummary(int samples,int average,int peak,int minimum,long steps,int buckets,int totalBuckets,long millis,double calories){
        this(samples,average,peak,minimum,steps,buckets,totalBuckets,millis,calories,Collections.emptyList());
    }
    private MatchSensorSummary(int samples,int average,int peak,int minimum,long steps,int buckets,int totalBuckets,long millis,double calories,List<ChartPoint> series){
        this.samples=samples;this.average=average;this.peak=peak;this.minimum=minimum;this.steps=steps;this.buckets=buckets;this.totalBuckets=totalBuckets;this.millis=millis;this.calories=calories;
        this.series=Collections.unmodifiableList(series);
    }
    List<ChartPoint> chart(){return series;}
    static double estimatedMeters(long steps){return steps<0?-1:steps*ESTIMATED_METERS_PER_STEP;}
    double distanceMeters(){return estimatedMeters(steps);}
    boolean reliable(){return samples>=5&&buckets>=3&&2*buckets>=totalBuckets;}
    String encode(){
        StringBuilder text=new StringBuilder(samples+":"+average+":"+peak+":"+minimum+":"+steps+":"+buckets+":"+totalBuckets+":"+millis+(calories==CALORIES_NOT_REQUESTED?"":":"+calories));
        for(ChartPoint point:series){text.append('@').append(point.millis).append(',').append(point.segment).append(',')
            .append(point.bpm==null?"":point.bpm.toString()).append(',').append(point.steps==null?"":point.steps.toString()).append(',')
            .append(point.calories==null?"":point.calories.toString());
            if(point.pulseMillis!=null||point.stepsMillis!=null||point.energyMillis!=null)
                text.append(',').append(point.pulseMillis==null?"":point.pulseMillis.toString())
                    .append(',').append(point.stepsMillis==null?"":point.stepsMillis.toString())
                    .append(',').append(point.energyMillis==null?"":point.energyMillis.toString())
                    .append(point.stepsSource==0?"":","+point.stepsSource);
        }
        return text.toString();
    }
    static int[] range(List<Integer> values){
        if(values.size()<5)return null;
        Collections.sort(values);
        int last=values.size()-1;
        return new int[]{values.get((int)Math.floor(last*.20)),values.get((int)Math.ceil(last*.80)),values.size()};
    }
    private static Long parseStamp(String text,long pointTime,boolean hasValue){
        if(text.isEmpty())return null;
        long ms=Long.parseLong(text);
        if(!hasValue||ms<0||ms>pointTime||ms/CHART_MS!=pointTime/CHART_MS)
            throw new NumberFormatException("Timestamp outside metric bucket");
        return ms;
    }
    boolean hasVerifiedStepCaptureTimes(){
        for(ChartPoint point:series)if(point.stepsSource==1&&point.stepsMillis!=null)return true;
        return false;
    }
    boolean hasCaptureTimes(int metric){
        for(ChartPoint point:series)if(point.capturedAt(metric)!=null)return true;
        return false;
    }
    static MatchSensorSummary parse(String csv){
        if(csv==null||csv.length()>80_000)return null;
        try{
            String[] lines=csv.split("@",-1);
            if(lines.length>CHART_CAP+1||lines[0].length()>120)return null;
            String[] p=lines[0].split(":",-1);
            if(p.length!=8&&p.length!=9)return null;
            double calories=p.length==8?CALORIES_NOT_REQUESTED:CALORIES_UNAVAILABLE;
            if(p.length==9){
                try{double value=Double.parseDouble(p[8]);if(Double.isFinite(value)&&value>=0)calories=value;}
                catch(NumberFormatException ignored){}
            }
            List<ChartPoint> points=new ArrayList<>();
            long millis=Long.parseLong(p[7]);
            long prior=-CHART_MS;
            int segment=0;
            for(int i=1;i<lines.length;i++){
                String[] row=lines[i].split(",",-1);
                if(row.length!=5&&row.length!=8&&row.length!=9)return null;
                long pointTime=Long.parseLong(row[0]);int nextSegment=Integer.parseInt(row[1]);
                Integer bpm=row[2].isEmpty()?null:Integer.valueOf(row[2]);
                Long steps=row[3].isEmpty()?null:Long.valueOf(row[3]);
                Double energy=row[4].isEmpty()?null:Double.valueOf(row[4]);
                if(pointTime<0||pointTime>millis||pointTime>=MAX_MS||pointTime/CHART_MS<=Math.floorDiv(prior,CHART_MS)
                    ||nextSegment<segment||nextSegment>512||bpm!=null&&(bpm<=0||bpm>400)||steps!=null&&(steps<0||steps>100_000)
                    ||energy!=null&&(!Double.isFinite(energy)||energy<0))return null;
                prior=pointTime;segment=nextSegment;
                Long pulseTime=null,stepTime=null,energyTime=null;
                if(row.length>=8){
                    pulseTime=parseStamp(row[5],pointTime,bpm!=null);
                    stepTime=parseStamp(row[6],pointTime,steps!=null);
                    energyTime=parseStamp(row[7],pointTime,energy!=null);
                }
                int source=row.length==9?Integer.parseInt(row[8]):0;
                if(source<0||source>2||source!=0&&stepTime==null)return null;
                points.add(new ChartPoint(pointTime,segment,bpm,steps,energy,pulseTime,stepTime,energyTime,source));
            }
            MatchSensorSummary result=new MatchSensorSummary(Integer.parseInt(p[0]),Integer.parseInt(p[1]),Integer.parseInt(p[2]),Integer.parseInt(p[3]),Long.parseLong(p[4]),Integer.parseInt(p[5]),Integer.parseInt(p[6]),millis,calories,points);
            if(result.samples<0||result.buckets<0||result.buckets>result.samples||result.totalBuckets<1||result.buckets>result.totalBuckets||result.steps<-1||
                result.minimum<0||result.minimum>result.average||result.peak<result.average||result.peak>400||result.millis<0||result.millis>MAX_MS)return null;
            return result;
        }catch(NumberFormatException e){return null;}
    }
}
