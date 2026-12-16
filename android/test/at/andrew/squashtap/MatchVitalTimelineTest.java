package at.andrew.squashtap;

import java.util.SortedMap;
import java.util.TreeMap;
import org.junit.Test;
import static org.junit.Assert.*;

public class MatchVitalTimelineTest {
    private MatchSensorSummary pulse(int average,int samples){
        return new MatchSensorSummary(samples,average,average,average,-1,Math.min(samples,4),5,64_000,-2);
    }
    @Test public void onlyComparableAveragesAreRanked(){
        SortedMap<Integer,MatchSensorSummary> sets=new TreeMap<>();
        sets.put(0,pulse(150,6));sets.put(1,pulse(195,2));
        assertEquals(-1,MatchVitalTimeline.highestAverage(sets,4));
        sets.put(2,pulse(157,7));assertEquals(2,MatchVitalTimeline.highestAverage(sets,4));
        sets.put(3,pulse(157,8));assertEquals(-1,MatchVitalTimeline.highestAverage(sets,4));
    }
    @Test public void markerOffsetsRoundTripButAreNeverGuessedOrOutOfRange(){
        SortedMap<Integer,Long> actual=new TreeMap<>();actual.put(0,60200L);actual.put(2,212900L);
        assertEquals(actual,MatchVitalTimeline.parseEnds(MatchVitalTimeline.encodeEnds(actual),212900));
        for(String invalid:new String[]{null,"","ends=0:3,2:2","ends=0:3,0:4","ends=0:0","ends=7:10","ends=1:212901","ends=0:1,"}){
            assertTrue(MatchVitalTimeline.parseEnds(invalid,212900).isEmpty());
        }
    }
}
