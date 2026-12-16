package at.andrew.squashtap;

import android.app.Application;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import java.util.Collections;
import java.util.List;
import java.util.TreeMap;
import org.json.JSONObject;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.util.ReflectionHelpers;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34,application=Application.class,qualifiers="w233dp-h233dp-round")
@LooperMode(LooperMode.Mode.PAUSED)
public class VitalSharingUiTest {
    private ActivityController<MainActivity> controller;
    private SharedPreferences prefs, vitals;
    private MatchBook book;
    private MainActivity activity;
    private LiveScoreClientUiTest.Queue tasks;

    @Before public void setup(){
        prefs=RuntimeEnvironment.getApplication().getSharedPreferences("squash",0);
        vitals=RuntimeEnvironment.getApplication().getSharedPreferences("pilot_match_sensors_v1",0);
        book=new MatchBook(new MatchState("active",3));
        book.importResult(new MatchResult("saved","2026-11-04",1,3,new int[][]{{11,4},{11,5}}));
        prefs.edit().clear().putString("match_book",book.encode()).putBoolean("asked_match_notification",true).commit();
        vitals.edit().clear().putString("saved","squash;1;true;8:123:150:105:200:4:5:75000:38.2").commit();
        controller=Robolectric.buildActivity(MainActivity.class).setup();
        activity=controller.get();
        tasks=new LiveScoreClientUiTest.Queue();
        ReflectionHelpers.setField(activity,"tasks",tasks);
    }
    @After public void close(){
        Dialog dialog=ShadowDialog.getLatestDialog();
        if(dialog!=null)dialog.dismiss();
        controller.pause().stop().destroy();
    }
    private Button find(View view,String label){
        if(view instanceof Button&&((Button)view).getText().toString().split("\n",2)[0].equals(label))return (Button)view;
        if(view instanceof ViewGroup)for(int i=0;i<((ViewGroup)view).getChildCount();i++){
            Button target=find(((ViewGroup)view).getChildAt(i),label);if(target!=null)return target;
        }
        return null;
    }
    private Button button(String label){return find(ShadowDialog.getLatestDialog().getWindow().getDecorView(),label);}
    private void click(String label){Button button=button(label);assertNotNull(label,button);button.performClick();}
    @Test public void openingJournalPromptsForOneLinkAndDefaultsToNoVitals(){
        activity.action(TouchTargets.MENU);
        click("Results (1)");click("Options");click("View results on phone");
        assertTrue(tasks.jobs.isEmpty());
        assertNotNull(button("Include vitals in this link"));
        click("Continue without vitals");
        assertEquals(1,tasks.jobs.size());
    }
    @Test public void ordinaryLiveButtonIsSeparateFromExplicitIntensitySharing()throws Exception{
        LiveScoreClientUiTest.Queue network=new LiveScoreClientUiTest.Queue();
        LiveScoreClient client=new LiveScoreClient(RuntimeEnvironment.getApplication(),
            (m,p,t,b)->new JSONObject().put("expiresAt",System.currentTimeMillis()+10000),network);
        ReflectionHelpers.setField(activity,"live",client);
        activity.showLive();
        assertNull(button("Go live with intensity"));
        vitals.edit().putBoolean("__enabled",true).commit();
        activity.showLive();assertNotNull(button("Go live with intensity"));
        click("Start live sharing");
        assertFalse(client.session().sharesIntensity);
        client.stop(true);network.runAll();
        activity.showLive();click("Go live with intensity");
        assertTrue(client.session().sharesIntensity);
        network.runAll();
        activity.showLive();click("Stop sharing intensity");
        assertFalse(client.session().sharesIntensity);
        client.stop(true);network.runAll();
    }
    @Test public void livePulseUsesCaptureTimeAndRejectsPauseStaleAndClockShift(){
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions("android.permission.BODY_SENSORS");
        MatchSensorPilot sensors=new MatchSensorPilot(RuntimeEnvironment.getApplication(),()->{});
        sensors.enabled(true);
        org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofSeconds(30));
        long elapsed=android.os.SystemClock.elapsedRealtime();
        long epoch=System.currentTimeMillis()-elapsed;
        long stamp=elapsed-7_000;
        MatchSensorSummary.Reading recording=new MatchSensorSummary.Reading(elapsed-15_000);
        recording.pulse(stamp,125,elapsed);
        ReflectionHelpers.setField(sensors,"id","active");
        ReflectionHelpers.setField(sensors,"active",true);
        ReflectionHelpers.setField(sensors,"heart",true);
        ReflectionHelpers.setField(sensors,"bootEpoch",epoch);
        ReflectionHelpers.setField(sensors,"reading",recording);
        ReflectionHelpers.callInstanceMethod(sensors,"openWindow",ReflectionHelpers.ClassParameter.from(long.class,elapsed-10_000));
        MatchSensorPilot.FreshPulse pulse=sensors.freshPulse("active");
        assertNotNull(pulse);assertEquals(125,pulse.bpm);assertEquals(epoch+stamp,pulse.sampledAtMs);
        assertNull(sensors.freshPulse("different-match"));
        ReflectionHelpers.setField(sensors,"desiredPause",true);
        assertNull(sensors.freshPulse("active"));
        ReflectionHelpers.setField(sensors,"desiredPause",false);
        ReflectionHelpers.setField(sensors,"bootEpoch",epoch-6000);
        assertNull(sensors.freshPulse("active"));
        ReflectionHelpers.setField(sensors,"bootEpoch",epoch);
        org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofSeconds(9));
        assertNull(sensors.freshPulse("active"));
    }
    @Test public void privateOptInTransfersOnlyPresentMetricsOfSelectedMatches()throws Exception{
        MatchResult selected=book.result("saved");
        List<MatchResult> results=Collections.singletonList(selected);
        MatchSensorSummary hr=new MatchSensorSummary(8,123,150,105,-1,4,5,75_000,-1);
        MatchSensorSummary steps=new MatchSensorSummary(0,0,0,0,0,0,5,75_000,-2);
        MatchSensorSummary energy=new MatchSensorSummary(0,0,0,0,-1,0,5,75_000,38.2);
        for(MatchSensorSummary reading:new MatchSensorSummary[]{hr,steps,energy}){
            MatchSensorPilot.Report report=new MatchSensorPilot.Report(reading,true,new TreeMap<>(),123456,"Europe/Vienna",new TreeMap<>());
            JSONObject supplied=VitalSharing.journal(results,id->report,result->new PilotVitalProfile());
            JSONObject raw=supplied.getJSONObject("saved");
            raw.put("rawPulse",new JSONObject().put("exact",221)).put("clock",123456);
            supplied.put("not-selected",raw);
            TransferClient.Session session=new TransferClient.Session();
            OpponentDirectory names=new OpponentDirectory();
            assertFalse(TransferClient.snapshot(session,book,names,results,false,supplied).has("matchVitals"));
            assertFalse(TransferClient.snapshot(session,book,names,results,true).has("matchVitals"));
            JSONObject snapshot=TransferClient.snapshot(session,book,names,results,true,supplied);
            String cipher=TransferCrypto.seal(session.id,"out",session.key,snapshot.toString());
            JSONObject decoded=new JSONObject(TransferCrypto.open(session.id,"out",session.key,cipher));
            JSONObject shared=decoded.getJSONObject("matchVitals");
            assertEquals(1,shared.length());assertFalse(shared.has("not-selected"));
            JSONObject value=shared.getJSONObject("saved");
            assertFalse(value.has("rawPulse"));assertFalse(value.has("clock"));
            assertEquals(reading==hr,value.has("avgBpm"));assertEquals(reading==hr,value.has("minBpm"));
            assertEquals(reading==hr,value.has("maxBpm"));assertEquals(reading==steps,value.has("steps"));
            assertEquals(reading==energy,value.has("kcal"));assertFalse(value.has("intensity"));
            if(reading==steps)assertEquals(0,value.getLong("steps"));
            assertFalse(decoded.getString("csv").contains("38.2"));
            assertTrue(session.includesVitals);
        }
    }
}
