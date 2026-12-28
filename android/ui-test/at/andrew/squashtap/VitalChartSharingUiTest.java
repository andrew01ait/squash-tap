package at.andrew.squashtap;
import android.app.Application;
import org.json.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;
import java.util.*;

@RunWith(RobolectricTestRunner.class) @Config(sdk=34,application=Application.class)
public class VitalChartSharingUiTest {
 @Test public void actualCumulativeTimestampNeverReplacedByIntervalTotal()throws Exception{
    long start=100_000, end=start+120_000;
    MatchSensorSummary.Reading r=new MatchSensorSummary.Reading(start);
    r.steps(start+5_000,10,end,0);
    r.stepDelta(start+6_000,start+29_000,8,end,0);
    r.steps(start+35_000,20,end,0);
    r.pulse(start+10_000,130,end,0);
    r.pulse(start+80_000,160,end,1);
    MatchSensorSummary m=MatchSensorSummary.parse(r.summarize(end).encode());
    JSONObject chart=VitalChartSharing.aggregate(m,new TreeMap<>(),true);
    assertNotNull(chart);
    JSONArray first=chart.getJSONArray("rows").getJSONArray(0);
    assertEquals(20,first.getInt(2));
    assertEquals(130,first.getInt(1));
    JSONObject onlyNew=VitalChartSharing.aggregate(m,new TreeMap<>(),true,60_000);
    assertEquals(1,onlyNew.getJSONArray("rows").length());
    JSONArray minute=onlyNew.getJSONArray("rows").getJSONArray(0);
    assertEquals(1,minute.getInt(0));assertEquals(160,minute.getInt(1));assertTrue(minute.isNull(2));
 }
 @Test public void oldAmbiguousStepSamplesCannotBecomeNumericRates()throws Exception{
    MatchSensorSummary m=MatchSensorSummary.parse("2:145:160:130:20:2:8:120000@10000,0,130,10,,10000,5000,@35000,0,,20,,,35000,@80000,1,160,,,80000,,");
    assertNotNull(m);
    JSONObject chart=VitalChartSharing.aggregate(m,new TreeMap<>(),true);
    assertNotNull(chart);
    for(int i=0;i<chart.getJSONArray("rows").length();i++)assertTrue(chart.getJSONArray("rows").getJSONArray(i).isNull(2));
 }
 @Test public void boundedAllowlistRejectsDuplicateAndOutOfRange()throws Exception{
    JSONObject chart=new JSONObject().put("schema",1).put("minutes",1)
      .put("rows",new JSONArray().put(new JSONArray().put(0).put(125).put(20).put(3.2)))
      .put("ends",new JSONArray()).put("rawSamples",new JSONArray().put(200));
    assertFalse(VitalChartSharing.sanitize(chart).has("rawSamples"));
    chart.put("minutes",361);assertNull(VitalChartSharing.sanitize(chart));
    chart.put("minutes",1);chart.getJSONArray("rows").getJSONArray(0).put(2,1001);assertNull(VitalChartSharing.sanitize(chart));
 }
}
