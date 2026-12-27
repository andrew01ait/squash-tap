package at.andrew.squashtap;

import android.app.Application;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Switch;
import android.widget.ScrollView;
import android.widget.TextView;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.os.Looper;
import java.io.File;
import java.io.FileOutputStream;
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
        launch();
    }
    private void launch(){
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
    private View screen(){return ShadowDialog.getLatestDialog().getWindow().getDecorView();}
    private Button button(String label){return find(screen(),label);}
    private Switch findSwitch(View view,String label){
        if(view instanceof Switch&&((Switch)view).getText().toString().split("\n",2)[0].equals(label))return (Switch)view;
        if(view instanceof ViewGroup)for(int i=0;i<((ViewGroup)view).getChildCount();i++){Switch found=findSwitch(((ViewGroup)view).getChildAt(i),label);if(found!=null)return found;}
        return null;
    }
    private Switch toggle(String label){Switch result=findSwitch(screen(),label);assertNotNull(label,result);return result;}
    private void openJournal(){activity.action(TouchTargets.MENU);click("Results (1)");click("Options");click("View results on phone");}
    private void restart(){close();launch();}
    private boolean hasText(View view,String value){
        if(view instanceof TextView&&((TextView)view).getText().toString().contains(value))return true;
        if(view instanceof ViewGroup)for(int i=0;i<((ViewGroup)view).getChildCount();i++)if(hasText(((ViewGroup)view).getChildAt(i),value))return true;
        return false;
    }
    private void click(String label){Button button=button(label);assertNotNull(label,button);button.performClick();}
    @Test public void openingJournalPromptsForOneLinkAndDefaultsToNoVitals(){
        openJournal();
        assertTrue(tasks.jobs.isEmpty());
        assertFalse(toggle("Include vitals").isChecked());
        assertFalse(toggle("Include charts").isChecked());
        assertFalse(toggle("Include charts").isEnabled());
        click("Create phone link");
        assertEquals(1,tasks.jobs.size());
    }
    @Test public void journalSwitchesPersistButNeverTransmitBeforeCreate(){
        openJournal();toggle("Include vitals").performClick();assertTrue(toggle("Include charts").isEnabled());
        toggle("Include charts").performClick();assertTrue(tasks.jobs.isEmpty());
        assertTrue(prefs.getBoolean("journal_include_vitals",false));assertTrue(prefs.getBoolean("journal_include_charts",false));
        restart();openJournal();assertTrue(toggle("Include vitals").isChecked());assertTrue(toggle("Include charts").isChecked());assertTrue(tasks.jobs.isEmpty());
        toggle("Include vitals").performClick();assertFalse(toggle("Include charts").isChecked());assertFalse(toggle("Include charts").isEnabled());assertTrue(tasks.jobs.isEmpty());
        restart();openJournal();assertFalse(toggle("Include vitals").isChecked());assertFalse(toggle("Include charts").isChecked());
        assertFalse(BackupArchive.settingKey("journal_include_vitals"));assertFalse(BackupArchive.settingKey("journal_include_charts"));
        click("Create phone link");assertEquals(1,tasks.jobs.size());
    }
    @Test public void existingLinkRetainsOriginallySharedScopeUntilEnded(){
        prefs.edit().putBoolean("journal_include_vitals",true).putBoolean("journal_include_charts",true).commit();
        TransferClient.Session old=new TransferClient.Session();old.expiresAt=System.currentTimeMillis()+600000;old.includesNotes=true;
        ReflectionHelpers.setField(activity,"transfer",old);
        openJournal();assertTrue(hasText(screen(),"Without vitals"));assertNull(findSwitch(screen(),"Include vitals"));
        assertFalse(old.includesVitals);assertFalse(old.includesVitalCharts);assertTrue(tasks.jobs.isEmpty());
        click("Show phone QR");assertEquals("Phone QR",ReflectionHelpers.getField(activity,"panelPage"));
        assertFalse(old.includesVitals);assertFalse(old.includesVitalCharts);
        ReflectionHelpers.callInstanceMethod(activity,"showTransfer");click("End transfer");
        assertEquals(1,tasks.jobs.size());click("Create phone link");
        assertTrue(toggle("Include vitals").isChecked());assertTrue(toggle("Include charts").isChecked());
        assertEquals(1,tasks.jobs.size());
    }
    @Test public void rememberedPrivateScopeNeverEnablesNumericPublicSharing()throws Exception{
        prefs.edit().putBoolean("journal_include_vitals",true).putBoolean("journal_include_charts",true).commit();
        vitals.edit().putBoolean("__enabled",true).commit();
        LiveScoreClientUiTest.Queue network=new LiveScoreClientUiTest.Queue();
        LiveScoreClient client=new LiveScoreClient(RuntimeEnvironment.getApplication(),(m,p,t,b)->new JSONObject().put("expiresAt",System.currentTimeMillis()+10000),network);
        ReflectionHelpers.setField(activity,"live",client);
        activity.showLive();assertFalse(toggle("Intensity").isChecked());assertFalse(toggle("Charts").isChecked());
        assertNull(button("Go live with match charts"));assertNull(button("Go live with intensity"));
        click("Start live sharing");assertFalse(client.session().sharesCharts);assertFalse(client.session().sharesIntensity);
        client.stop(true);network.runAll();
        activity.showLive();toggle("Intensity").performClick();toggle("Charts").performClick();
        assertNull(client.session());assertTrue(network.jobs.isEmpty());
        click("Start live sharing");assertNull(client.session());assertNotNull(button("Do not share charts"));
        click("Do not share charts");assertNull(client.session());
        assertTrue(toggle("Intensity").isChecked());assertFalse(toggle("Charts").isChecked());
        toggle("Charts").performClick();click("Start live sharing");click("Share numeric charts");
        assertTrue(client.session().sharesCharts);assertTrue(client.session().sharesIntensity);
        network.runAll();activity.showLive();assertTrue(toggle("Intensity").isChecked());assertTrue(toggle("Charts").isChecked());
        toggle("Charts").performClick();assertFalse(client.session().sharesCharts);assertTrue(client.session().sharesIntensity);
        assertFalse(toggle("Charts").isEnabled());network.runAll();activity.showLive();assertTrue(toggle("Charts").isEnabled());
        client.stop(true);network.runAll();activity.showLive();assertFalse(toggle("Intensity").isChecked());assertFalse(toggle("Charts").isChecked());
        click("Start live sharing");assertFalse(client.session().sharesCharts);assertFalse(client.session().sharesIntensity);
        client.stop(true);network.runAll();
    }
    private ScrollView scroll(View v){
        if(v instanceof ScrollView)return (ScrollView)v;
        if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){ScrollView found=scroll(((ViewGroup)v).getChildAt(i));if(found!=null)return found;}
        return null;
    }
    private void layout(){
        View screen=screen();android.util.DisplayMetrics metrics=activity.getResources().getDisplayMetrics();
        screen.measure(View.MeasureSpec.makeMeasureSpec(metrics.widthPixels,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(metrics.heightPixels,View.MeasureSpec.EXACTLY));
        screen.layout(0,0,metrics.widthPixels,metrics.heightPixels);org.robolectric.Shadows.shadowOf(Looper.getMainLooper()).idle();
    }
    private void assertCompactControls(TextView... controls){
        float dp=activity.getResources().getDisplayMetrics().density;
        for(int i=0;i<controls.length;i++){
            TextView control=controls[i];assertNotNull(control);assertTrue(control.getHeight()>=48*dp);assertTrue(control.getWidth()>=48*dp);
            android.text.Layout text=control.getLayout();assertNotNull(text);
            for(int line=0;line<text.getLineCount();line++)assertEquals(0,text.getEllipsisCount(line));
            assertTrue(text.getLineBottom(text.getLineCount()-1)+control.getTotalPaddingTop()<=control.getHeight());
            if(i>0)assertTrue("gap "+(control.getTop()-controls[i-1].getBottom()),control.getTop()-controls[i-1].getBottom()<=5*dp);
        }
    }
    private void centre(View control){
        View screen=screen();ScrollView sv=scroll(screen);assertNotNull(sv);int[] a=new int[2],b=new int[2];control.getLocationOnScreen(a);screen.getLocationOnScreen(b);
        sv.scrollBy(0,a[1]-b[1]+control.getHeight()/2-screen.getHeight()/2);
    }
    private void capture(String name)throws Exception{
        View root=screen();int w=root.getWidth(),h=root.getHeight();Bitmap image=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(image));if(activity.getResources().getConfiguration().isScreenRound()){
            int[] pixels=new int[w*h];image.getPixels(pixels,0,w,0,0,w,h);double radius=Math.min(w,h)/2.0;
            for(int y=0;y<h;y++)for(int x=0;x<w;x++)if(Math.hypot(x-w/2.0,y-h/2.0)>radius)pixels[y*w+x]=Color.BLACK;
            image.setPixels(pixels,0,w,0,0,w,h);
        }
        File output=new File("build/qa/"+name+".png");output.getParentFile().mkdirs();try(FileOutputStream file=new FileOutputStream(output)){assertTrue(image.compress(Bitmap.CompressFormat.PNG,100,file));}
    }
    @Test @Config(qualifiers="w192dp-h192dp-round-xhdpi") @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void compactGermanJournalOnSmallRoundWatch()throws Exception{
        close();prefs.edit().putString(WatchLanguage.PREFERENCE,"de").commit();RuntimeEnvironment.setFontScale(1.0f);launch();
        activity.action(TouchTargets.MENU);click("Ergebnisse (1)");click("Optionen");click("Ergebnisse am Handy");layout();
        Switch a=toggle("Vitalwerte"),b=toggle("Charts");Button create=button("Handylink erstellen");assertCompactControls(a,b);assertCompactControls(create);capture("journal-192-de-top");
        a.performClick();b.performClick();centre(b);capture("journal-192-de-options");centre(create);capture("journal-192-de-create");
    }
    @Test @Config(qualifiers="w192dp-h192dp-round-xhdpi") @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void compactRoundActivePhoneAndPublicSharingKeepRevokeAndQrAccessible()throws Exception{
        close();prefs.edit().putString(WatchLanguage.PREFERENCE,"de").commit();RuntimeEnvironment.setFontScale(1.0f);launch();
        TransferClient.Session journal=new TransferClient.Session();journal.expiresAt=System.currentTimeMillis()+600000;journal.includesNotes=true;journal.includesVitals=true;journal.includesVitalCharts=true;
        ReflectionHelpers.setField(activity,"transfer",journal);
        activity.action(TouchTargets.MENU);click("Ergebnisse (1)");click("Optionen");click("Ergebnisse am Handy");layout();
        Button qr=button(activity.tr("Show phone QR")),receive=button(activity.tr("Receive changes")),end=button(activity.tr("End transfer"));assertCompactControls(receive,end);assertCompactControls(qr);centre(receive);capture("journal-active-192-de");
        click(activity.tr("Show phone QR"));assertEquals("Phone QR",ReflectionHelpers.getField(activity,"panelPage"));
        vitals.edit().putBoolean("__enabled",true).commit();
        LiveScoreClientUiTest.Queue network=new LiveScoreClientUiTest.Queue();
        LiveScoreClient client=new LiveScoreClient(RuntimeEnvironment.getApplication(),(m,path,t,body)->new JSONObject().put("expiresAt",System.currentTimeMillis()+10000),network);
        ReflectionHelpers.setField(activity,"live",client);
        activity.showLive();layout();Button start=button(activity.tr("Start live sharing"));Switch intensity=toggle("Intensität"),charts=toggle("Charts");assertCompactControls(intensity,charts,start);centre(charts);capture("live-192-de");
        charts.performClick();click(activity.tr("Start live sharing"));layout();assertCompactControls(button("Keine Charts teilen"),button("Numerische Charts teilen"));centre(button("Numerische Charts teilen"));capture("live-consent-192-de");
        click("Numerische Charts teilen");network.runAll();activity.showLive();layout();Switch revoke=toggle("Charts");Button endLive=button(activity.tr("Stop sharing"));assertCompactControls(toggle("Intensität"),revoke,endLive);centre(revoke);capture("live-active-192-de");
        revoke.performClick();assertFalse(client.session().sharesCharts);client.stop(true);network.runAll();
    }
    @Test @Config(qualifiers="w200dp-h240dp-notround-xhdpi") @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void compactJournalAndAudienceOnRectangularWatch()throws Exception{
        openJournal();layout();assertCompactControls(toggle("Include vitals"),toggle("Include charts"));assertCompactControls(button("Create phone link"));capture("journal-200x240-en");
        vitals.edit().putBoolean("__enabled",true).commit();activity.showLive();layout();assertCompactControls(toggle("Intensity"),toggle("Charts"),button("Start live sharing"));centre(toggle("Charts"));capture("live-200x240-en");
        toggle("Charts").performClick();click("Start live sharing");layout();assertCompactControls(button("Do not share charts"),button("Share numeric charts"));centre(button("Share numeric charts"));capture("live-consent-200x240-en");
    }
    @Test public void liveIntensityCanBeEnabledAndDisabledIndependentlyAtAnyTime()throws Exception{
        LiveScoreClientUiTest.Queue network=new LiveScoreClientUiTest.Queue();
        LiveScoreClient client=new LiveScoreClient(RuntimeEnvironment.getApplication(),
            (m,p,t,b)->new JSONObject().put("expiresAt",System.currentTimeMillis()+10000),network);
        ReflectionHelpers.setField(activity,"live",client);
        activity.showLive();
        assertNull(findSwitch(screen(),"Intensity"));assertNull(findSwitch(screen(),"Charts"));
        vitals.edit().putBoolean("__enabled",true).commit();
        activity.showLive();assertFalse(toggle("Intensity").isChecked());
        toggle("Charts").performClick();assertFalse(toggle("Intensity").isChecked());
        click("Start live sharing");click("Share numeric charts");
        assertFalse(client.session().sharesIntensity);assertTrue(client.session().sharesCharts);
        network.runAll();activity.showLive();toggle("Intensity").performClick();
        assertTrue(client.session().sharesIntensity);assertTrue(client.session().sharesCharts);
        toggle("Intensity").performClick();
        assertFalse(client.session().sharesIntensity);assertTrue(client.session().sharesCharts);
        network.runAll();client.stop(true);network.runAll();
        activity.showLive();toggle("Intensity").performClick();assertFalse(toggle("Charts").isChecked());
        click("Start live sharing");assertTrue(client.session().sharesIntensity);assertFalse(client.session().sharesCharts);
        network.runAll();activity.showLive();toggle("Charts").performClick();
        assertFalse(client.session().sharesCharts);click("Do not share charts");
        assertFalse(toggle("Charts").isChecked());assertTrue(toggle("Intensity").isChecked());
        toggle("Charts").performClick();click("Share numeric charts");
        assertTrue(client.session().sharesCharts);assertTrue(client.session().sharesIntensity);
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
