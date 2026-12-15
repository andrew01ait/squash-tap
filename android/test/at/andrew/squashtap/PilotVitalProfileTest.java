package at.andrew.squashtap;

import org.junit.Test;
import static org.junit.Assert.*;

public class PilotVitalProfileTest {
    private MatchSensorSummary pulse(int average){
        return new MatchSensorSummary(20,average,average+10,average-10,-1,10,12,180_000,-2);
    }
    @Test public void windowPreservesUnknownsAndMeanIsNotMedian(){
        PilotVitalProfile p=new PilotVitalProfile();
        p.add(null);p.add(pulse(120));p.add(pulse(122));p.add(pulse(144));
        for(int i=0;i<8;i++)p.add(null);
        p.add(pulse(180));
        assertEquals(10,p.matches);assertEquals(3,p.heart.count());
        assertEquals(122,p.heart.median(),0);assertEquals(128.666,p.heart.mean(),.001);
        assertEquals(PilotVitalProfile.Level.INSUFFICIENT,p.rate(pulse(145)));
    }
    @Test public void relativeRatingNeedsReliableHeartData(){
        PilotVitalProfile p=new PilotVitalProfile();
        for(int i=0;i<5;i++)p.add(pulse(130+i));
        assertEquals(PilotVitalProfile.Level.LOWER,p.rate(pulse(120)));
        assertEquals(PilotVitalProfile.Level.TYPICAL,p.rate(pulse(132)));
        assertEquals(PilotVitalProfile.Level.HIGHER,p.rate(pulse(150)));
        assertEquals(PilotVitalProfile.Level.INSUFFICIENT,p.rate(new MatchSensorSummary(0,0,0,0,325,0,5,75_000,20)));
    }
    @Test public void caloriesOnlyUseObservedTimeAndNeverBridgeBreaks(){
        MatchSensorSummary s=MatchSensorSummary.parse("0:0:0:0:-1:0:17:240000:20@0,0,,,0,,,0@30000,0,,,2,,,30000@60000,0,,,4,,,60000@150000,1,,,12,,,150000@180000,1,,,15,,,180000");
        assertNotNull(s);
        assertEquals(7*60_000.0/90_000,PilotVitalProfile.energyRate(s),.0001);
        assertTrue(Double.isNaN(PilotVitalProfile.energyRate(pulse(133))));
    }
}
