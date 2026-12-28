package at.andrew.squashtap;

import android.app.Application;
import android.content.SharedPreferences;
import android.content.Intent;
import android.app.Notification;
import android.content.pm.ServiceInfo;
import android.view.View;
import android.os.Looper;
import android.os.Bundle;
import android.os.SystemClock;
import java.time.Duration;
import java.time.Instant;
import org.robolectric.shadows.ShadowSystemClock;
import androidx.health.services.client.*;
import androidx.health.services.client.data.*;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.SettableFuture;
import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.concurrent.Executor;
import org.robolectric.util.ReflectionHelpers;
import static org.robolectric.Shadows.shadowOf;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.android.controller.ServiceController;
import org.robolectric.annotation.*;
import org.robolectric.shadows.ShadowDialog;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34,application=AppDiagnostics.class,qualifiers="w192dp-h192dp-round")
@LooperMode(LooperMode.Mode.PAUSED)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MatchSensorPilotUiTest {
    private ServiceController<PilotSensorService> sensorController;
    private ActivityController<MainActivity> controller;private SharedPreferences scores,sensors;private MainActivity app;
    @Before public void setup(){
        Application context=RuntimeEnvironment.getApplication();
        scores=context.getSharedPreferences("squash",0);sensors=context.getSharedPreferences("pilot_match_sensors_v1",0);
        MatchBook book=new MatchBook(new MatchState("live",3));book.add(0);book.add(1);
        book.importResult(new MatchResult("past","2026-12-09",1,3,new int[][]{{11,4},{11,7}}));
        scores.edit().clear().putString("match_book",book.encode()).putBoolean("asked_match_notification",true).commit();
        sensors.edit().clear().commit();
        controller=Robolectric.buildActivity(MainActivity.class).setup();
        app=controller.get();
    }
    @After public void cleanup(){if(ShadowDialog.getLatestDialog()!=null)ShadowDialog.getLatestDialog().dismiss();controller.pause().stop().destroy();if(sensorController!=null)sensorController.destroy();}
    private List<View> views(View root){
        List<View> result=new ArrayList<>();result.add(root);
        if(root instanceof ViewGroup){ViewGroup group=(ViewGroup)root;for(int i=0;i<group.getChildCount();i++)result.addAll(views(group.getChildAt(i)));}
        return result;
    }
    private List<View> views(){return views(ShadowDialog.getLatestDialog().getWindow().getDecorView());}
    private Button button(String label){for(View v:views())if(v instanceof Button&&((Button)v).getText().toString().split("\n")[0].equals(label))return (Button)v;throw new AssertionError("Missing "+label);}
    private Button vitalSettings(){for(View v:views())if(v instanceof Button&&((Button)v).getText().toString().startsWith("Recording & sensors"))return (Button)v;throw new AssertionError("Missing vital settings");}
    private String text(){StringBuilder s=new StringBuilder();for(View v:views())if(v instanceof TextView)s.append(((TextView)v).getText()).append('\n');return s.toString();}
    private void capture(String name){
        String dir=System.getenv("PILOT_CAPTURE_DIR");if(dir==null)return;
        try{
            View root=ShadowDialog.getLatestDialog().getWindow().getDecorView();
            int size=Math.round(192*app.getResources().getDisplayMetrics().density);
            int spec=View.MeasureSpec.makeMeasureSpec(size,View.MeasureSpec.EXACTLY);
            root.measure(spec,spec);root.layout(0,0,size,size);
            android.graphics.Bitmap image=android.graphics.Bitmap.createBitmap(size,size,android.graphics.Bitmap.Config.ARGB_8888);
            root.draw(new android.graphics.Canvas(image));
            try(java.io.OutputStream file=new java.io.FileOutputStream(new java.io.File(dir,name+".png"))){
                assertTrue(image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,file));
            }
        }catch(java.io.IOException e){throw new AssertionError(e);}
    }
    @Test public void readyMatchCanSkipVitalsWithoutDisablingTheNextMatch(){
        SensorService service=new SensorService();
        MatchSensorPilot recorder=installFake(service);
        String id="unstarted-match";
        MatchBook clean=new MatchBook(new MatchState(id,3));
        ReflectionHelpers.setField(app,"book",clean);
        scores.edit().putString("match_book",clean.encode()).putString("match_ready_id",id).apply();
        app.showMatchControls();
        button("Vitals for this match · On").performClick();
        assertNotNull(button("Vitals for this match · Off"));
        assertTrue(recorder.disabledFor(id));
        assertTrue(recorder.enabled());
        assertFalse(recorder.disabledFor("another-match"));
        button("Vitals").performClick();
        assertTrue(text().contains("Off for this match."));
        assertFalse(text().contains("Start sensor measurement"));
        app.showMatchControls();
        button("Start match").performClick();
        deliverSensorService();
        assertEquals(0,service.starts);
        app.showMatchControls();
        assertFalse(text().contains("Vitals for this match · Off"));
    }
    @Test public void noPerMatchControlWhenVitalsAreDisabledGlobally(){
        String id="ready";
        MatchBook clean=new MatchBook(new MatchState(id,3));
        ReflectionHelpers.setField(app,"book",clean);
        scores.edit().putString("match_book",clean.encode()).putString("match_ready_id",id).apply();
        app.showMatchControls();
        assertFalse(text().contains("Vitals for this match ·"));
    }
    @Test public void actualCurrentMatchEntryIsExplicitAndDeniedPermissionDoesNotChangeScore(){
        app.action(TouchTargets.MENU);button("Settings").performClick();vitalSettings().performClick();
        assertNotNull(button("Measurement: Off"));button("Measurement: Off").performClick();
        assertNotNull(button("Heart rate: On"));assertNotNull(button("Steps: On"));
        app.action(TouchTargets.MENU);button("Current match").performClick();
        String score=scores.getString("match_book","");
        button("Vitals").performClick();
        assertTrue(text().contains("Starts with the match when enabled"));
        assertFalse(sensors.contains("live"));
        capture("pilot-opt-in-simulated-192dp");
        button("Start sensor measurement").performClick();
        assertTrue(text().contains("No sensor permission"));
        assertEquals(score,scores.getString("match_book",""));
        assertFalse(sensors.contains("live"));
    }
    @Test public void resultEntryShowsMeasuredSummaryAndErasablePrivateHistory(){
        sensors.edit().putString("past","squash;9;true;8:130:145:111:209:6:8:115000:127.2"
            +"@1000,0,111,0,0.0,1000,1000,1000,1@31000,0,130,24,15.0,31000,31000,31000,1@61000,1,145,30,20.0,61000,61000,61000,1@91000,1,140,50,40.0,91000,91000,91000,1"
            +";0=5:120:133:111:-1:3:4:59000;1=7:140:150:115:-1:3:4:53000;ends=0:59000,1:115000").commit();
        app.action(TouchTargets.MENU);button("Results (1)").performClick();
        for(View v:views())if(v.isClickable()&&v.getContentDescription()!=null&&v.getContentDescription().toString().contains("Open match result.")){v.performClick();break;}
        button("Vitals for this match").performClick();
        assertTrue(text().contains("Ø 130 bpm"));assertTrue(text().contains("Peak 145 bpm"));
        assertTrue(text().contains("209 Steps"));assertTrue(text().contains("≈ 127 kcal"));
        assertTrue(text().contains("120 bpm"));assertTrue(text().contains("140 bpm"));
        assertTrue(text().contains("Highest average"));
        assertTrue(text().contains("Steps / min"));assertTrue(text().contains("Estimated distance · m/min"));
        assertFalse(text().contains("6/8"));assertFalse(text().contains("windows sampled"));
        int graphs=0;for(View v:views())if(v instanceof PilotSensorChartView){
            graphs++;String spoken=v.getContentDescription().toString();
            assertTrue(spoken,spoken.contains("End of set 1 +0:59"));
        }
        assertEquals(4,graphs);
        capture("pilot-result-summary-fixture-192dp");
        app.action(TouchTargets.MENU);button("Settings").performClick();vitalSettings().performClick();
        button("Delete all sensor summaries").performClick();button("Delete").performClick();
        assertTrue(sensors.getAll().isEmpty());assertNotNull(MatchBook.decode(scores.getString("match_book","")).result("past"));
    }
    private static final class SensorService {
        int status=ExerciseTrackedStatus.NO_EXERCISE_IN_PROGRESS, starts, ends;
        ExerciseConfig config;ExerciseUpdateCallback callback;boolean noCapabilitiesResponse;
        java.util.Set<DataType<?,?>> supported=Collections.singleton(DataType.HEART_RATE_BPM);
        final ExerciseClient client=(ExerciseClient)Proxy.newProxyInstance(ExerciseClient.class.getClassLoader(),new Class<?>[]{ExerciseClient.class},(proxy,method,args)->{
            switch(method.getName()){
                case "getCapabilitiesAsync":if(noCapabilitiesResponse)return SettableFuture.create();return Futures.immediateFuture(new ExerciseCapabilities(Collections.singletonMap(ExerciseType.SQUASH,
                    new ExerciseTypeCapabilities(supported,Collections.emptyMap(),Collections.emptyMap(),false))));
                case "setUpdateCallback":callback=(ExerciseUpdateCallback)args[1];((Executor)args[0]).execute(callback::onRegistered);return null;
                case "getCurrentExerciseInfoAsync":return Futures.immediateFuture(new ExerciseInfo(status,ExerciseType.SQUASH));
                case "startExerciseAsync":starts++;config=(ExerciseConfig)args[0];return Futures.immediateFuture(null);
                case "pauseExerciseAsync":case "resumeExerciseAsync":return Futures.immediateFuture(null);
                case "endExerciseAsync":ends++;return Futures.immediateFuture(null);
                case "clearUpdateCallbackAsync":return Futures.immediateFuture(null);
                default:throw new AssertionError(method.getName());
            }
        });
    }
    private MatchSensorPilot installFake(SensorService service){
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions("android.permission.BODY_SENSORS");
        return installWithoutGrant(service);
    }
    private MatchSensorPilot installWithoutGrant(SensorService service){
        MatchSensorPilot pilot=new MatchSensorPilot(app,()->{},()->service.client);
        pilot.enabled(true);
        Runnable observer=ReflectionHelpers.getField(app,"sensorObserver");
        MatchSensorPilot previous=ReflectionHelpers.getField(app,"matchSensors");
        previous.removeObserver(observer);
        ((AppDiagnostics)RuntimeEnvironment.getApplication()).installMatchSensors(pilot);
        ReflectionHelpers.setField(app,"matchSensors",pilot);
        pilot.addObserver(observer);
        return pilot;
    }
    private void startSensorThroughMenu(){
        app.action(TouchTargets.MENU);button("Current match").performClick();
        button("Vitals").performClick();button("Start sensor measurement").performClick();
        deliverSensorService();
    }
    private void deliverSensorService(){
        Intent intent;
        while((intent=shadowOf(RuntimeEnvironment.getApplication()).getNextStartedService())!=null){
            if(intent.getComponent()!=null&&intent.getComponent().getClassName().equals(PilotSensorService.class.getName())){
                if(sensorController==null)sensorController=Robolectric.buildService(PilotSensorService.class).create();
                sensorController.get().onStartCommand(intent,0,1);
            }
        }
        shadowOf(Looper.getMainLooper()).idle();
    }
    @Test public void playerMeExposesNameAndLastTenVitals(){
        app.action(TouchTargets.MENU);button("Players").performClick();
        for(View v:views())if(v instanceof Button&&((Button)v).getText().toString().startsWith("Me · ")){v.performClick();break;}
        assertTrue(text().contains("Your last 10 completed matches"));
        assertTrue(text().contains("Your name: "));
        capture("pilot-my-vitals-simulated-192dp");
    }
    @Test public void explicitMatchStartArmsRecordingAutomatically(){
        SensorService service=new SensorService();MatchSensorPilot pilot=installFake(service);
        app.action(TouchTargets.MENU);button("Current match").performClick();
        assertEquals(0,service.starts);button("Resume match").performClick();
        deliverSensorService();
        assertEquals(1,service.starts);assertTrue(pilot.isRecording("live"));
        assertTrue(pilot.liveStartedAt("live")>0);
    }
    private RoomClient installFakeRoom(RoomClientUiTest.Relay relay){
        MatchRooms rooms=ReflectionHelpers.getField(app,"rooms");
        // Use the real native host flow, but run relay synchronization explicitly.
        rooms.pause();
        RoomClient client=new RoomClient(new RoomClientUiTest.MemoryVault(),relay);
        ReflectionHelpers.setField(rooms,"client",client);
        return client;
    }
    private MatchRooms handOffToReferee(){
        MatchRooms rooms=ReflectionHelpers.getField(app,"rooms");
        rooms.open(MatchRooms.Entry.MATCH);
        button("Referee on phone").performClick();
        assertTrue(rooms.isHost());assertTrue(rooms.readOnly());
        return rooms;
    }
    private RoomClient.Session syncRemote(RoomClient client,MatchRooms rooms)throws Exception{
        RoomClient.Session session=client.sync();
        ReflectionHelpers.callInstanceMethod(rooms,"apply",ReflectionHelpers.ClassParameter.from(RoomClient.Session.class,session));
        app.refreshRoomScore();
        return session;
    }
    @Test public void existingRecordingSurvivesActualRefereeHandoff()throws Exception{
        SensorService service=new SensorService();MatchSensorPilot pilot=installFake(service);
        startSensorThroughMenu();assertTrue(pilot.isRecording("live"));
        RoomClient client=installFakeRoom(new RoomClientUiTest.Relay());
        MatchRooms rooms=handOffToReferee();
        syncRemote(client,rooms);
        assertTrue(pilot.isRecording("live"));assertEquals(1,service.starts);assertEquals(0,service.ends);
        assertTrue((Boolean)ReflectionHelpers.callInstanceMethod(app,"allowLiveCharts"));
        assertTrue((Boolean)ReflectionHelpers.callInstanceMethod(app,"allowLiveIntensity"));
        ScoreView score=ReflectionHelpers.getField(app,"counter");
        assertTrue(score.getContentDescription().toString().contains("Recording match sensors."));
    }
    @Test public void refereeFirstPointStartsOwnerRecordingAndSpectatorGetsOnlyConsentedCharts()throws Exception{
        SensorService service=new SensorService();MatchSensorPilot pilot=installFake(service);
        MatchBook clean=new MatchBook(new MatchState("live",3));
        ReflectionHelpers.setField(app,"book",clean);
        scores.edit().putString("match_book",clean.encode()).putString("match_ready_id","live").commit();
        RoomClientUiTest.Relay relay=new RoomClientUiTest.Relay();
        RoomClient client=installFakeRoom(relay);
        MatchRooms rooms=handOffToReferee();
        RoomClient.Session room=syncRemote(client,rooms);
        assertFalse(pilot.isBusy());assertEquals(0,service.starts);
        assertTrue((Boolean)ReflectionHelpers.callInstanceMethod(app,"allowLiveCharts"));

        // An external writer enters the first actual point. Sync the encrypted score
        // through RoomClient, not through the local MatchBook, which is deliberately frozen.
        MatchState delegated=new MatchState("live",3);assertTrue(delegated.add(0));
        org.json.JSONObject row=relay.rooms.get(room.id);
        org.json.JSONObject remote=RoomClientUiTest.snapshot(delegated,false).put("startedAt",System.currentTimeMillis());
        relay.send("PUT","/"+room.id,row.getString("writer"),new org.json.JSONObject()
            .put("baseRevision",row.getInt("revision")).put("revision",row.getInt("revision")+1).put("final",false)
            .put("cipher",RoomCrypto.seal(RoomCrypto.roomContext(room.id),room.key,remote.toString())));
        syncRemote(client,rooms);
        sensorController=Robolectric.buildService(PilotSensorService.class).create();
        ReflectionHelpers.setField(sensorController.get(),"roomClient",client);
        deliverSensorService();
        assertTrue(pilot.isRecording("live"));assertEquals(1,service.starts);
        assertEquals(0,MatchBook.decode(scores.getString("match_book","")).current().game().blue());
        assertEquals(1,rooms.displayed().game().blue());

        LiveScoreClientUiTest.Queue queue=new LiveScoreClientUiTest.Queue();
        ArrayList<org.json.JSONObject> sent=new ArrayList<>();
        LiveScoreClient live=new LiveScoreClient(app,(method,path,token,body)->{
            if(body!=null)sent.add(body);
            return new org.json.JSONObject().put("expiresAt",System.currentTimeMillis()+3600000).put("revision",1);
        },queue);
        ReflectionHelpers.setField(app,"live",live);
        ReflectionHelpers.callInstanceMethod(app,"startAudience",ReflectionHelpers.ClassParameter.from(boolean.class,false),
            ReflectionHelpers.ClassParameter.from(boolean.class,false));
        queue.runAll();
        assertNotNull(live.session());assertFalse(live.session().sharesCharts);
        assertFalse(sent.get(sent.size()-1).has("chartCipher"));
        // Robolectric advances only the monotonic capture clock in this fixture. Map
        // that simulated timeline to a realistic recent wall-clock interval, including
        // the consent moment, so production timestamp freshness checks remain intact.
        MatchSensorSummary.Reading reading=ReflectionHelpers.getField(pilot,"reading");
        long epoch=System.currentTimeMillis()-70_000L;
        ReflectionHelpers.setField(pilot,"sessionEpoch",epoch);
        ReflectionHelpers.setField(pilot,"bootEpoch",epoch-reading.start);
        ShadowSystemClock.advanceBy(Duration.ofSeconds(2));data(service,140,ExerciseState.ACTIVE);
        assertFalse(((org.json.JSONObject)ReflectionHelpers.callInstanceMethod(app,"liveSnapshot")).has("vitalChart"));
        ShadowSystemClock.advanceBy(Duration.ofSeconds(1));
        live.enableSharingCharts();assertTrue(live.session().chartsConsentAt>0);
        live.session().chartsConsentAt=epoch+SystemClock.elapsedRealtime()-reading.start;
        ShadowSystemClock.advanceBy(Duration.ofSeconds(31));data(service,150,ExerciseState.ACTIVE);
        ShadowSystemClock.advanceBy(Duration.ofSeconds(32));data(service,145,ExerciseState.ACTIVE);
        org.json.JSONObject snapshot=ReflectionHelpers.callInstanceMethod(app,"liveSnapshot");
        assertEquals("1",snapshot.getJSONArray("points").getString(0));
        assertTrue("Host still recording",pilot.isRecording("live"));
        assertNotNull("Consented sample appears in the host spectator snapshot",snapshot.optJSONObject("vitalChart"));
        org.json.JSONObject timeline=snapshot.getJSONObject("vitalChart").getJSONObject("timeline");
        // The pre-consent pulse (140) does not enter the first minute.
        assertEquals(150,timeline.getJSONArray("rows").getJSONArray(0).getInt(1));
        queue.runAll();
        org.json.JSONObject envelope=sent.get(sent.size()-1);
        assertTrue(envelope.has("chartCipher"));
        assertFalse(new org.json.JSONObject(TransferCrypto.open(live.session().id,"out",live.session().key,envelope.getString("cipher"))).has("vitalChart"));
        assertEquals(150,new org.json.JSONObject(TransferCrypto.open(live.session().id,"chart",live.session().key,envelope.getString("chartCipher")))
            .getJSONObject("timeline").getJSONArray("rows").getJSONArray(0).getInt(1));
        live.stopSharingCharts();queue.runAll();assertFalse(sent.get(sent.size()-1).has("chartCipher"));
        live.stop(true);queue.runAll();
    }
    @Test public void rawStepCounterCountsOnlyDeltasWithinActiveWindow(){
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions("android.permission.ACTIVITY_RECOGNITION");
        android.hardware.SensorManager manager=app.getSystemService(android.hardware.SensorManager.class);
        android.hardware.Sensor hardware=org.robolectric.shadows.ShadowSensor.newInstance(android.hardware.Sensor.TYPE_STEP_COUNTER);
        shadowOf(manager).addSensor(hardware);
        SensorService service=new SensorService();MatchSensorPilot pilot=installFake(service);
        pilot.wantHeart(false);startSensorThroughMenu();
        assertTrue(pilot.isRecording("live"));assertEquals(0,service.starts);
        rawStep(hardware,pilot,3500);assertEquals(-1,pilot.liveSummary("live").steps);
        rawStep(hardware,pilot,3507);assertEquals(7,pilot.liveSummary("live").steps);
        MatchState match=new MatchState("live",3);
        pilot.matchChanged(match,true,true);assertFalse(pilot.isRecording("live"));
        pilot.matchChanged(match,true,false);assertTrue(pilot.isRecording("live"));
        rawStep(hardware,pilot,3745);assertEquals(7,pilot.liveSummary("live").steps);
        rawStep(hardware,pilot,3748);assertEquals(10,pilot.liveSummary("live").steps);
        assertEquals(0,service.ends);
    }
    private void rawStep(android.hardware.Sensor hardware,MatchSensorPilot pilot,float count){
        ShadowSystemClock.advanceBy(Duration.ofSeconds(2));
        android.hardware.SensorEvent event=org.robolectric.shadows.ShadowSensorManager.createSensorEvent(1,android.hardware.Sensor.TYPE_STEP_COUNTER);
        event.sensor=hardware;event.timestamp=SystemClock.elapsedRealtimeNanos();event.values[0]=count;
        android.hardware.SensorEventListener listener=ReflectionHelpers.getField(pilot,"counterListener");
        assertNotNull(listener);listener.onSensorChanged(event);
    }
    @Test public void activeExternalWorkoutIsNeverStartedOver(){
        SensorService service=new SensorService();service.status=ExerciseTrackedStatus.OTHER_APP_IN_PROGRESS;
        MatchSensorPilot pilot=installFake(service);startSensorThroughMenu();
        assertEquals(0,service.starts);assertEquals(0,service.ends);
        assertTrue(pilot.message().contains("A workout is already active"));
    }
    @Test public void ambientAndActivityPausePreserveServiceCaptureUntilExplicitStop(){
        SensorService service=new SensorService();MatchSensorPilot pilot=installFake(service);
        startSensorThroughMenu();
        assertEquals(1,service.starts);assertTrue(pilot.isActive("live"));
        assertNotNull(sensorController);
        assertEquals(ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH,sensorController.get().getForegroundServiceType());
        Notification foreground=shadowOf(sensorController.get()).getLastForegroundNotification();
        assertNotNull(foreground);assertTrue((foreground.flags&Notification.FLAG_ONGOING_EVENT)!=0);
        assertTrue(foreground.actions.length>0);
        assertEquals(Collections.singleton(DataType.HEART_RATE_BPM),service.config.getDataTypes());
        assertFalse(service.config.isGpsEnabled());
        app.action(TouchTargets.MENU);button("Current match").performClick();
        assertTrue(text().contains("waiting for heart rate"));
        capture("pilot-current-match-simulated-192dp");
        assertEquals(0,service.ends);
        ReflectionHelpers.setField(app,"ambient",true); // A dimmed watch must not stop the exercise.
        ReflectionHelpers.callInstanceMethod(app,"updateDisplay");
        controller.pause().stop();shadowOf(Looper.getMainLooper()).idle();
        assertTrue(pilot.isActive("live"));assertEquals(0,service.ends);
        controller.restart().start().resume();shadowOf(Looper.getMainLooper()).idle();
        assertEquals(1,service.starts);assertEquals(0,service.ends);
        sensorController.get().onStartCommand(PilotSensorService.end(app,"live"),0,2);
        shadowOf(Looper.getMainLooper()).idle();
        assertFalse(pilot.isActive("live"));assertEquals(1,service.ends);
    }
    private void data(SensorService service,double bpm,ExerciseState state){
        dataAt(service,bpm,state,Duration.ofMillis(SystemClock.elapsedRealtime()));
    }
    private void dataAt(SensorService service,double bpm,ExerciseState state,Duration stamp){
        SampleDataPoint<Double> point=new SampleDataPoint<>(DataType.HEART_RATE_BPM,bpm,stamp,new Bundle(),null);
        ExerciseUpdate update=new ExerciseUpdate(new DataPointContainer(Collections.singletonList(point)),Collections.emptySet(),
          Collections.emptySet(),new ExerciseStateInfo(state,ExerciseEndReason.UNKNOWN),service.config,null,stamp,Instant.now(),stamp);
        service.callback.onExerciseUpdateReceived(update);
        shadowOf(Looper.getMainLooper()).idle();
    }
    @Test public void liveScoringThroughExtendedDeuceKeepsCaptureUntilTheActualBreakAndResumes(){
        SensorService service=new SensorService();MatchSensorPilot pilot=installFake(service);
        app.action(TouchTargets.MENU);button("Current match").performClick();button("Resume match").performClick();
        deliverSensorService(); assertTrue(pilot.isRecording("live"));
        ScoreView score=ReflectionHelpers.getField(app,"counter");
        for(int i=1;i<10;i++){app.action(TouchTargets.BLUE);app.action(TouchTargets.RED);}
        assertTrue(pilot.isRecording("live"));
        assertTrue(score.getContentDescription().toString().contains("Recording match sensors."));
        for(int i=10;i<14;i++){app.action(TouchTargets.BLUE);app.action(TouchTargets.RED);}
        app.action(TouchTargets.BLUE);assertTrue(pilot.isRecording("live"));
        data(service,148,ExerciseState.ACTIVE);
        app.action(TouchTargets.BLUE);
        assertTrue(pilot.isActive("live"));assertFalse(pilot.isRecording("live"));
        assertTrue(score.getContentDescription().toString().contains("Sensor recording paused."));
        data(service,0,ExerciseState.USER_PAUSED);
        app.action(TouchTargets.NEW);data(service,150,ExerciseState.ACTIVE);
        assertTrue(pilot.isRecording("live"));assertEquals(1,service.starts);assertEquals(0,service.ends);
        MatchBook book=MatchBook.decode(scores.getString("match_book",""));
        assertEquals(2,book.current().gameCount());assertEquals(16,book.current().game(0).blue());assertEquals(14,book.current().game(0).red());
    }
    @Test public void actualSetTransitionsAndUndoNeverDuplicateSensorSplits(){
        SensorService service=new SensorService();MatchSensorPilot pilot=installFake(service);
        startSensorThroughMenu();
        MatchState match=new MatchState("live",3);
        ShadowSystemClock.advanceBy(Duration.ofSeconds(1));
        Duration same=Duration.ofMillis(SystemClock.elapsedRealtime());
        dataAt(service,100,ExerciseState.ACTIVE,same);
        dataAt(service,100,ExerciseState.ACTIVE,same); // repeated delivery, same timestamp
        for(int i=0;i<11;i++)assertTrue(match.add(0));
        ShadowSystemClock.advanceBy(Duration.ofSeconds(1));pilot.matchChanged(match,true,false);
        data(service,0,ExerciseState.USER_PAUSED); // No valid pulse; only an acknowledgement.
        assertTrue(match.undo());pilot.matchChanged(match,true,false);
        data(service,0,ExerciseState.ACTIVE);
        assertTrue(match.add(0));pilot.matchChanged(match,true,false);
        data(service,0,ExerciseState.USER_PAUSED);
        assertTrue(match.nextGame());
        ShadowSystemClock.advanceBy(Duration.ofSeconds(1));pilot.matchChanged(match,true,false);
        data(service,0,ExerciseState.ACTIVE);
        assertTrue(pilot.isRecording("live"));
        ShadowSystemClock.advanceBy(Duration.ofSeconds(1));data(service,135,ExerciseState.ACTIVE);
        for(int i=0;i<11;i++)assertTrue(match.add(0));
        ShadowSystemClock.advanceBy(Duration.ofSeconds(1));pilot.matchChanged(match,true,false);
        MatchSensorPilot.Report result=pilot.report("live");
        assertNotNull(result);assertEquals(2,result.totals.samples);
        assertEquals(1,result.sets.size());assertEquals(135,result.sets.get(1).average);
        assertFalse(result.setEnds.containsKey(0));assertTrue(result.setEnds.containsKey(1));
        assertTrue(result.setEnds.get(1)>0&&result.setEnds.get(1)<=result.totals.millis);
    }
    @Test public void baselineExcludesTheCurrentLaterAndDifferentSportSessions(){
        for(int i=1;i<=5;i++)sensors.edit().putString("earlier-"+i,"squash;"+i+";true;8:"+(110+i)+":160:102:-1:6:8:115000").apply();
        sensors.edit().putString("foreign","tennis;2;true;8:150:160:102:-1:6:8:115000")
            .putString("later","squash;11;true;8:180:200:102:-1:6:8:115000")
            .putString("past","squash;9;true;8:155:160:102:-1:6:8:115000").apply();
        MatchSensorPilot pilot=ReflectionHelpers.getField(app,"matchSensors");
        assertArrayEquals(new int[]{111,115,5},pilot.baseline("past","squash"));
    }
    @Test public void masterAndIndependentSensorSelectionsAreBlockingOnlyForSensors(){
        app.action(TouchTargets.MENU);button("Settings").performClick();vitalSettings().performClick();
        assertNotNull(button("Measurement: Off"));button("Measurement: Off").performClick();
        button("Heart rate: On").performClick();button("Steps: On").performClick();
        assertNotNull(button("Heart rate: Off"));assertNotNull(button("Steps: Off"));
        assertTrue(text().contains("Choose at least one sensor"));
        app.action(TouchTargets.MENU);button("Current match").performClick();button("Vitals").performClick();
        assertTrue(text().contains("Enable measurement and choose a sensor"));
        assertThrows(AssertionError.class,()->button("Start sensor measurement"));
    }
    @Test public void masterOffStopsMeasurementAndDoesNotDeleteLocalHistory(){
        SensorService service=new SensorService();MatchSensorPilot pilot=installFake(service);
        startSensorThroughMenu();assertTrue(pilot.isActive("live"));
        sensors.edit().putString("past","squash;9;true;8:130:145:111:209:6:8:115000").apply();
        pilot.enabled(false);shadowOf(Looper.getMainLooper()).idle();
        assertFalse(pilot.enabled());assertFalse(pilot.isActive("live"));assertEquals(1,service.ends);
        assertNotNull(pilot.report("past"));
    }
    @Test public void calorieOnlyUsesPhysicalActivityPermissionAndNoHeartOrSteps(){
        SensorService service=new SensorService();service.supported=Collections.singleton(DataType.CALORIES_TOTAL);
        MatchSensorPilot pilot=installWithoutGrant(service);pilot.wantHeart(false);pilot.wantSteps(false);
        assertFalse(pilot.wantCalories());
        app.action(TouchTargets.MENU);button("Settings").performClick();vitalSettings().performClick();
        button("Calorie estimate: Off").performClick();
        assertArrayEquals(new String[]{"android.permission.ACTIVITY_RECOGNITION"},pilot.permissions());
        startSensorThroughMenu();
        assertEquals(0,service.starts);assertTrue(pilot.message().contains("Allow physical activity"));
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions("android.permission.ACTIVITY_RECOGNITION");
        shadowOf(RuntimeEnvironment.getApplication()).denyPermissions("android.permission.POST_NOTIFICATIONS","android.permission.BODY_SENSORS");
        startSensorThroughMenu();assertEquals(1,service.starts);
        assertEquals(ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH,sensorController.get().getForegroundServiceType());
        assertEquals(Collections.singleton(DataType.CALORIES_TOTAL),service.config.getDataTypes());
        assertFalse(service.config.isGpsEnabled());
        assertEquals(-1,pilot.liveCalories("live"),0);
        Instant start=Instant.ofEpochMilli(System.currentTimeMillis());
        ShadowSystemClock.advanceBy(Duration.ofSeconds(2));
        Instant now=Instant.ofEpochMilli(System.currentTimeMillis());
        CumulativeDataPoint<Double> total=new CumulativeDataPoint<>(DataType.CALORIES_TOTAL,24.5,start,now);
        Duration stamp=Duration.ofMillis(SystemClock.elapsedRealtime());
        service.callback.onExerciseUpdateReceived(new ExerciseUpdate(new DataPointContainer(Collections.singletonList(total)),Collections.emptySet(),
          Collections.emptySet(),new ExerciseStateInfo(ExerciseState.ACTIVE,ExerciseEndReason.UNKNOWN),service.config,null,stamp,now,stamp));
        assertEquals(24.5,pilot.liveCalories("live"),0.01);
        pilot.stop(true);assertEquals(24.5,pilot.report("live").totals.calories,0.01);
        assertEquals(-2,pilot.report("live").sets.get(0).calories,0);
        assertEquals(-1,pilot.report("live").totals.steps);
    }
    @Test public void unadvertisedCaloriesFailClosedAndDoNotRequestOtherMetrics(){
        SensorService service=new SensorService();MatchSensorPilot pilot=installWithoutGrant(service);
        pilot.wantHeart(false);pilot.wantSteps(false);pilot.wantCalories(true);
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions("android.permission.ACTIVITY_RECOGNITION");
        startSensorThroughMenu();
        assertEquals(0,service.starts);assertTrue(pilot.message().contains("Calorie estimates are unavailable"));
    }
    @Test public void changedMatchOrPermissionEndsOwnedCaptureAndNeverStartsAnother(){
        SensorService service=new SensorService();MatchSensorPilot pilot=installFake(service);
        startSensorThroughMenu();assertTrue(pilot.isActive("live"));
        shadowOf(RuntimeEnvironment.getApplication()).denyPermissions("android.permission.BODY_SENSORS");
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(5));
        assertEquals(1,service.ends);assertEquals(1,service.starts);assertFalse(pilot.isActive("live"));
        assertTrue(pilot.message().contains("permission changed"));
    }
    @Test public void processRecreationDeliveryWithoutVisibleOptInCannotStartCapture(){
        SensorService service=new SensorService();installFake(service);
        sensorController=Robolectric.buildService(PilotSensorService.class).create();
        sensorController.get().onStartCommand(PilotSensorService.begin(app,"live"),0,1);
        shadowOf(Looper.getMainLooper()).idle();
        assertEquals(0,service.starts);assertEquals(0,service.ends);
    }
    @Test public void explicitMatchPauseSuspendsSensorsAndKeepsScoringState(){
        SensorService service=new SensorService();MatchSensorPilot pilot=installFake(service);
        startSensorThroughMenu();assertTrue(pilot.isActive("live"));
        app.action(TouchTargets.MENU);button("Current match").performClick();button("Resume match").performClick();
        app.action(TouchTargets.MENU);button("Current match").performClick();button("Pause match").performClick();
        shadowOf(Looper.getMainLooper()).idle();
        assertTrue(pilot.isActive("live"));assertFalse(pilot.isRecording("live"));assertEquals(0,service.ends);
        assertTrue(scores.getBoolean("match_paused",false));
        assertEquals(1,MatchBook.decode(scores.getString("match_book","")).current().game().blue());
    }
    @Test public void stepsOnlyStartsWithoutHeartRateOrNotificationsAndStopsOnReplacement(){
        SensorService service=new SensorService();service.supported=Collections.singleton(DataType.STEPS_TOTAL);
        MatchSensorPilot pilot=installWithoutGrant(service);
        pilot.wantHeart(false);pilot.wantSteps(true);
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions("android.permission.ACTIVITY_RECOGNITION");
        shadowOf(RuntimeEnvironment.getApplication()).denyPermissions("android.permission.BODY_SENSORS","android.permission.POST_NOTIFICATIONS");
        startSensorThroughMenu();
        assertTrue(pilot.isActive("live"));
        assertEquals(ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH,sensorController.get().getForegroundServiceType());
        assertEquals(Collections.singleton(DataType.STEPS_TOTAL),service.config.getDataTypes());
        app.action(TouchTargets.NEW);button("Create match").performClick();button("Replace & create match").performClick();
        shadowOf(Looper.getMainLooper()).idle();
        assertFalse(pilot.isActive("live"));assertEquals(1,service.ends);assertEquals(1,service.starts);
    }
    @Test public void nonresponsiveHealthStartIsBoundedAndNeverRetries(){
        SensorService service=new SensorService();service.noCapabilitiesResponse=true;
        MatchSensorPilot pilot=installFake(service);
        startSensorThroughMenu();assertTrue(pilot.isBusy());assertEquals(0,service.starts);
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(16));
        assertFalse(pilot.isBusy());assertEquals(0,service.starts);
        assertTrue(pilot.message().contains("did not confirm"));
        assertTrue(shadowOf(sensorController.get()).isStoppedBySelf());
    }
}
