package at.andrew.squashtap;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import androidx.health.services.client.*;
import androidx.health.services.client.data.*;
import com.google.common.util.concurrent.ListenableFuture;
import java.util.*;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Process-owned state used by an explicitly started health foreground service. */
final class MatchSensorPilot {
    private static final String HR="android.permission.BODY_SENSORS"; // Pilot targets API 34; Wear OS 6 legacy compatibility.
    private static final String STEPS="android.permission.ACTIVITY_RECOGNITION";
    private static final String PENDING="__owned_pending", ENABLED="__enabled", WANT_HR="__hr", WANT_STEPS="__steps", WANT_CALORIES="__calories";
    private static final int CAP=40;
    static final int PERMISSION_CODE=183;
    private static final long NONE=-1;
    private final Context context;
    private final SharedPreferences store;
    private final Set<Runnable> observers=new LinkedHashSet<>();
    private final Supplier<ExerciseClient> connect;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Executor dispatch=handler::post;
    private ExerciseClient client;
    private ExerciseUpdateCallback callback;
    private boolean starting, issued, active, launched, stopped, keep, heart, trackingSteps, trackingCalories, recovery;
    private boolean aggregateSteps, intervalSteps, desiredPause, platformPaused, controlPending;
    private boolean controlTargetPaused, controlAccepted, controlObserved;
    private long controlStartedAt, controlObservedAt;
    private Boolean stepCapable;
    private SensorManager counterManager;
    private Sensor counterSensor;
    private SensorEventListener counterListener;
    private boolean counterOnly, counterUnavailable, counterChecking;
    private long counterTotal, counterPrevious, counterTime;
    private long sessionEpoch;
    private String sessionZone="";
    private final List<Window> windows=new ArrayList<>();
    private Window openWindow;
    private boolean queuedFirstPoint;
    private String autoAttemptedId="", conflictId="", advisoryConflictId="", requestedConflictId="", messageId="";
    private int conflictCheck;
    private static final class Window {
        final long start;
        long end=NONE;
        Window(long start){this.start=start;}
    }
    private long end=NONE, bootEpoch;
    private int generation;
    private String id="", sport="", message="", queuedId;
    private MatchSensorSummary.Reading reading;
    private final List<Period> periods=new ArrayList<>();
    private boolean finished, startedBeforePlay;
    private final Runnable controlTimeout=()->{if(controlPending&&!stopped)stopWithReason("Health Services could not pause or resume this measurement.");};
    private final Runnable teardownTimeout=()->{if(stopped&&isBusy())reset();};
    private final Runnable startupTimeout=()->{
        if(starting){
            stopWithReason("Health Services did not confirm the start.");
            if(starting)reset(); // A pending ownership marker is deliberately retained for safe cleanup.
        }
    };
    private static final class Period {
        final int index;
        final MatchSensorSummary.Reading reading;
        long end=NONE;
        boolean uncertain, completed;
        Period(int index,long start){this.index=index;reading=new MatchSensorSummary.Reading(start,false);}
    }
    private final Runnable tick=new Runnable(){@Override public void run(){
        if(active){
            if(!measurementsAllowed())stopWithReason("Sensor permission changed. Measurement ended.");
            else if(SystemClock.elapsedRealtime()-reading.start>=MatchSensorSummary.MAX_MS)stopWithReason("The measurement time limit was reached.");
            else {if(counterOnly)checkCounterOwnership();notifyChanged();handler.postDelayed(this,5000);}
        }
    }};
    static MatchSensorPilot get(Context c){
        Context app=c.getApplicationContext();
        return app instanceof AppDiagnostics?((AppDiagnostics)app).matchSensors():new MatchSensorPilot(app,()->{});
    }
    MatchSensorPilot(Context context,Runnable observer){
        this(context,observer,()->HealthServices.getClient(context.getApplicationContext()).getExerciseClient());
    }
    MatchSensorPilot(Context context,Runnable observer,Supplier<ExerciseClient> connect){
        this.context=context.getApplicationContext();this.connect=connect;
        observers.add(observer);
        store=this.context.getSharedPreferences("pilot_match_sensors_v1",Context.MODE_PRIVATE);
    }
    void addObserver(Runnable observer){observers.add(observer);}
    void removeObserver(Runnable observer){observers.remove(observer);}
    private void notifyChanged(){for(Runnable observer:new ArrayList<>(observers))observer.run();}
    private boolean permitted(String name){return context.checkSelfPermission(name)==android.content.pm.PackageManager.PERMISSION_GRANTED;}
    private boolean measurementsAllowed(){return (!heart||permitted(HR))&&(!(trackingSteps||trackingCalories)||permitted(STEPS));}
    void requestAutoStart(Activity visibleScreen,MatchState match){requestAutoStart(visibleScreen,match,false);}
    void requestAutoStart(Activity visibleScreen,MatchState match,boolean firstPoint){
        if(!enabled()||disabledFor(match.id())||!selected()||!permitted()||match.id().equals(autoAttemptedId)||match.nextReady())return;
        requestStart(visibleScreen,match,firstPoint);
    }
    void requestStart(Activity visibleScreen,MatchState match){requestStart(visibleScreen,match,false);}
    private void requestStart(Activity visibleScreen,MatchState match,boolean firstPoint){
        if(isBusy()||queuedId!=null)return;
        messageId=match.id();
        if(!mayStart(match))return;
        autoAttemptedId=match.id();
        if(store.getBoolean(PENDING,false)){recover();serviceFailed("A previous sensor session is being checked. Try again later.");return;}
        queuedId=match.id();queuedFirstPoint=firstPoint;
        try{visibleScreen.startForegroundService(PilotSensorService.begin(context,queuedId));}
        catch(RuntimeException|LinkageError failure){
            queuedId=null;queuedFirstPoint=false;serviceFailed("The watch could not start the health service. Start it with Keep Score visible.");
        }
    }
    /** Null means the service was not armed by the visible match. Boolean carries first-point provenance. */
    Boolean takeStart(String match){
        if(queuedId==null||!queuedId.equals(match))return null;
        queuedId=null;
        boolean firstPoint=queuedFirstPoint;queuedFirstPoint=false;
        return firstPoint;
    }
    void serviceFailed(String detail){message=detail;notifyChanged();}
    boolean mayStart(MatchState match){
        if(match.complete()||match.hasEnteredSets()||disabledFor(match.id())||has(match.id()))return false;
        if(!enabled()||!selected()){serviceFailed("Enable measurement and choose a sensor in Settings.");return false;}
        if(!permitted()){serviceFailed(wantCalories()?"Allow physical activity for calorie estimates. Scoring is unchanged.":"No sensor permission. Scoring is unchanged.");return false;}
        return true;
    }
    private static final String SKIP_MATCH="__skip_match";
    boolean disabledFor(String match){return match!=null&&!match.isEmpty()&&match.equals(store.getString(SKIP_MATCH,""));}
    void disableFor(String match,boolean off){
        if(!enabled()||match==null||match.isEmpty())return;
        if(off)store.edit().putString(SKIP_MATCH,match).apply();
        else if(disabledFor(match))store.edit().remove(SKIP_MATCH).apply();
        if(off&&(match.equals(id)||match.equals(queuedId)))stop(false);
    }
    boolean enabled(){return store.getBoolean(ENABLED,false);}
    boolean wantHeart(){return store.getBoolean(WANT_HR,true);}
    boolean wantSteps(){return store.getBoolean(WANT_STEPS,true);}
    boolean wantCalories(){return store.getBoolean(WANT_CALORIES,false);}
    boolean selected(){return wantHeart()||wantSteps()||wantCalories();}
    void enabled(boolean value){store.edit().putBoolean(ENABLED,value).apply();if(!value)stop(true);}
    void wantHeart(boolean value){store.edit().putBoolean(WANT_HR,value).apply();stop(true);}
    void wantSteps(boolean value){store.edit().putBoolean(WANT_STEPS,value).apply();stop(true);}
    void wantCalories(boolean value){store.edit().putBoolean(WANT_CALORIES,value).apply();stop(true);}
    private static boolean reserved(String key){return key.startsWith("__");}
    String[] permissions(){
        List<String> needed=new ArrayList<>();
        if(enabled()&&wantHeart()&&!permitted(HR))needed.add(HR);
        if(enabled()&&(wantSteps()||wantCalories())&&!permitted(STEPS))needed.add(STEPS);
        return needed.toArray(new String[0]);
    }
    boolean permitted(){return wantHeart()&&permitted(HR)||(wantSteps()||wantCalories())&&permitted(STEPS);}
    boolean isBusy(){return starting||active||recovery;}
    boolean isActive(String match){return active&&!stopped&&id.equals(match);}
    boolean isRecording(String match){return isActive(match)&&!desiredPause&&!platformPaused&&openWindow!=null;}
    String message(){return message;}
    String message(String match){return match!=null&&match.equals(messageId)?message:"";}
    boolean workoutConflict(String match){return match!=null&&(match.equals(conflictId)||match.equals(advisoryConflictId));}
    void checkConflict(String match){
        if(!enabled()||!selected()||match==null||match.isEmpty()||isBusy())return;
        requestedConflictId=match;
        int check=++conflictCheck;
        try{
            ListenableFuture<ExerciseInfo> task=connect.get().getCurrentExerciseInfoAsync();
            task.addListener(()->{
                if(check!=conflictCheck||!match.equals(requestedConflictId)||isBusy())return;
                try{
                    int status=task.get().getExerciseTrackedStatus();
                    if(status==ExerciseTrackedStatus.OTHER_APP_IN_PROGRESS)advisoryConflictId=match;
                    else if(status==ExerciseTrackedStatus.NO_EXERCISE_IN_PROGRESS){
                        if(match.equals(advisoryConflictId))advisoryConflictId="";
                        if(match.equals(conflictId))conflictId="";
                    }
                    notifyChanged();
                }catch(Exception|LinkageError ignored){}
            },dispatch);
        }catch(RuntimeException|LinkageError ignored){}
    }
    MatchSensorSummary liveSummary(String match){
        return isActive(match)&&reading!=null?summarize(SystemClock.elapsedRealtime()):null;
    }
    SortedMap<Integer,Long> liveSetEnds(String match){
        SortedMap<Integer,Long> ends=new TreeMap<>();
        if(!isActive(match)||reading==null)return ends;
        for(Period period:periods)if(period.completed&&!period.uncertain&&period.end!=NONE&&period.index<=6){
            long offset=period.end-reading.start;
            if(offset>0)ends.put(period.index,offset);
        }
        return ends;
    }
    long liveStartedAt(String match){return isActive(match)?sessionEpoch:0;}
    String liveZoneId(String match){return isActive(match)?sessionZone:"";}
    String stepsStatus(String match){
        if(!enabled()||!wantSteps())return null;
        if(!permitted(STEPS))return "Allow physical activity for steps.";
        if(!id.equals(match))return null;
        if(counterSensor!=null){
            if(counterUnavailable)return "Watch step counter could not start.";
            if(isActive(match)&&reading.steps()<0)return "Watch step counter · waiting for a match reading.";
            if(isActive(match))return "Steps from the watch step counter.";
        }
        if(Boolean.FALSE.equals(stepCapable))return "Steps are not supported for this workout.";
        if(isActive(match)&&trackingSteps&&reading.steps()<0)return "Waiting for steps from the watch.";
        return null;
    }
    String live(String match){
        if(!isRecording(match)||!heart)return "";
        int bpm=reading.current(SystemClock.elapsedRealtime(),openWindow.start);
        return bpm==0?(!reading.hasPulse()?"HR …":"HR —"):"♥ "+bpm+" bpm";
    }
    static final class FreshPulse {
        final int bpm;
        final long sampledAtMs;
        FreshPulse(int bpm,long sampledAtMs){this.bpm=bpm;this.sampledAtMs=sampledAtMs;}
    }
    FreshPulse freshPulse(String match){
        if(!enabled()||!wantHeart()||!heart||!isRecording(match)||!measurementsAllowed())return null;
        long now=SystemClock.elapsedRealtime(), wall=System.currentTimeMillis();
        int bpm=reading.current(now,openWindow.start);
        // Sensor freshness is monotonic. Do not publish if the wall clock moved since recording started.
        if(bpm<=0||bootEpoch<=0||Math.abs((wall-now)-bootEpoch)>5_000L)return null;
        return new FreshPulse(bpm,bootEpoch+reading.currentTime());
    }
    double liveCalories(String match){
        return isActive(match)?reading.summarize(SystemClock.elapsedRealtime()).calories:MatchSensorSummary.CALORIES_NOT_REQUESTED;
    }
    boolean liveSteps(String match){return isActive(match)&&trackingSteps;}
    boolean has(String match){return store.contains(match);}
    void delete(String match){if(id.equals(match))keep=false;store.edit().remove(match).apply();}
    void erase(){keep=false;SharedPreferences.Editor editor=store.edit();for(String key:store.getAll().keySet())if(!reserved(key))editor.remove(key);editor.apply();}
    void recover(){
        if(!store.getBoolean(PENDING,false)||isBusy())return;
        try{
            recovery=true;client=connect.get();
            dispatch(client.getCurrentExerciseInfoAsync(),info->{
                int status=info.getExerciseTrackedStatus();
                if(status!=ExerciseTrackedStatus.OWNED_EXERCISE_IN_PROGRESS){
                    if(status==ExerciseTrackedStatus.NO_EXERCISE_IN_PROGRESS||status==ExerciseTrackedStatus.OTHER_APP_IN_PROGRESS)clearPending();
                    recovery=false;return;
                }
                dispatch(client.endExerciseAsync(),ignored->{clearPending();recovery=false;},()->{recovery=false;});
            },()->{recovery=false;});
        }catch(RuntimeException|LinkageError failure){recovery=false;}
    }
    void start(MatchState match,boolean firstPoint,Runnable started){
        if(isBusy())return;
        messageId=match.id();
        if(!mayStart(match))return;
        if(store.getBoolean(PENDING,false)){recover();message="A previous sensor session is being checked. Try again later.";notifyChanged();return;}
        generation++;conflictCheck++;id=match.id();messageId=id;sport=match.format().sport;finished=false;
        startedBeforePlay=!match.hasPoints()||firstPoint&&match.gameCount()==1&&match.game().rallies()==1;
        periods.clear();windows.clear();openWindow=null;end=NONE;stepCapable=null;
        counterSensor=null;counterManager=null;counterOnly=counterUnavailable=counterChecking=false;
        counterTotal=0;sessionEpoch=0;sessionZone="";
        desiredPause=match.nextReady();platformPaused=controlPending=false;
        stopped=issued=active=launched=false;keep=true;starting=true;message="Checking watch sensors…";notifyChanged();handler.postDelayed(startupTimeout,15000);
        try{
            client=connect.get();
            dispatch(client.getCapabilitiesAsync(),caps->{
                if(stopped){reset();return;}
                try{
                    ExerciseType type=type(sport,caps);
                    Set<DataType<?,?>> supported=type==null?Collections.emptySet():caps.getExerciseTypeCapabilities(type).getSupportedDataTypes();
                    Set<DataType<?,?>> metrics=new HashSet<>();
                    heart=wantHeart()&&permitted(HR)&&supported.contains(DataType.HEART_RATE_BPM);
                    stepCapable=supported.contains(DataType.STEPS_TOTAL)||supported.contains(DataType.STEPS);
                    trackingSteps=wantSteps()&&permitted(STEPS)&&stepCapable;
                    aggregateSteps=trackingSteps&&supported.contains(DataType.STEPS_TOTAL);
                    intervalSteps=trackingSteps&&supported.contains(DataType.STEPS);
                    if(wantSteps()&&permitted(STEPS)&&!stepCapable){
                        try{
                            counterManager=context.getSystemService(SensorManager.class);
                            counterSensor=counterManager==null?null:counterManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
                        }catch(RuntimeException ignored){counterSensor=null;}
                        trackingSteps=counterSensor!=null;
                    }
                    trackingCalories=wantCalories()&&permitted(STEPS)&&supported.contains(DataType.CALORIES_TOTAL);
                    if(heart)metrics.add(DataType.HEART_RATE_BPM);
                    if(aggregateSteps)metrics.add(DataType.STEPS_TOTAL);
                    if(intervalSteps)metrics.add(DataType.STEPS);
                    if(trackingCalories)metrics.add(DataType.CALORIES_TOTAL);
                    if(metrics.isEmpty()&&counterSensor!=null){counterOnly=true;checkBeforeStart(null,match,started);return;}
                    if(metrics.isEmpty()){fail(wantCalories()&&!wantHeart()&&!wantSteps()?"Calorie estimates are unavailable for this exercise.":"The watch does not support the allowed sensors.");return;}
                    ExerciseConfig config=new ExerciseConfig.Builder(type).setIsAutoPauseAndResumeEnabled(false).setIsGpsEnabled(false).setDataTypes(metrics).build();
                    callback=new ExerciseUpdateCallback(){
                        @Override public void onRegistered(){if(callback==this)checkBeforeStart(config,match,started);}
                        @Override public void onRegistrationFailed(Throwable e){if(callback==this)fail("Health Services could not start.");}
                        @Override public void onExerciseUpdateReceived(ExerciseUpdate update){if(callback==this)receive(update);}
                        @Override public void onLapSummaryReceived(ExerciseLapSummary ignored){}
                        @Override public void onAvailabilityChanged(DataType<?,?> kind,Availability availability){}
                    };
                    client.setUpdateCallback(dispatch,callback);
                }catch(RuntimeException|LinkageError e){fail("Health Services is not available on this watch.");}
            },()->fail("Health Services is not available on this watch."));
        }catch(RuntimeException|LinkageError e){fail("Health Services is not available on this watch.");}
    }
    private void checkBeforeStart(ExerciseConfig config, MatchState match, Runnable started){
        try{
            dispatch(client.getCurrentExerciseInfoAsync(),info->{
                if(stopped){reset();return;}
                int status=info.getExerciseTrackedStatus();
                if(status==ExerciseTrackedStatus.OTHER_APP_IN_PROGRESS){
                    conflictId=id;fail("A workout is already active. End it in its own app first.");return;
                }
                if(status!=ExerciseTrackedStatus.NO_EXERCISE_IN_PROGRESS){fail("A workout is already active. End it in its own app first.");return;}
                conflictId=advisoryConflictId="";
                if(!counterOnly&&!store.edit().putBoolean(PENDING,true).commit()){fail("The watch could not save this measurement.");return;}
                issued=!counterOnly;
                try{
                    reading=new MatchSensorSummary.Reading(SystemClock.elapsedRealtime());
                    if(wantCalories())reading.expectCalories();
                    sessionEpoch=System.currentTimeMillis();
                    sessionZone=java.time.ZoneId.systemDefault().getId();
                    bootEpoch=sessionEpoch-reading.start;
                    if(!desiredPause)openWindow(reading.start);
                    if(counterOnly&&counterUnavailable){fail("Watch step counter could not start.");return;}
                    if(!match.nextReady()){
                        Period period=new Period(match.gameCount()-1,reading.start);
                        periods.add(period);
                    }
                    if(counterOnly){
                        handler.removeCallbacks(startupTimeout);starting=false;launched=active=true;
                        message="Recording. The watch can dim while you play.";syncPause();
                        handler.post(tick);notifyChanged();started.run();return;
                    }
                    dispatch(client.startExerciseAsync(config),unused->{
                        handler.removeCallbacks(startupTimeout);starting=false;launched=true;
                        if(stopped){endOwned();return;}
                        active=true;message="Recording. The watch can dim while you play.";
                        syncPause();
                        handler.post(tick);notifyChanged();started.run();
                    },()->{clearPending();fail("Health Services could not start.");});
                }catch(RuntimeException|LinkageError e){clearPending();fail("Health Services could not start.");}
            },()->fail("Workout ownership could not be checked. Nothing started."));
        }catch(RuntimeException|LinkageError e){fail("Workout ownership could not be checked. Nothing started.");}
    }
    private ExerciseType type(String sport,ExerciseCapabilities caps){
        ExerciseType preferred;
        switch(sport){
            case "squash":preferred=ExerciseType.SQUASH;break;
            case "badminton":preferred=ExerciseType.BADMINTON;break;
            case "table-tennis":preferred=ExerciseType.TABLE_TENNIS;break;
            case "tennis":preferred=ExerciseType.TENNIS;break;
            default:preferred=ExerciseType.WORKOUT;
        }
        Set<ExerciseType> types=caps.getSupportedExerciseTypes();
        ExerciseType workout=ExerciseType.WORKOUT;
        if(!types.contains(preferred))return types.contains(workout)?workout:null;
        if(preferred!=workout&&types.contains(workout)&&sensorCount(caps,workout)>sensorCount(caps,preferred))return workout;
        return preferred;
    }
    private int sensorCount(ExerciseCapabilities caps,ExerciseType type){
        Set<DataType<?,?>> supported=caps.getExerciseTypeCapabilities(type).getSupportedDataTypes();
        return (wantHeart()&&permitted(HR)&&supported.contains(DataType.HEART_RATE_BPM)?1:0)
            +(wantSteps()&&permitted(STEPS)&&(supported.contains(DataType.STEPS_TOTAL)||supported.contains(DataType.STEPS))?1:0)
            +(wantCalories()&&permitted(STEPS)&&supported.contains(DataType.CALORIES_TOTAL)?1:0);
    }
    void matchChanged(MatchState match,boolean local,boolean paused){
        if(queuedId!=null&&(!local||paused||!queuedId.equals(match.id())||match.complete()||match.hasEnteredSets())){
            if(queuedId.equals(autoAttemptedId))autoAttemptedId="";
            queuedId=null;queuedFirstPoint=false;
        }
        if(!starting&&!active)return;
        if(!id.equals(match.id())||!local){stop(false);return;}
        if(match.hasEnteredSets()){stop(false);return;}
        if(match.complete()){finished=startedBeforePlay&&!match.retired();closePeriod(SystemClock.elapsedRealtime(),!match.retired(),match.gameCount()-1);stop(true);return;}
        long now=SystemClock.elapsedRealtime();
        boolean pause=paused||match.nextReady();
        if(pause!=desiredPause){
            desiredPause=pause;
            if(pause)closeWindow(now);
            syncPause();
        }
        if(reading==null||stopped)return;
        int index=match.gameCount()-1;
        Period last=periods.isEmpty()?null:periods.get(periods.size()-1);
        if(last!=null&&last.index>index){
            closePeriod(now);
            for(Period period:periods)if(period.index>=index)period.uncertain=true;
        }else if(last!=null&&last.index==index&&last.end!=NONE&&!match.nextReady()){
            // Undo reopened a finished set. The gap cannot reliably be assigned.
            last.uncertain=true;
        }else if(!match.nextReady()&&(last==null||last.index!=index)){
            closePeriod(now);
            if(periods.size()<12)periods.add(new Period(index,now));
        }else if(match.nextReady())closePeriod(now,true,index);
    }
    private void openWindow(long now){
        if(openWindow!=null)return;
        if(windows.size()>=512){stopWithReason("The measurement time limit was reached.");return;}
        openWindow=new Window(now);windows.add(openWindow);
        registerStepCounter();
    }
    private void closeWindow(long now){
        if(openWindow!=null){openWindow.end=now;openWindow=null;}
        unregisterStepCounter();
    }
    private void registerStepCounter(){
        if(counterSensor==null||counterManager==null||!permitted(STEPS)||counterListener!=null)return;
        Window window=openWindow;
        counterPrevious=counterTime=NONE;counterUnavailable=false;
        counterListener=new SensorEventListener(){
            @Override public void onAccuracyChanged(Sensor sensor,int accuracy){}
            @Override public void onSensorChanged(SensorEvent event){
                if(counterListener!=this||window!=openWindow||!active||stopped||!permitted(STEPS)||event.values.length==0)return;
                long stamp=event.timestamp/1_000_000L,now=SystemClock.elapsedRealtime();
                float raw=event.values[0];
                if(stamp<window.start||stamp>now||stamp<=counterTime||!Float.isFinite(raw)||raw<0)return;
                long value=(long)raw,prior=counterPrevious;
                counterPrevious=value;counterTime=stamp;
                // The first valid counter after each start/resume is a baseline, never a match count.
                if(prior<0||value<prior)return;
                long delta=value-prior;
                if(delta>100_000-counterTotal)return;
                counterTotal+=delta;
                reading.steps(stamp,counterTotal,now,windows.size()-1);
                notifyChanged();
            }
        };
        try{counterUnavailable=!counterManager.registerListener(counterListener,counterSensor,SensorManager.SENSOR_DELAY_NORMAL,handler);}
        catch(RuntimeException failure){counterUnavailable=true;}
        if(counterUnavailable)unregisterStepCounter();
    }
    private void unregisterStepCounter(){
        SensorEventListener previous=counterListener;counterListener=null;
        if(previous!=null&&counterManager!=null)try{counterManager.unregisterListener(previous);}catch(RuntimeException ignored){}
    }
    private void checkCounterOwnership(){
        if(counterChecking||stopped)return;
        counterChecking=true;
        try{
            dispatch(client.getCurrentExerciseInfoAsync(),info->{
                counterChecking=false;
                if(info.getExerciseTrackedStatus()==ExerciseTrackedStatus.OTHER_APP_IN_PROGRESS){
                    conflictId=id;stopWithReason("Another workout ended this measurement.");
                }else if(info.getExerciseTrackedStatus()!=ExerciseTrackedStatus.NO_EXERCISE_IN_PROGRESS)
                    stopWithReason("Workout ownership could not be checked. Measurement ended.");
            },()->{counterChecking=false;stopWithReason("Workout ownership could not be checked. Measurement ended.");});
        }catch(RuntimeException|LinkageError failure){
            counterChecking=false;stopWithReason("Workout ownership could not be checked. Measurement ended.");
        }
    }
    private int segmentAt(long start,long time){
        for(int i=windows.size()-1;i>=0;i--){
            Window w=windows.get(i);
            if(time<w.start)continue;
            return start>=w.start&&(w.end==NONE||time<w.end)?i:-1;
        }
        return -1;
    }
    private MatchSensorSummary summarize(long until){
        long activeMillis=0;
        for(Window window:windows)activeMillis+=Math.max(0,(window.end==NONE?until:window.end)-window.start);
        return reading.summarize(until,activeMillis);
    }
    private void syncPause(){
        if(!active||stopped||controlPending)return;
        if(counterOnly){
            platformPaused=desiredPause;
            if(!desiredPause){openWindow(SystemClock.elapsedRealtime());if(counterUnavailable)stopWithReason("Watch step counter could not start.");}
            return;
        }
        if(platformPaused==desiredPause){
            if(!desiredPause)openWindow(SystemClock.elapsedRealtime());
            return;
        }
        boolean pause=desiredPause;
        controlPending=true;controlTargetPaused=pause;controlAccepted=controlObserved=false;
        controlStartedAt=SystemClock.elapsedRealtime();
        handler.postDelayed(controlTimeout,8000);
        message=pause?"Measurement paused for the break.":"Resuming measurement…";
        notifyChanged();
        try{
            dispatch(pause?client.pauseExerciseAsync():client.resumeExerciseAsync(),ignored->{
                if(stopped)return;
                controlAccepted=true;finishControl();
            },()->stopWithReason("Health Services could not pause or resume this measurement."));
        }catch(RuntimeException|LinkageError failure){stopWithReason("Health Services could not pause or resume this measurement.");}
    }
    private void observeControl(ExerciseState state,long time){
        if(!controlPending||stopped||controlObserved||time<controlStartedAt)return;
        if(controlTargetPaused?!state.isPaused():state!=ExerciseState.ACTIVE)return;
        controlObserved=true;controlObservedAt=Math.min(time,SystemClock.elapsedRealtime());
        // This callback can arrive just before the command-future listener. Preserve any valid readings in it.
        if(!controlTargetPaused&&!desiredPause)openWindow(controlObservedAt);
        finishControl();
    }
    private void finishControl(){
        if(stopped||!controlPending||!controlAccepted||!controlObserved)return;
        handler.removeCallbacks(controlTimeout);controlPending=false;platformPaused=controlTargetPaused;
        if(!platformPaused&&!desiredPause){
            openWindow(controlObservedAt);
            if(stopped)return;
            message="Recording. The watch can dim while you play.";
        }
        syncPause();notifyChanged();
    }
    private void closePeriod(long now){closePeriod(now,false,-1);}
    private void closePeriod(long now,boolean completed,int index){
        if(periods.isEmpty())return;
        Period p=periods.get(periods.size()-1);
        if(p.end==NONE){p.end=now;p.completed=completed&&p.index==index;}
    }
    void stop(boolean keep){stop(keep,"Sensor session ended. Scoring is unchanged.");}
    private void stopWithReason(String reason){stop(true,reason);}
    private void stop(boolean keep,String reason){
        queuedId=null;queuedFirstPoint=false;
        if(!starting&&!active)return;
        this.keep&=keep;
        if(stopped)return;
        stopped=true;end=SystemClock.elapsedRealtime();closePeriod(end);closeWindow(end);handler.postDelayed(teardownTimeout,10000);
        message=reason;notifyChanged();
        if(active){save();if(counterOnly)reset();else endOwned();}
        else if(!issued)reset();
    }
    private void endOwned(){
        try{
            dispatch(client.endExerciseAsync(),ignored->{
                // Give the final batched update a short opportunity to arrive.
                int attempt=generation;
                handler.postDelayed(()->{if(generation==attempt&&stopped&&issued){clearPending();save();reset();}},2000);
            },()->{save();reset();});
        }catch(RuntimeException|LinkageError e){save();reset();}
    }
    private void receive(ExerciseUpdate update){
        if(!issued||reading==null)return;
        if(active&&!stopped&&!measurementsAllowed()){stopWithReason("Sensor permission changed. Measurement ended.");return;}
        if(active&&!stopped&&SystemClock.elapsedRealtime()-reading.start>=MatchSensorSummary.MAX_MS){stopWithReason("The measurement time limit was reached.");return;}
        long until=end==NONE?SystemClock.elapsedRealtime():end;
        ExerciseState state=update.getExerciseStateInfo().getState();
        observeControl(state,update.getUpdateDurationFromBoot().toMillis());
        if(measurementsAllowed()&&(active||state.equals(ExerciseState.ACTIVE)||state.isEnded()||state.isEnding())){
            DataPointContainer metrics=update.getLatestMetrics();
            if(heart){
                List<SampleDataPoint<Double>> samples=new ArrayList<>(metrics.getData(DataType.HEART_RATE_BPM));
                samples.sort(Comparator.comparingLong(p->p.getTimeDurationFromBoot().toMillis()));
                for(SampleDataPoint<Double> p:samples){
                    long time=p.getTimeDurationFromBoot().toMillis();double value=p.getValue();
                    int segment=segmentAt(time,time);
                    if(segment<0)continue; // Delayed deliveries are judged on capture time, not UI state.
                    reading.pulse(time,value,until,segment);
                    for(Period period:periods)if(!period.uncertain&&(period.end==NONE||time<period.end))period.reading.pulse(time,value,until);
                }
            }
            if(aggregateSteps){
                CumulativeDataPoint<Long> p=metrics.getData(DataType.STEPS_TOTAL);
                if(p!=null){
                    long time=p.getEnd().toEpochMilli()-bootEpoch;int segment=segmentAt(time,time);
                    if(segment>=0)reading.steps(time,p.getTotal(),until,segment);
                }
            }
            if(intervalSteps){
                List<IntervalDataPoint<Long>> samples=new ArrayList<>(metrics.getData(DataType.STEPS));
                samples.sort(Comparator.comparingLong(p->p.getEndDurationFromBoot().toMillis()));
                for(IntervalDataPoint<Long> p:samples){
                    long from=p.getStartDurationFromBoot().toMillis(),time=p.getEndDurationFromBoot().toMillis();
                    int segment=segmentAt(from,time);
                    if(segment>=0)reading.stepDelta(from,time,p.getValue(),until,segment);
                }
            }
            if(trackingCalories){
                CumulativeDataPoint<Double> p=metrics.getData(DataType.CALORIES_TOTAL);
                if(p!=null){
                    long time=p.getEnd().toEpochMilli()-bootEpoch;int segment=segmentAt(time,time);
                    if(segment>=0)reading.calories(time,p.getTotal(),until,segment);
                }
            }
        }
        if(state.isEnded()){
            if(end==NONE){
                end=until;closePeriod(end);closeWindow(end);
                int reason=update.getExerciseStateInfo().getEndReason();
                if(reason==ExerciseEndReason.AUTO_END_SUPERSEDED)conflictId=id;
                message=reason==ExerciseEndReason.AUTO_END_SUPERSEDED?"Another workout ended this measurement.":
                    reason==ExerciseEndReason.AUTO_END_PERMISSION_LOST?"Sensor permission changed. Measurement ended.":"Watch ended the sensor session.";
            }
            clearPending();save();reset();
        }else notifyChanged();
    }
    private void save(){
        if(!keep||!launched||reading==null||end==NONE)return;
        MatchSensorSummary summary=summarize(end);
        StringBuilder payload=new StringBuilder(sport+";"+System.currentTimeMillis()+","+sessionEpoch+","+sessionZone+";"+finished+";"+summary.encode());
        // Store only score-confirmed end times, never a manual pause or an ambiguous Undo.
        SortedMap<Integer,Long> ends=new TreeMap<>();
        for(Period period:periods)if(!period.uncertain&&period.end!=NONE){
            payload.append(';').append(period.index).append('=').append(period.reading.summarize(period.end).encode());
            long offset=period.end-reading.start;
            if(period.completed&&offset>0&&offset<=summary.millis&&period.index<=6)ends.put(period.index,offset);
        }
        String markers=MatchVitalTimeline.encodeEnds(ends);
        if(!markers.isEmpty())payload.append(';').append(markers);
        SharedPreferences.Editor editor=store.edit();
        List<String> older=new ArrayList<>();
        for(String key:store.getAll().keySet())if(!reserved(key)&&!key.equals(id))older.add(key);
        older.sort(Comparator.comparingLong(this::savedAt));
        while(older.size()>=CAP)editor.remove(older.remove(0));
        editor.putString(id,payload.toString()).apply();
    }
    private long savedAt(String key){
        try{return Long.parseLong(store.getString(key,"").split(";",3)[1].split(",",2)[0]);}
        catch(RuntimeException e){return 0;}
    }
    static final class Report {
        final MatchSensorSummary totals; final boolean finished; final SortedMap<Integer,MatchSensorSummary> sets;
        final long startedAt; final String zoneId; final SortedMap<Integer,Long> setEnds;
        Report(MatchSensorSummary totals,boolean finished,SortedMap<Integer,MatchSensorSummary> sets,long startedAt,String zoneId,
                SortedMap<Integer,Long> setEnds){
            this.totals=totals;this.finished=finished;this.sets=sets;this.startedAt=startedAt;this.zoneId=zoneId;this.setEnds=setEnds;
        }
    }
    Report report(String match){
        String[] parts=store.getString(match,"").split(";");
        if(parts.length<4||parts.length>16)return null;
        MatchSensorSummary summary=MatchSensorSummary.parse(parts[3]);
        if(summary==null)return null;
        SortedMap<Integer,MatchSensorSummary> sets=new TreeMap<>();
        SortedMap<Integer,Long> ends=java.util.Collections.emptySortedMap();
        for(int i=4;i<parts.length;i++){
            if(parts[i].startsWith("ends=")){ends=MatchVitalTimeline.parseEnds(parts[i],summary.millis);continue;}
            String[] row=parts[i].split("=",2);
            if(row.length!=2||!row[0].matches("[0-6]"))continue;
            MatchSensorSummary part=MatchSensorSummary.parse(row[1]);
            if(part!=null)sets.put(Integer.parseInt(row[0]),part);
        }
        long startedAt=0;String zoneId="";
        String[] times=parts[1].split(",",-1);
        if(times.length==3)try{
            long stamp=Long.parseLong(times[1]);
            if(stamp>0){zoneId=java.time.ZoneId.of(times[2]).getId();startedAt=stamp;}
        }catch(RuntimeException ignored){}
        return new Report(summary,Boolean.parseBoolean(parts[2]),sets,startedAt,zoneId,ends);
    }
    int[] baseline(String match, String sport){
        List<Integer> values=new ArrayList<>();
        long cutoff=savedAt(match);
        for(String key:store.getAll().keySet()){
            if(reserved(key)||key.equals(match)||savedAt(key)>=cutoff)continue;
            String value=store.getString(key,"");
            if(!value.startsWith(sport+";"))continue;
            Report previous=report(key);
            if(previous!=null&&previous.finished&&previous.totals.reliable())values.add(previous.totals.average);
        }
        return MatchSensorSummary.range(values);
    }
    private void fail(String text){message=text;reset();}
    private void clearPending(){store.edit().remove(PENDING).apply();}
    private void reset(){
        handler.removeCallbacks(tick);handler.removeCallbacks(startupTimeout);handler.removeCallbacks(teardownTimeout);handler.removeCallbacks(controlTimeout);
        unregisterStepCounter();
        ExerciseUpdateCallback old=callback;callback=null;
        if(old!=null)try{client.clearUpdateCallbackAsync(old);}catch(RuntimeException|LinkageError ignored){}
        generation++;starting=issued=active=false;reading=null;periods.clear();windows.clear();openWindow=null;notifyChanged();
    }
    private <T> void dispatch(ListenableFuture<T> task, Consumer<T> success,Runnable failure){
        int attempt=generation;
        task.addListener(()->{
            if(attempt!=generation)return;
            final T value;
            try{value=task.get();}catch(Exception|LinkageError e){failure.run();return;}
            success.accept(value);
        },dispatch);
    }
}
