package at.andrew.squashtap;

import java.util.ArrayList;
import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.*;

public class MatchSensorSummaryTest {
    @Test public void actualSamplesAreDedupedAndNotExtrapolated(){
        MatchSensorSummary.Reading r=new MatchSensorSummary.Reading(1000);
        r.pulse(1500,100,60_000);r.pulse(1500,180,60_000);
        r.pulse(2000,110,60_000);r.pulse(17_000,120,60_000);r.pulse(32_000,130,60_000);
        r.pulse(33_000,140,60_000);r.pulse(61_000,300,60_000);r.pulse(34_000,Double.NaN,60_000);
        MatchSensorSummary s=r.summarize(60_000);
        assertEquals(5,s.samples);assertEquals(120,s.average);assertEquals(140,s.peak);assertEquals(100,s.minimum);
        assertEquals(3,s.buckets);assertEquals(4,s.totalBuckets);assertTrue(s.reliable());
        assertEquals(140,r.current(34_000));assertEquals(0,r.current(60_000));
        assertEquals(s.encode(),MatchSensorSummary.parse(s.encode()).encode());
    }
    @Test public void distinguishesMissingAndReportedZeroSteps(){
        MatchSensorSummary.Reading r=new MatchSensorSummary.Reading(1000);
        assertEquals(-1,r.summarize(2000).steps);
        r.steps(1800,0,2000);r.steps(2001,6,2000);
        assertEquals(0,r.summarize(2000).steps);
        assertFalse(r.summarize(2000).reliable());
        assertNull(MatchSensorSummary.parse("2:120:100:100:0:1:4:59000"));
    }
    @Test public void comparableRangeRequiresEnoughExistingSessions(){
        assertNull(MatchSensorSummary.range(new ArrayList<>(Arrays.asList(120,130,140,150))));
        assertArrayEquals(new int[]{125,145,11},MatchSensorSummary.range(new ArrayList<>(Arrays.asList(140,120,121,125,130,131,132,142,145,150,155))));
        // The nearest ranks are deterministic; no interpolation from imagined sessions.
    }
    @Test public void calorieEstimateIsOptedInAndMissingIsNotZero(){
        MatchSensorSummary.Reading r=new MatchSensorSummary.Reading(1000);
        r.calories(1100,15,2000);
        assertEquals(-2,r.summarize(2000).calories,0);
        r.expectCalories();assertEquals(-1,r.summarize(2000).calories,0);
        r.calories(1100,0,2000);assertEquals(0,r.summarize(2000).calories,0);
        assertEquals(0,MatchSensorSummary.parse(r.summarize(2000).encode()).calories,0);
        assertEquals(-2,MatchSensorSummary.parse("2:100:100:100:8:1:4:59000").calories,0);
        assertEquals(-1,MatchSensorSummary.parse("2:100:100:100:8:1:4:59000:Infinity").calories,0);
    }
    @Test public void cumulativeCaloriesAreNeverSummedOrInterpolatedAndResetInvalidatesWindow(){
        MatchSensorSummary.Reading r=new MatchSensorSummary.Reading(1000);r.expectCalories();
        r.calories(999,19,1700);r.calories(1800,40,1700);r.calories(1300,Double.NaN,1700);
        r.calories(1300,40,1700);r.calories(1300,80,1700);r.calories(1200,10,1700);
        r.calories(1400,50.4,1700);r.calories(1450,-10,1700);
        assertEquals(50.4,r.summarize(1700).calories,0.0001);
        r.calories(1500,2,1700);r.calories(1600,66,1700);
        assertEquals(-1,r.summarize(1700).calories,0);
        assertEquals(-1,MatchSensorSummary.parse(r.summarize(1700).encode()).calories,0);
    }
    @Test public void intervalAndCumulativeStepsAreNeverSummedTogether(){
        MatchSensorSummary.Reading r=new MatchSensorSummary.Reading(1000);
        r.stepDelta(1000,1200,3,2000,0);
        r.stepDelta(1000,1200,3,2000,0); // repeated interval
        r.stepDelta(1150,1250,300,2000,0); // overlaps prior window
        r.stepDelta(1200,1500,5,2000,0);
        assertEquals(8,r.summarize(2000).steps);
        r.steps(1500,8,2000,0); // second view of those same steps
        assertEquals(8,r.summarize(2000).steps);
        r.steps(1700,10,2000,0);
        MatchSensorSummary summary=r.summarize(2000);
        assertEquals(10,summary.steps);
        assertEquals(7,summary.distanceMeters(),.01);
        assertEquals(Long.valueOf(10),summary.chart().get(0).steps);
        assertEquals(-1,MatchSensorSummary.estimatedMeters(-1),0);
    }
    @Test public void chartKeepsActualReadingsAndBreakSegmentsWithoutFillingGaps(){
        MatchSensorSummary.Reading r=new MatchSensorSummary.Reading(1000);
        r.expectCalories();
        r.pulse(1500,120,190000,0);
        r.steps(2000,10,190000,0);
        r.pulse(130000,140,190000,1);
        r.calories(145000,12.5,190000,1);
        MatchSensorSummary summary=r.summarize(190000,30000);
        assertEquals(2,summary.chart().size());
        assertEquals(2,summary.totalBuckets);
        assertEquals(Integer.valueOf(120),summary.chart().get(0).bpm);
        assertEquals(Long.valueOf(10),summary.chart().get(0).steps);
        assertNull(summary.chart().get(0).calories);
        assertEquals(1,summary.chart().get(1).segment);
        assertNull(summary.chart().get(1).steps);
        assertEquals(12.5,summary.chart().get(1).calories,0);
        MatchSensorSummary parsed=MatchSensorSummary.parse(summary.encode());
        assertEquals(summary.encode(),parsed.encode());
        assertTrue(MatchSensorSummary.parse("2:120:140:110:0:1:4:59000").chart().isEmpty());
        assertNull(MatchSensorSummary.parse("1:100:100:100:0:1:1:59000@60000,0,100,,"));
    }
    @Test public void timelineIsBoundedToThirtySecondBucketsAndSixHours(){
        MatchSensorSummary.Reading r=new MatchSensorSummary.Reading(1);
        long end=1+MatchSensorSummary.MAX_MS;
        for(long t=1;t<end;t+=1000)r.pulse(t,100,end);
        r.pulse(end,300,end);
        MatchSensorSummary summary=r.summarize(end);
        assertEquals(21600,summary.samples);
        assertEquals(100,summary.peak);
        assertEquals(720,summary.chart().size());
        assertEquals(summary.encode(),MatchSensorSummary.parse(summary.encode()).encode());
    }
    @Test public void laterPulseInTheSameBucketCannotInflateStepsOrMetresPerMinute(){
        for(boolean unrelatedPulse:new boolean[]{false,true}){
            MatchSensorSummary.Reading recording=new MatchSensorSummary.Reading(0);
            recording.steps(1000,100,60_000,0);
            if(unrelatedPulse)recording.pulse(29000,140,60_000,0);
            recording.steps(31000,130,60_000,0);
            MatchSensorSummary finished=MatchSensorSummary.parse(recording.summarize(60_000).encode());
            MatchSensorSummary.ChartPoint a=finished.chart().get(0),b=finished.chart().get(1);
            assertEquals(Long.valueOf(1000),a.stepsMillis);assertEquals(Long.valueOf(31000),b.stepsMillis);
            double minutes=(b.stepsMillis-a.stepsMillis)/60000.0;
            assertEquals(60,(b.steps-a.steps)/minutes,0.0001);
            assertEquals(42,MatchSensorSummary.estimatedMeters(b.steps-a.steps)/minutes,0.0001);
        }
    }
    @Test public void legacyBucketsRetainTotalsButDoNotClaimExactRateTimestamps(){
        MatchSensorSummary old=MatchSensorSummary.parse("1:140:140:140:130:1:4:60000@29000,0,140,100,@31000,0,,130,");
        assertNotNull(old);assertEquals(130,old.steps);assertEquals(2,old.chart().size());
        assertFalse(old.hasCaptureTimes(1));
        assertNull(MatchSensorSummary.parse("1:140:140:140:130:1:4:60000@31000,0,,130,,,29000,"));
    }
}
