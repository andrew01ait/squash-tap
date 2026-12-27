package at.andrew.squashtap;

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.EditText;
import android.widget.NumberPicker;
import android.widget.ProgressBar;
import android.view.WindowManager;
import android.view.KeyEvent;
import android.content.pm.PackageManager;
import androidx.wear.widget.SwipeDismissFrameLayout;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.LifecycleRegistry;
import androidx.wear.ambient.AmbientLifecycleObserver;
import androidx.wear.ambient.AmbientLifecycleObserverKt;
import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BiConsumer;

public final class MainActivity extends Activity implements ScoreView.Actions,LifecycleOwner {
    private SharedPreferences preferences;
    private WatchLanguage ui;
    String tr(String label){return ui.text(label);}
    private MatchBook book;
    private OpponentDirectory opponents;
    private String filterOpponent,filterEvent;
    private boolean sortResultsByEvent;
    private LocalDate filterFrom,filterTo;
    private EditText nameInput;
    private TransferClient.Session transfer;
    private boolean transferBusy;
    private ScoreView counter;
    private MatchRooms rooms;
    WatchNfc nfc;
    private UpdateClient updater;
    private LiveScoreClient live;private TextView liveText;private String livePanelState="";
    private UpdatePolicy latest;
    private final ExecutorService tasks=Executors.newSingleThreadExecutor();
    private boolean checking,downloading;
    private String updateStatus="Tap Check for updates to contact the release website.";
    private Dialog panel;
    private TextView updateText;
    private ProgressBar updateBar, updateSpinner;
    private int updatePercent = -1;
    private boolean updatePanel;
    private String panelPage="Scoreboard";
    private MenuLocation location;
    private enum ButtonKind {
        PRIMARY, PRIMARY_LINK, NAVIGATION, SECONDARY, CHOICE, PLAYER_LINK, PLAYER_CHOICE, DELETE, BACK, RESULT_TOOL, TILE
    }
    static final ColorStateList MENU_CONTROL_TEXT=MenuSection.text(0xffeeeeee,0xff898989);
    private static final ColorStateList PRIMARY_TEXT=MenuSection.text(0xff191919,0xff252525);
    private static final ColorStateList FILLED_TEXT=MenuSection.text(Color.WHITE,0xffc7c7c7);
    private static final ColorStateList PRIMARY_FILL=MenuSection.filled(0xffdedede);
    private static final ColorStateList DANGER_FILL=MenuSection.filled(0xffa32c46);
    private static final ColorStateList SECONDARY_FILL=MenuSection.filled(0xff262626);
    private static final ColorStateList BACK_FILL=MenuSection.states(Color.TRANSPARENT,0xff272727,Color.TRANSPARENT);
    private static final int MENU_CONTROL_BORDER=0xff838383, MENU_CARD_SURFACE=0xff202020;
    private enum PanelTitle { STANDARD, PLAYER_NAME, CUSTOM }
    private static final int MENU_SURFACE=0xff080d17, ROW_RADIUS_DP=15, ROW_GAP_DP=5;
    private boolean sharedArea,scoreMenu;
    private boolean panelShortcut;
    private static final String NOTIFICATION_PERMISSION="android.permission.POST_NOTIFICATIONS";
    private static final String NOTIFICATION_ASKED="asked_match_notification";
    private static final int SETTINGS_NOTIFICATION_REQUEST=71, SETUP_NOTIFICATION_REQUEST=72;
    private Runnable pendingMatchNotifications;
    private MatchSensorPilot matchSensors;
    private final Runnable sensorObserver=()->{refreshPilotSensors();refreshSharedVitals();};
    private android.app.Dialog sensorRequestedFrom;
    private TextView pilotStatus,pilotCurrent;
    private LinearLayout pilotTimelinePanel;
    private PilotSensorChartView[] pilotCharts;
    private PilotVitalProfile pilotLiveProfile;
    private android.app.Dialog pilotCurrentPanel;
    private android.app.Dialog pilotPanel;
    private Runnable playersReturn=this::showMenu,settingsReturn=this::showMenu,matchControlsReturn=this::showMenu;
    private String matchControlsReturnLabel="Back to Menu";
    private String playersReturnLabel="Back to Menu",settingsReturnLabel="Back to Menu";
    private String newMatchOpponent="",newMatchEvent="";
    private int newMatchBestOf=3,resultsPage;
    private boolean sportMenuFromSelector;
    private String selectedSport="squash",newMatchPartner="",newMatchOther="";
    private MatchFormat newMatchFormat=MatchFormat.squash();
    private int manualEditingIndex=-1;
    private int filterMode=-1,newFirstServer=-1,newFirstReceiver=-1;
    private Runnable newMatchReturn=this::closePanel;
    private Runnable newMatchCreated=this::closePanel;
    private String newMatchCreateLabel;
    private Runnable resultsReturn=this::showMenu;
    private String resultsReturnLabel="Back to Menu";
    private ManualMatchEntry manualMatch;
    private Runnable pastMatchReturn=()->showResults(resultsPage);
    private LocalDate manualDate;
    private Runnable transferReturn=()->showResults(resultsPage);
    private String transferReturnLabel="Back to Results",transferView="results";
    private boolean transferFiltered;private String transferResultId="";
    private boolean transferSnapshotFiltered,transferSnapshotBackup;
    private ScrollView panelScroll;
    private String panelScrollKey;
    private final java.util.LinkedHashMap<String,Integer> scrollPositions=new java.util.LinkedHashMap<>();
    private boolean resumed,ambient;
    private ScoreSpeech speech;
    private final android.os.Handler reviewTimer = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable reviewDeadline = this::checkFinishedReview;
    private final LifecycleRegistry lifecycle=new LifecycleRegistry(this);
    private AmbientLifecycleObserver ambientObserver;
    private boolean ambientUnavailable;private String widgetSignature="";
    @Override public Lifecycle getLifecycle(){return lifecycle;}

    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        ui=WatchLanguage.get(this);
        speech = new ScoreSpeech(this, () -> android.widget.Toast.makeText(this,
                tr("Spoken scores need an installed watch voice for the selected language."), android.widget.Toast.LENGTH_LONG).show());
        nfc=new WatchNfc(this);
        preferences=getSharedPreferences("squash",MODE_PRIVATE);live=LiveScoreClient.get(this);live.listener(this::onLiveStatusChanged);
        String savedBook=preferences.getString("match_book",null);
        try{book=savedBook==null?MatchBook.migrateLegacy(UUID.randomUUID().toString(),preferences.getString("score","1|")):MatchBook.decode(savedBook);}
        catch(Exception damaged){
            if(savedBook!=null)preferences.edit().putString("match_book_recovery",savedBook).commit();
            int fallbackBest=preferences.getInt("last_best_of",3);book=new MatchBook(new MatchState(UUID.randomUUID().toString(),fallbackBest==5?5:3));
            preferences.edit().putString("diagnostic","Saved match data could not be read. A recovery copy was retained; do not clear app data.").apply();
        }
        if(savedBook!=null&&savedBook.startsWith("B1:")&&!preferences.contains("match_book_v1_backup"))preferences.edit().putString("match_book_v1_backup",savedBook).commit();
        if(savedBook!=null&&savedBook.startsWith("B2:")&&!preferences.contains("match_book_v2_backup"))preferences.edit().putString("match_book_v2_backup",savedBook).commit();
        if(savedBook!=null&&savedBook.startsWith("B4:")&&!preferences.contains("match_book_v4_backup"))preferences.edit().putString("match_book_v4_backup",savedBook).commit();
        if(savedBook!=null&&savedBook.startsWith("B3:")&&!preferences.contains("match_book_v3_backup"))preferences.edit().putString("match_book_v3_backup",savedBook).commit();
        if(preferences.getString("opponent_book","").startsWith("O1:")&&!preferences.contains("opponent_book_v1_backup"))preferences.edit().putString("opponent_book_v1_backup",preferences.getString("opponent_book","")).commit();
        try{opponents=OpponentDirectory.decode(preferences.getString("opponent_book",null));}catch(Exception damaged){preferences.edit().putString("opponent_book_recovery",preferences.getString("opponent_book","")).putString("diagnostic","Saved opponent data could not be read. A recovery copy was retained.").commit();opponents=new OpponentDirectory();}
        persistScore();counter=new ScoreView(this,book.current(),this);setContentView(counter);rooms=new MatchRooms(this);matchSensors=MatchSensorPilot.get(this);
        lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_CREATE);
        AppDiagnostics.record(this,"Activity create");
        if(!BuildConfig.PLAY_DISTRIBUTION)updater=new UpdateClient(this);
        updateStatus=BuildConfig.PLAY_DISTRIBUTION?"Updates are managed by Google Play.":preferences.getString("update_status",updateStatus);
        selectedSport=preferences.getString("selected_sport",book.current().format().sport);if(!java.util.Arrays.asList(MatchFormat.SPORTS).contains(selectedSport))selectedSport="squash";
        if(sportLocked())selectedSport=book.current().format().sport;
        if(rooms.readOnly()){updateDisplay();if(rooms.finalScore())rooms.menu();return;}
        if(!handleWidgetIntent(getIntent())&&Intent.ACTION_MAIN.equals(getIntent().getAction()))openStart();
    }
    private boolean handleWidgetIntent(Intent intent){
        String route=intent==null?null:intent.getStringExtra("keep_score_widget");if(route==null)return false;
        intent.removeExtra("keep_score_widget");
        if(rooms!=null&&rooms.readOnly()){
            if(rooms.finalScore()||rooms.displayed()==null)rooms.menu();else closePanel();
            return true;
        }
        if(!"match".equals(route)&&sportLocked())showSports();else openStart();return true;
    }
    private void updateAmbientSession(boolean ongoing){
        if(!ongoing){
            AmbientLifecycleObserver previous=ambientObserver;ambientObserver=null;
            if(previous!=null){
                lifecycle.removeObserver(previous);
                if(lifecycle.getCurrentState().isAtLeast(Lifecycle.State.RESUMED))previous.onPause(this);
                if(lifecycle.getCurrentState().isAtLeast(Lifecycle.State.STARTED))previous.onStop(this);
                previous.onDestroy(this);
            }
            ambient=false;counter.ambient(false,false);return;
        }
        if(ambientObserver!=null||ambientUnavailable)return;
        try{ambientObserver=AmbientLifecycleObserverKt.AmbientLifecycleObserver(this,new AmbientLifecycleObserver.AmbientLifecycleCallback(){
            @Override public void onEnterAmbient(AmbientLifecycleObserver.AmbientDetails details){
                if(!sessionOngoing())return;
                ambient=true;configureSpeech();closePanel();counter.ambient(true,details.getDeviceHasLowBitAmbient());updateDisplay();AppDiagnostics.record(MainActivity.this,"Enter ambient");
            }
            @Override public void onExitAmbient(){ambient=false;configureSpeech();counter.ambient(false,false);updateDisplay();AppDiagnostics.record(MainActivity.this,"Exit ambient");}
            @Override public void onUpdateAmbient(){if(sessionOngoing())counter.invalidate();}
        });
        lifecycle.addObserver(ambientObserver);
        }catch(RuntimeException|LinkageError unavailable){
            if(ambientObserver!=null)lifecycle.removeObserver(ambientObserver);
            ambientObserver=null;ambientUnavailable=true;AppDiagnostics.record(this,"Ambient support unavailable: "+unavailable.getClass().getSimpleName()+" "+unavailable.getMessage());
        }
    }
    @Override protected void onStart(){super.onStart();if(matchSensors!=null)matchSensors.addObserver(sensorObserver);lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_START);}
    @Override protected void onResume(){
        super.onResume();resumed=true;if(matchSensors!=null)matchSensors.recover();checkFinishedReview();configureSpeech();lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_RESUME);updateDisplay();checkPilotWorkout();
        if(updatePanel)showUpdates();
        if(rooms!=null)rooms.resume();
        if(panelPage.equals("Live scoreboard"))onLiveStatusChanged(live.status());
        AppDiagnostics.record(this,"Activity resume; ambient="+ambient+" paused="+preferences.getBoolean("match_paused",false));
    }
    private boolean canOfferMatchNotification(){
        return Build.VERSION.SDK_INT>=33&&checkSelfPermission(NOTIFICATION_PERMISSION)!=PackageManager.PERMISSION_GRANTED
            &&!preferences.getBoolean(NOTIFICATION_ASKED,false);
    }
    /** Optional one-time setup step. First point, resume and remote scoring never prompt. */
    private void finishMatchSetup(String id,Runnable created){
        if(!canOfferMatchNotification()||!resumed){created.run();return;}
        // Treat denial, system dismissal and a process recreation as an attempted offer.
        if(!preferences.edit().putBoolean(NOTIFICATION_ASKED,true).commit()){created.run();return;}
        pendingMatchNotifications=()->{if(book.current().id().equals(id)&&!isFinishing()&&!isDestroyed())created.run();};
        try{requestPermissions(new String[]{NOTIFICATION_PERMISSION},SETUP_NOTIFICATION_REQUEST);}
        catch(RuntimeException e){completeMatchNotificationOffer();}
    }
    private void completeMatchNotificationOffer(){
        Runnable next=pendingMatchNotifications;
        pendingMatchNotifications=null;
        if(next!=null)next.run();
    }
    @Override protected void onPause(){reviewTimer.removeCallbacks(reviewDeadline);speech.close();if(nfc!=null)nfc.pause();if(rooms!=null)rooms.pause();AppDiagnostics.record(this,"Activity pause; page="+panelPage+" screenFlag="+((getWindow().getAttributes().flags&WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)!=0)+" ambient="+ambient+" finishing="+isFinishing());persistScore();resumed=false;updateDisplay();lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE);super.onPause();}
    @Override protected void onStop(){if(matchSensors!=null)matchSensors.removeObserver(sensorObserver);lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_STOP);AppDiagnostics.record(this,"Activity stop; finishing="+isFinishing()+" changingConfig="+isChangingConfigurations());super.onStop();}
    @Override protected void onDestroy(){pendingMatchNotifications=null;reviewTimer.removeCallbacks(reviewDeadline);speech.close();if(matchSensors!=null)matchSensors.removeObserver(sensorObserver);if(nfc!=null)nfc.clear();if(rooms!=null)rooms.destroy();lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY);AppDiagnostics.record(this,"Activity destroy; finishing="+isFinishing());if(live!=null)live.listener(null);tasks.shutdownNow();super.onDestroy();}
    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);if(!handleWidgetIntent(intent)){if(!inNewSetup())openStart();}updateDisplay();AppDiagnostics.record(this,"Returned through match shortcut");}
    @Override public void onRequestPermissionsResult(int code,String[] names,int[] grants){
        super.onRequestPermissionsResult(code,names,grants);
        if(code==MatchSensorPilot.PERMISSION_CODE&&pilotPanel==panel){showMatchSensors();return;}
        if(code==MatchSensorPilot.PERMISSION_CODE&&"settings-vitals".equals(panelScrollKey)){showMatchSensorPrivacy();return;}
        if(code==SETTINGS_NOTIFICATION_REQUEST||code==SETUP_NOTIFICATION_REQUEST){
            AppDiagnostics.record(this,"Notification permission result "+(grants.length>0?grants[0]:-1));
            if(code==SETUP_NOTIFICATION_REQUEST)completeMatchNotificationOffer();
            updateDisplay();
        }
    }
    private boolean inNewSetup(){
        for(MenuLocation step=location;step!=null;step=step.parent)
            if(step.key.equals("new-match-setup")||step.key.equals("home-new-sport"))return true;
        return false;
    }

    private boolean reviewing(){
        return book!=null && (rooms==null||!rooms.readOnly()) && !sportLocked() && !unsavedFinish() && FinishedMatchReview.available(preferences,book);
    }

    private void openStart(){
        if(rooms!=null&&rooms.readOnly()){if(rooms.finalScore())rooms.menu();else closePanel();return;}
        if(sportLocked()){
            selectSport(book.current().format().sport);
            if(needsResume())openMatchControls(this::closePanel,"Back to score");else closePanel();
        }else if(unsavedFinish())showSavePending();
        else if(reviewing()&&!FinishedMatchReview.expired(preferences,book,System.currentTimeMillis())){
            FinishedMatchReview.touch(preferences,book,System.currentTimeMillis());
            MatchResult result=FinishedMatchReview.result(preferences,book);
            selectSport(result.format.sport);sharedArea=false;showFinishedResult(result.id);
        }else{
            if(reviewing())FinishedMatchReview.close(preferences,book);
            showHome();
        }
    }

    private void checkFinishedReview(){
        reviewTimer.removeCallbacks(reviewDeadline);
        if(!resumed||!reviewing())return;
        long now=System.currentTimeMillis();
        if(FinishedMatchReview.expired(preferences,book,now)){
            String reviewedId=FinishedMatchReview.result(preferences,book).id;
            FinishedMatchReview.close(preferences,book);
            updateDisplay();
            if(panel==null||location!=null&&(location.key.equals("result:"+reviewedId)||location.key.equals("current-match")))showHome();
            return;
        }
        long last=FinishedMatchReview.lastUsed(preferences,book);
        if(last<=0){FinishedMatchReview.touch(preferences,book,now);last=now;}
        long remaining=FinishedMatchReview.TIMEOUT-Math.max(0,now-last);
        reviewTimer.postDelayed(reviewDeadline,remaining);
    }

    private void reviewInteraction(){
        if(!resumed||!reviewing())return;
        long now=System.currentTimeMillis();
        if(FinishedMatchReview.expired(preferences,book,now)){checkFinishedReview();return;}
        FinishedMatchReview.touch(preferences,book,now);
        checkFinishedReview();
    }

    @Override public void onUserInteraction(){super.onUserInteraction();reviewInteraction();}

    private void markMatchDone(String id){
        if(!reviewing()||!id.equals(FinishedMatchReview.result(preferences,book).id))return;
        FinishedMatchReview.close(preferences,book);
        reviewTimer.removeCallbacks(reviewDeadline);
        showHome();
    }

    private boolean sessionOngoing(){return (rooms==null||!rooms.readOnly()) && MatchDisplayPolicy.ongoing(book.current(),preferences.getString(MatchDisplayPolicy.ACTIVE_MATCH,""),preferences.getBoolean("match_paused",false));}
    private boolean needsResume(){return !book.current().complete()&&!sessionOngoing()&&(book.current().hasPoints()||preferences.getBoolean("match_paused",false));}
    private void setSession(boolean active,boolean paused){
        SharedPreferences.Editor edit=preferences.edit().putBoolean("match_paused",paused);
        if(active)edit.putString(MatchDisplayPolicy.ACTIVE_MATCH,book.current().id()).putString("match_ready_id",book.current().id());else edit.remove(MatchDisplayPolicy.ACTIVE_MATCH);
        edit.commit();
        AppDiagnostics.record(this,(active?"Match activated":paused?"Match paused":"Match idle")+"; battery "+BatterySnapshot.describe(this));
    }
    private void updateDisplay(){
        if(counter==null||book==null)return;
        boolean paused=preferences.getBoolean("match_paused",false);
        if(matchSensors!=null){
            MatchState sensorMatch=ownedSensorMatch();
            boolean delegated=sensorMatch!=null&&rooms!=null&&rooms.isHost();
            // The local book is frozen for score editing, but the original player's watch
            // remains responsible for its own recording. Use the actual referee score.
            matchSensors.matchChanged(sensorMatch==null?book.current():sensorMatch,sensorMatch!=null,paused&&!delegated);
            if(delegated&&rooms.hostSensorStartReady()&&resumed&&!ambient&&!downloading&&!sensorMatch.complete()&&!sensorMatch.nextReady())
                matchSensors.requestAutoStart(this,sensorMatch,sensorMatch.gameCount()==1&&sensorMatch.game().rallies()==1);
            refreshPilotSensors();
        }
        boolean ongoing=sessionOngoing();updateAmbientSession(ongoing);
        boolean awake=MatchDisplayPolicy.keepAwake(book.current(),preferences.getString(MatchDisplayPolicy.ACTIVE_MATCH,""),paused,preferences.getBoolean("match_keep_awake_v3",true),resumed,panel!=null,ambient);
        if(rooms!=null && rooms.readOnly())awake=rooms.displayed()!=null && !rooms.finalScore() && preferences.getBoolean("match_keep_awake_v3",true) && resumed && panel==null && !ambient;
        counter.setKeepScreenOn(awake);counter.session(ongoing,needsResume());counter.ownName(preferences.getString("my_name",""));counter.palette(preferences.getString("score_palette","classic"));counter.opponent(book.current().format().doubles?teamName(book.current().id(),1):opponents.nameFor(book.current().id()));counter.players(opponents.roleName(book.current().id(),1),opponents.roleName(book.current().id(),0),opponents.roleName(book.current().id(),2));
        if(rooms!=null){rooms.localChanged();rooms.decorate(counter);}
        if(live!=null&&live.session()!=null){try{live.offer(liveSnapshot());}catch(Exception ignored){}}
        String remoteRevision=rooms==null?"":rooms.widgetRevision();
        String signature=remoteRevision.isEmpty()
            ?book.current().encode()+"|"+FinishedMatchReview.available(preferences,book)+"|"+ownName()+"|"+ongoing+"|"+paused+"|"+preferences.getString("match_ready_id","")
            :remoteRevision;
        if(!signature.equals(widgetSignature)){widgetSignature=signature;MatchWidgets.update(this);}
        if(awake)getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if(!resumed&&panel!=null)panel.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        Intent service=new Intent(this,MatchSessionService.class);
        if(!ongoing)stopService(service);
        else if(resumed){try{startForegroundService(service);}catch(Exception error){AppDiagnostics.record(this,"Session start failed: "+safe(error));}}
    }
    int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
    @Override public void action(int target){
        if(pendingMatchNotifications!=null)return;
        if(rooms!=null && rooms.readOnly()){rooms.menu();return;}
        switch(target){
            case TouchTargets.BLUE:case TouchTargets.RED:
                if(needsResume()){openMatchControls(this::closePanel,"Back to score");return;}
                if(book.current().format().pickleball()&&book.current().firstServer(book.current().gameCount()-1)<0){showServing();return;}
                MatchState beforePoint=MatchState.decode(book.current().encode());
                boolean first=!beforePoint.hasPoints()&&book.currentStartedAt()<=0;
                if(book.add(target)){
                    MatchHaptics.play(this,preferences.getString("haptic_mode","milestones"),MatchReminders.milestone(beforePoint,book.current()));
                    if(preferences.getBoolean("match_reminders",false))counter.reminder(MatchReminders.transition(beforePoint,book.current()));
                    boolean activated=!sessionOngoing()&&!book.current().complete();
                    if(activated)setSession(true,false);
                    if(!afterMatchChange())return;
                    if(activated)startPilotAutomatically(first);
                    speakLocalScore(beforePoint, false);
                    if(book.current().complete()){
                        if(book.result(book.current().id())!=null)showFinishedResult(book.current().id());
                        else if(!book.currentDeleted())showSavePending();
                    }
                }break;
            case TouchTargets.UNDO:undoPoint();break;
            case TouchTargets.NEW:
                if(book.nextGame()){afterMatchChange();}else showNewMatch();break;
            case TouchTargets.MENU:sportMenuFromSelector=false;scoreMenu=true;selectSport(book.current().format().sport);showMenu();break;
            default:break;
        }
    }
    private boolean persistScore(){
        if(preferences==null||book==null)return true;
        boolean saved=preferences.edit().putString("match_book",book.encode()).putString("opponent_book",opponents.encode()).commit();
        if(!saved)preferences.edit().putString("diagnostic","Storage did not confirm saving match data. Keep the app open and retry.").apply();
        return saved;
    }
    private void showMenu(){
        if(rooms!=null && rooms.readOnly()){rooms.menu();return;}
        if(!allowSport(selectedSport))return;
        sharedArea=false;
        LinearLayout menu=panel("Menu","sport-menu:"+selectedSport,MenuSection.SPORTS);
        boolean here=book.current().format().sport.equals(selectedSport)&&(hasCurrentMatch()||scoreMenu);
        section(menu,"Match");
        if(here&&scoreMenu&&!book.current().complete())runningSetScoresButton(menu,this::showMenu,"Back to Menu");
        if(!sportLocked() && !unsavedFinish()){
            primaryNavigationButton(menu,here?tr("New match"):newSportMatchLabel(),()->showNewMatch(this::showMenu));
            if(here)navigationButton(menu,tr("Current match"),()->openMatchControls(this::showMenu,"Back to Menu"));
        }else{
            primaryNavigationButton(menu,tr("Current match"),()->openMatchControls(this::showMenu,"Back to Menu"));
        }
        personButton(menu,tr("Players"),()->openPlayers(this::showMenu,"Back to Menu"));
        sharingButton(menu,MatchRooms.Entry.SPORT);
        section(menu,"Match history");
        navigationButton(menu,tr("Results (")+sportResults(-1).size()+")",()->openResults(this::showMenu,"Back to Menu"));
        navigationButton(menu,tr("Statistics"),this::showStatistics);
        section(menu,"Sport");
        navigationButton(menu,tr("Match presets"),()->showPresets(false));
        navigationButton(menu,tr("Scoring rules"),this::showSportRules);
        navigationButton(menu,tr("Change sport"),this::showSports);
        section(menu,"App");
        navigationButton(menu,tr("Settings"),()->openSettings(this::showMenu,"Back to Menu"));
        if(here&&!sportMenuFromSelector)backButton(menu,"Back to score",this::closePanel);
        else backButton(menu,"Back to sports",this::showSports);
    }
    private boolean hasCurrentMatch(){if(book.current().complete())return unsavedFinish()||reviewing()&&book.current().id().equals(FinishedMatchReview.result(preferences,book).id);return book.current().hasPoints()||book.currentStartedAt()>0||sessionOngoing()||needsResume()||book.current().id().equals(preferences.getString("match_ready_id",""));}
    private boolean sportLocked(){return !book.current().complete()&&hasCurrentMatch();}
    private boolean unsavedFinish(){return book.current().complete() && !book.currentDeleted() && book.result(book.current().id())==null;}
    private String newSportMatchLabel(){return ui.format("New {0} match","Neue Partie · {0}","Nouveau match · {0}","Nuevo partido · {0}",tr(MatchFormat.name(selectedSport)));}
    private boolean allowSport(String sport){if(rooms!=null&&rooms.readOnly()){rooms.menu();return false;}if(sportLocked()&&!sport.equals(book.current().format().sport)){showSportLocked();return false;}return true;}
    private void showSportLocked(){
        selectedSport=book.current().format().sport;sharedArea=false;LinearLayout content=panel("Match still running",null,MenuSection.CURRENT_MATCH);
        paragraph(content,ui.format("Finish or cancel your {0} match before choosing another sport. Pausing keeps the sport locked.","Beende deine Partie ({0}) oder brich sie ab, um die Sportart zu wechseln. Bei einer Pause bleibt sie gesperrt.","Termine ou annule ton match de {0} pour changer de sport. Une pause conserve le sport actuel.","Termina o cancela tu partido de {0} para cambiar de deporte. Una pausa mantiene el deporte actual.",tr(book.current().format().name())));
        primaryNavigationButton(content,tr("Current match"),()->openMatchControls(this::showSports,"Back to sports"));
        navigationButton(content,tr("Cancel match"),()->showCancelMatch(this::showSportLocked));
        backButton(content,"Back to sports",this::showSports);
    }
    private void openMatchControls(Runnable back,String label){
        matchControlsReturn=back;
        matchControlsReturnLabel=label;
        showMatchControls();
    }
    void showMatchControls(){
        if(rooms!=null && rooms.readOnly()){rooms.menu();return;}
        MatchState match=book.current();
        selectSport(match.format().sport);
        sharedArea=false;
        boolean finished=match.complete();
        boolean saved=finished && book.result(match.id())!=null;
        boolean sharingAvailable=!finished || rooms.hasRoom() || hasAudienceLink();
        boolean ongoing=sessionOngoing();
        String status=finished?"Finished":ongoing?"Playing":needsResume()?"Paused / ready to resume":"Ready to play";
        LinearLayout menu=panel("Current match","current-match:"+match.id()+":"+status,MenuSection.CURRENT_MATCH);

        if(!finished){
            String action=ongoing?"Pause match":needsResume()?"Resume match":"Start match";
            primaryButton(menu,tr(action),()->{setSession(!ongoing,ongoing);closePanel();updateDisplay();if(!ongoing)startPilotAutomatically(false);});
        }else if(unsavedFinish()){
            primaryButton(menu,tr("Save match result"),this::saveCurrentResult);
            navigationButton(menu,tr("New match"),()->showNewMatch(this::showMatchControls));
        }else{
            primaryNavigationButton(menu,tr("New match"),()->showNewMatch(this::showMatchControls));
            if(saved)navigationButton(menu,tr("View result"),()->showResult(match.id(),this::showMatchControls,"Back to Current match"));
            if(reviewing()&&match.id().equals(FinishedMatchReview.result(preferences,book).id))secondaryButton(menu,tr("Mark match as done"),()->markMatchDone(match.id()));
        }

        if(canChooseMatchVitals()){
            boolean record=!matchSensors.disabledFor(match.id());
            secondaryButton(menu,ui.pick("Vitals for this match","Vitalwerte für diese Partie","Données vitales pour ce match","Datos vitales para este partido")
                +" · "+tr(record?"On":"Off"),()->{
                    if(!canChooseMatchVitals()||!match.id().equals(book.current().id()))return;
                    matchSensors.disableFor(match.id(),record);
                    showMatchControls();
                });
        }
        section(menu,finished?"Match summary":"Score");
        String left=match.format().doubles?teamName(match.id(),0):ownName();
        String right=match.format().doubles?teamName(match.id(),1):opponentName(match.id());
        LinearLayout score=vitalBox(menu);
        TextView statusLabel=paragraph(score,tr(status)+tr(" · Best of ")+match.bestOf());
        statusLabel.setTextSize(11);
        LinearLayout sides=ManualEntryUi.row(score);
        for(int side=0;side<2;side++){
            LinearLayout team=new LinearLayout(this);
            team.setOrientation(LinearLayout.VERTICAL);
            sides.addView(team,new LinearLayout.LayoutParams(0,-2,1));
            TextView player=paragraph(team,side==0?left:right);
            player.setTextSize(12);player.setMaxLines(2);player.setEllipsize(android.text.TextUtils.TruncateAt.END);
            TextView games=paragraph(team,Integer.toString(match.gamesWon(side)));
            games.setTextSize(30);games.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            games.setTextColor(side==0?0xff96caff:0xffffa6b0);
        }
        paragraph(score,ui.periodUnit(match.format(),true)+(finished||match.nextReady()?"":"  ·  "+tr("Points")+"  "+tr(match.game().displayPoint(0))+"–"+tr(match.game().displayPoint(1)))).setTextSize(12);
        if(!finished)runningSetScoresButton(menu,this::showMatchControls,"Back to Current match");
        if(!finished&&matchSensors!=null&&matchSensors.enabled()){
            LinearLayout vitals=vitalBox(menu);
            pilotCurrentPanel=panel;
            pilotCurrent=paragraph(vitals,matchSensors.enabled()?pilotPanelStatus():tr("Off"));
            pilotCurrent.setTextSize(12);
            navigationButton(vitals,vitalsTitle(),this::showMatchSensors);
        }
        if(!finished)navigationButton(menu,tr("Enter set score"),this::enterCurrentSet);
        navigationButton(menu,tr("Match details"),this::showCurrentMatch);

        if(!finished){
            section(menu,"Players & options");
            matchPlayerButton(menu,match.id(),match.format().doubles,this::showMatchControls);
            navigationButton(menu,tr("Match options"),this::showMatchOptions);
        }
        if(saved || sharingAvailable){
            section(menu,"Sharing");
            if(saved)navigationButton(menu,tr("Share result card"),()->openPhone("results",false,this::showMatchControls,"Back to Current match",match.id()));
            if(sharingAvailable)sharingButton(menu,MatchRooms.Entry.MATCH);
        }
        if(!finished){
            section(menu,"End match");
            navigationButton(menu,tr("Save retirement result"),()->showEndMatch(this::showMatchControls));
            navigationButton(menu,tr("Cancel match"),this::showCancelMatch);
        }
        if(matchControlsReturnLabel.equals("Back to score"))panelShortcut=false;
        backButton(menu,matchControlsReturnLabel,matchControlsReturn);
    }
    private void matchPlayerButton(LinearLayout menu,String matchId,boolean doubles,Runnable back){
        if(doubles)personButton(menu,tr("Players"),()->showTeam(matchId,back));
        else personButton(menu,tr("Opponent: ")+opponentName(matchId),()->showOpponentPicker(matchId,false,back));
    }
    private void showMatchOptions(){
        MatchState match=book.current();if(match.complete()){showMatchControls();return;}
        LinearLayout menu=panel("Match options","match-options:"+match.id(),MenuSection.CURRENT_MATCH);
        section(menu,"Setup & players");
        matchPlayerButton(menu,match.id(),match.format().doubles,this::showMatchOptions);
        navigationButton(menu,tr("Serving indicator"),this::showServing);
        navigationButton(menu,tr("Match length: Best of ")+match.bestOf(),this::showMatchFormat);
        paragraph(menu,tr("Scoring: ")+ui.rules(match.format())+tr("\nChoose different scoring rules when creating a new match."));
        section(menu,"Finish or replace");
        navigationButton(menu,tr("New match"),()->showNewMatch(this::showMatchOptions));
        navigationButton(menu,tr("Save retirement result"),()->showEndMatch(this::showMatchOptions));
        paragraph(menu,tr("Retirement saves a win/loss. Cancel match discards this match without a result."));
        navigationButton(menu,tr("Cancel match"),()->showCancelMatch(this::showMatchOptions));
        backButton(menu,"Back to Current match",this::showMatchControls);
    }
    private void showSettings(){
        LinearLayout menu=panel("Settings","settings",MenuSection.SETTINGS);paragraph(menu,"Keep Score v"+BuildConfig.VERSION_NAME);
        section(menu,"Language & display");
        navigationButton(menu,tr("Language")+" · "+ui.locale.getDisplayLanguage(ui.locale),this::chooseLanguage);
        navigationButton(menu,tr("Colour scheme: ")+tr(ScorePalette.get(preferences.getString("score_palette","classic")).name),this::choosePalette);
        navigationButton(menu,tr("Brightness: watch system"),this::showBrightness);
        navigationButton(menu,tr("Keep screen on: ")+(preferences.getBoolean("match_keep_awake_v3",true)?tr("ON"):tr("OFF")),this::chooseScreenPolicy);
        section(menu,"Feedback");
        navigationButton(menu,tr("Vibrations: ")+vibrationLabels()[vibrationIndex()],this::chooseVibrations);
        navigationButton(menu,tr("Announce score")+" · "+tr(spokenScores() ? "On" : "Off"),this::chooseSpokenScores);
        navigationButton(menu,tr("Court and interval reminders: ")+(preferences.getBoolean("match_reminders",false)?tr("On"):tr("Off")),this::chooseReminders);
        section(menu,"Data");navigationButton(menu,tr("Backup & restore"),this::showBackup);
        section(menu,vitalsTitle());
        navigationButton(menu,ui.pick("Recording & sensors","Messung & Sensoren","Mesure et capteurs","Medición y sensores")+" · "+tr(matchSensors.enabled()?"On":"Off"),this::showMatchSensorPrivacy);
        section(menu,"Watch shortcuts");
        navigationButton(menu,tr("Watch tile & face score"),()->{LinearLayout c=panel("Quick access");paragraph(c,tr("Add the Keep Score tile from your watch’s tile picker. On a compatible watch face, add Keep Score · Match score as a complication. Tapping either opens the match without changing its score or pause state."));backButton(c,"Back to Settings",this::showSettings);});
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(NOTIFICATION_PERMISSION)!=PackageManager.PERMISSION_GRANTED)
            secondaryButton(menu,tr("Enable match shortcut"),()->{
                preferences.edit().putBoolean(NOTIFICATION_ASKED,true).apply();
                requestPermissions(new String[]{NOTIFICATION_PERMISSION},SETTINGS_NOTIFICATION_REQUEST);
            });
        section(menu,"App");
        navigationButton(menu,tr("About me"),this::showAboutMe);
        navigationButton(menu,tr("Check for updates"),()->{showUpdates();checkUpdates();});
        navigationButton(menu,ui.pick("Privacy policy","Datenschutzerklärung","Politique de confidentialité","Política de privacidad"),this::openPrivacyPolicy);
        navigationButton(menu,tr("Diagnostics"),this::showDiagnostics);backButton(menu,settingsReturnLabel,settingsReturn);
    }
    private void openPrivacyPolicy(){
        String url=BuildConfig.SITE_URL+"/privacy.html"+("de".equals(ui.code)?"#de":"");
        try{
            startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));
        }catch(android.content.ActivityNotFoundException missing){
            showQr(url,"Scan with your phone",this::showSettings,"Back to Settings");
        }
    }
    private void showAboutMe(){
        LinearLayout content=panel("About me","about-me",MenuSection.SETTINGS);
        panelHeading(content,"Andrew Lindley",true);
        paragraph(content,tr("I play squash and created Keep Score to keep track of rallies on my watch. You can now score six racket sports with it."));
        primaryNavigationButton(content,tr("Imprint & contact"),()->showQr(BuildConfig.SITE_URL+"/imprint?lang="+ui.code,
                "Scan with your phone",this::showAboutMe,"Back to About me"));
        backButton(content,"Back to Settings",this::showSettings);
    }
    void roomSettings(LinearLayout page){navigationButton(page,tr("Settings"),()->openSettings(rooms::menu,"Back to Menu"));}
    private void chooseLanguage(){
        LinearLayout content=panel("Language","language");
        String selected=preferences.getString(WatchLanguage.PREFERENCE,"auto");
        String[] names={tr("Automatic (watch)"),"English","Deutsch","Français","Español"};
        for(int i=0;i<WatchLanguage.CODES.length;i++){
            final String code=WatchLanguage.CODES[i];
            choiceButton(content,names[i],code.equals(selected),()->{
                if(code.equals(selected))return;
                if(!preferences.edit().putString(WatchLanguage.PREFERENCE,code).commit()){
                    message(tr("Setting not saved"),tr("The watch could not save this change."),this::chooseLanguage);
                    return;
                }
                ui=WatchLanguage.get(this);
                configureSpeech();
                counter.language(ui);
                widgetSignature="";
                updateDisplay();
                chooseLanguage();
            });
        }
        backButton(content,"Back to Settings",this::showSettings);
    }
    private String[] vibrationLabels(){return new String[]{tr("Off"),tr("Point confirmation"),tr("Points and milestones")};}
    private int vibrationIndex(){String value=preferences.getString("haptic_mode","milestones");return value.equals("off")?0:value.equals("points")?1:2;}
    private void chooseVibrations(){settingChoices(tr("Vibrations"),tr("Distinct patterns identify points, games, sets and match completion."),vibrationLabels(),vibrationIndex(),v->preferences.edit().putString("haptic_mode",new String[]{"off","points","milestones"}[v]).commit());}
    private boolean spokenScores() {
        return preferences.getBoolean(ScoreSpeech.PREFERENCE, false);
    }
    private void configureSpeech() {
        if (resumed && !ambient && spokenScores()) speech.start(ui.locale);
        else speech.close();
    }
    private void chooseSpokenScores() {
        settingChoices(tr("Announce score"), tr("Hear the score after each rally and Undo. The serving side is called first when known. Uses watch media volume and an installed voice."),
                new String[]{tr("Off"), tr("On")}, spokenScores() ? 1 : 0, value -> {
                    if (!preferences.edit().putBoolean(ScoreSpeech.PREFERENCE, value == 1).commit()) return false;
                    configureSpeech();
                    if (value == 1) speech.say(tr("Spoken scores on."));
                    return true;
                });
    }
    private void speakLocalScore(MatchState before, boolean correction) {
        if (!resumed || ambient || !spokenScores()) return;
        MatchState match = book.current();
        speech.say(SpokenScore.call(ui, before, match, correction, slot -> slot == 0
                ? preferences.getString("my_name", "") : opponents.roleName(match.id(), slot - 1)));
    }
    void speakRoomScore(MatchState before, MatchState after) {
        if (resumed && !ambient && roomScoreVisible() && spokenScores())
            speech.say(SpokenScore.remote(ui, before, after, rooms::recordedName));
    }
    private void chooseReminders(){settingChoices(tr("Match reminders"),tr("Brief non-blocking reminders. Players remain responsible for court changes and breaks."),new String[]{tr("Off"),tr("On")},preferences.getBoolean("match_reminders",false)?1:0,v->preferences.edit().putBoolean("match_reminders",v==1).commit());}
    private void settingChoices(String title,String help,String[] labels,int selected,java.util.function.IntPredicate save){
        LinearLayout c=panel(title,"settings:"+title);
        for(int i=0;i<labels.length;i++){final int value=i;choiceButton(c,labels[i],value==selected,()->{if(value==selected)return;if(save.test(value)){updateDisplay();settingChoices(title,help,labels,value,save);}else message(tr("Setting not saved"),tr("The watch could not save this change."),()->settingChoices(title,help,labels,selected,save));});}
        paragraph(c,help+tr("\n\nChanges save immediately."));backButton(c,"Back to Settings",this::showSettings);
    }
    private void openSettings(Runnable back,String label){sharedArea=true;settingsReturn=back;settingsReturnLabel=label;showSettings();}
    private void openPlayers(Runnable back,String label){sharedArea=true;playersReturn=back;playersReturnLabel=label;showOpponents();}
    private void chooseScreenPolicy(){settingChoices(tr("Screen during play"),tr("Applies only to the visible scoreboard during active play. Menus and paused matches allow normal sleep."),new String[]{tr("Keep screen on"),tr("Allow screen to sleep")},preferences.getBoolean("match_keep_awake_v3",true)?0:1,v->preferences.edit().putBoolean("match_keep_awake_v3",v==0).commit());}
    private void choosePalette(){
        LinearLayout c=panel("Colour scheme","palette");String selected=preferences.getString("score_palette","classic");
        for(String id:ScorePalette.IDS){ScorePalette p=ScorePalette.get(id);choiceButton(c,tr(p.name),id.equals(selected),()->{if(id.equals(selected))return;if(preferences.edit().putString("score_palette",id).commit()){updateDisplay();choosePalette();}else message(tr("Colour not saved"),tr("Try choosing the scheme again."),this::choosePalette);});
            LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);row.setPadding(0,0,0,dp(8));for(int side=0;side<2;side++){TextView sample=new TextView(this);sample.setText(side==0?tr("Me 9"):tr("Opponent 10"));sample.setTextSize(14);sample.setGravity(Gravity.CENTER);sample.setTextColor(side==0?p.leftInk:p.rightInk);sample.setBackgroundColor(side==0?p.left:p.right);sample.setPadding(dp(4),dp(10),dp(4),dp(10));row.addView(sample,new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1));}row.setContentDescription(tr(p.name)+tr(" preview"));c.addView(row);paragraph(c,tr(p.help));
        }
        paragraph(c,tr("Scoreboard colours apply to every sport. Left stays you or your team. Serving keeps its own badge and outline. Ambient stays dim and monochrome. Changes save immediately."));backButton(c,"Back to Settings",this::showSettings);
    }
    private void showBrightness(){LinearLayout c=panel("Watch brightness");paragraph(c,tr("Keep Score follows your watch’s system brightness. Enable Auto brightness or Adaptive brightness in the watch’s Display settings if available. Sunlight colours increase score contrast; the system controls the screen’s brightness."));primaryButton(c,tr("Open watch display settings"),()->{try{startActivity(new Intent(android.provider.Settings.ACTION_DISPLAY_SETTINGS));}catch(android.content.ActivityNotFoundException unavailable){message(tr("Open watch Settings"),tr("On the watch, open Settings → Display → Brightness. Names may vary by watch."),this::showBrightness);}});backButton(c,"Back to Settings",this::showSettings);}
    private void showMatchFormat(){
        MatchState match=book.current();LinearLayout content=panel("Match length");
        paragraph(content,tr("Current: Best of ")+match.bestOf());
        for(int value:match.format().bestOptions()){
            final int choice=value;
            Button option=choiceButton(content,tr("Best of ")+value+tr(" · first to ")+(value/2+1),value==match.bestOf(),()->{
                if(choice==match.bestOf()){showMatchOptions();return;}
                if(book.changeBestOf(choice)){
                    preferences.edit().putInt("last_best_of",choice).apply();
                    if(afterMatchChange())showMatchOptions();
                }
            });
            option.setEnabled(value==match.bestOf()||match.canChangeBestOf(value));
        }
        paragraph(content,tr("Changes keep your points, set scores and Undo history."));
        if(match.complete())paragraph(content,tr("This match is finished. Start a new match to choose a different format."));
        else if(match.format().finalTie&&match.hasPoints())paragraph(content,tr("Match length is locked after play starts when a deciding match tie-break is selected."));
        else if(match.bestOf()==5&&!match.canChangeBestOf(3))paragraph(content,tr("A player has already won two sets. Start a new match to use Best of 3."));
        backButton(content,"Back to Match options",this::showMatchOptions);
    }
    private boolean afterMatchChange(){
        if(book.current().complete()&&(preferences.contains(MatchDisplayPolicy.ACTIVE_MATCH)||preferences.getBoolean("match_paused",false)))setSession(false,false);
        boolean saved=persistScore();counter.match(book.current());updateDisplay();
        if(!saved){
            LinearLayout warning=panel("Save failed");
            paragraph(warning,tr("The watch did not confirm saving this change. Keep the app open and free storage before retrying."));
            primaryButton(warning,tr("Retry save"),()->{if(persistScore())closePanel();});
            panelShortcut=false;
            backButton(warning,"Back to score",this::closePanel);
        }
        return saved;
    }
    private void undoPoint(){
        undoPoint(this::closePanel);
    }
    private void undoPoint(Runnable cancel){
        if (book.current().hasRetirementCorrection()) {
            final String before = book.encode();
            LinearLayout content = panel("Undo retirement");
            paragraph(content, tr("Reopening restores the recorded rallies from before the phone correction."));
            primaryButton(content, tr("Undo retirement"), ()->{
                if (!before.equals(book.encode())) { message(tr("Match changed"), tr("Review the match before undoing."), this::showMatchControls); return; }
                undoAndAnnounce();
            });
            backButton(content, tr("Cancel"), cancel);
        } else if(book.current().undoEnteredSet()){
            final String before=book.encode();LinearLayout content=panel("Undo entered set?");paragraph(content,tr("This set was entered as a final score. Its point order was not recorded, so Undo removes the whole entered set. Other sets are kept."));
            primaryButton(content,tr("Undo entered set"),()->{if(!before.equals(book.encode())){message(tr("Match changed"),tr("Review the match before undoing."),this::showMatchControls);return;}undoAndAnnounce();});backButton(content,tr("Cancel"),cancel);
        }else undoAndAnnounce();
    }
    private void undoAndAnnounce() {
        final String reopened=book.current().complete()?book.current().id():null;
        if (book.undo() && afterMatchChange()) {
            if(reopened!=null&&matchSensors!=null)matchSensors.delete(reopened);
            closePanel();
            speakLocalScore(null, true);
        }
    }
    private LinearLayout manualPanel(String title){return manualPanel(title,null);}
    private LinearLayout manualPanel(String title,String key){LinearLayout content=panel(title,key);panel.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);return content;}
    private void showAddPastMatch(Runnable back){pastMatchReturn=back;choosePastFormat();}
    private void chooseSetWinner(String title,String opponent,int oldMe,int oldOther,java.util.function.BiConsumer<Integer,Integer> apply,Runnable back){
        MatchFormat f=manualMatch==null?book.current().format():manualMatch.format;int index=manualMatch==null?(book.current().nextReady()?book.current().gameCount():book.current().gameCount()-1):manualEditingIndex>=0?manualEditingIndex:manualMatch.size();
        boolean tie=manualMatch==null?book.current().matchTie(index):manualMatch.matchTie(index);
        if(!f.legacy()){chooseGenericScore(title,opponent,f,tie,oldMe,oldOther,apply,back);return;}
        LinearLayout content=manualPanel(title,"set-winner:"+title);paragraph(content,tr("Who won this set?"));
        if(oldMe+oldOther>0)ManualEntryUi.score(content,tr("Score to enter"),opponent,oldMe,oldOther,null);
        int loser=oldMe+oldOther==0?7:Math.min(oldMe,oldOther);
        navigationButton(content,tr("Me won"),()->showSetScoreWheel(title,opponent,0,loser,apply,back));
        navigationButton(content,tr("Opponent won"),()->showSetScoreWheel(title,opponent,1,loser,apply,back));
        backButton(content,tr("Cancel"),back);
    }
    private void showSetScoreWheel(String title,String opponent,int winner,int initial,java.util.function.BiConsumer<Integer,Integer> apply,Runnable back){
        LinearLayout content=manualPanel(title,"set-points:"+title);paragraph(content,(winner==0?tr("Me"):tr("Opponent"))+tr(" won · choose the losing score"));
        ManualEntryUi.ScoreCard preview=ManualEntryUi.score(content,tr("Final set score"),opponent,0,0,null);
        NumberPicker wheel=ManualEntryUi.wheel(content,tr("Losing score"),0,(ScoreState.MAX_RALLIES-2)/2,initial);
        LinearLayout controls=ManualEntryUi.row(content);Button minus=secondaryButton(controls,"−",()->{}),plus=secondaryButton(controls,"+",()->{});ManualEntryUi.equal(minus,plus);
        Runnable refresh=()->{int low=wheel.getValue(),high=ManualMatchEntry.winningScore(low);preview.scores(winner==0?high:low,winner==0?low:high);minus.setEnabled(low>0);plus.setEnabled(low<wheel.getMaxValue());};
        minus.setContentDescription(tr("Decrease losing score"));plus.setContentDescription(tr("Increase losing score"));minus.setOnClickListener(v->{wheel.setValue(Math.max(0,wheel.getValue()-1));refresh.run();});plus.setOnClickListener(v->{wheel.setValue(Math.min(wheel.getMaxValue(),wheel.getValue()+1));refresh.run();});wheel.setOnValueChangedListener((p,a,b)->refresh.run());refresh.run();
        Runnable useScore=()->{int low=wheel.getValue(),high=ManualMatchEntry.winningScore(low);apply.accept(winner==0?high:low,winner==0?low:high);};
        if(manualMatch!=null)primaryButton(content,tr("Use set score"),useScore);
        else primaryNavigationButton(content,tr("Review set score"),useScore);
        section(content,"Quick scores · Me–Opponent");
        for(int[] presets:new int[][]{{0,5},{7,9}}){LinearLayout row=ManualEntryUi.row(content);Button[] buttons=new Button[2];for(int i=0;i<2;i++){final int low=presets[i],high=ManualMatchEntry.winningScore(low);buttons[i]=secondaryButton(row,(winner==0?high:low)+"–"+(winner==0?low:high),()->{wheel.setValue(low);refresh.run();});}ManualEntryUi.equal(buttons[0],buttons[1]);}
        navigationButton(content,tr("Change winner"),()->{int low=wheel.getValue(),high=ManualMatchEntry.winningScore(low);chooseSetWinner(title,opponent,winner==0?high:low,winner==0?low:high,apply,back);});
        backButton(content,tr("Cancel"),back);
    }
    private void enterCurrentSet(){
        manualMatch=null;MatchState match=book.current();if(match.complete()){showMatchControls();return;}
        final String before=book.encode();int number=match.nextReady()?match.gameCount()+1:match.gameCount();int me=match.nextReady()?0:match.game().blue(),other=match.nextReady()?0:match.game().red();
        chooseSetWinner(tr("Set ")+number+tr(" score"),opponentName(match.id()),me,other,(a,b)->{
            if(!before.equals(book.encode())){message(tr("Match changed"),tr("Review the current match before entering a set."),this::showMatchControls);return;}
            LinearLayout content=manualPanel(tr("Save entered set?"));ManualEntryUi.score(content,tr("Set ")+number,opponentName(book.current().id()),a,b,null);
            paragraph(content,(me+other>0?tr("This replaces the current set's ")+me+"–"+other+tr(" score. Other sets are kept. "):"")+tr("Only the final score is recorded; point order and finish time stay unknown."));
            if(book.currentStartedAt()==0)paragraph(content,tr("Saving will use the current date and time as the match start."));
            primaryButton(content,tr("Save set score"),()->{
                if(!before.equals(book.encode())){message(tr("Match changed"),tr("Review the match before saving."),this::showMatchControls);return;}
                if(book.enterCompletedSet(a,b)&&afterMatchChange()){
                    if(book.current().complete()){if(book.result(book.current().id())!=null)showFinishedResult(book.current().id());else if(!book.currentDeleted())showSavePending();else showMatchControls();}
                    else showEnteredSetSaved(number,a,b);
                }
            });backButton(content,tr("Cancel"),this::showMatchControls);
        },this::showMatchControls);
    }
    private void showEnteredSetSaved(int number,int me,int other){
        LinearLayout content=manualPanel(tr("Set saved"));ManualEntryUi.score(content,tr("Set ")+number,opponentName(book.current().id()),me,other,null);
        primaryButton(content,tr("Score next set live"),()->{if(book.current().complete()){showMatchControls();return;}if(book.current().nextReady())book.nextGame();setSession(true,false);if(afterMatchChange())closePanel();});
        navigationButton(content,tr("Enter next set score"),this::enterCurrentSet);backButton(content,"Back to Current match",this::showMatchControls);
    }
    private String manualOpponent(ManualMatchEntry draft){OpponentDirectory.Entry e=opponents.get(draft.opponentId());return e==null?tr("Opponent"):e.name;}
    private void showManualMatch(){
        final ManualMatchEntry draft=manualMatch;if(draft==null){showResults(resultsPage);return;}
        LinearLayout content=manualPanel(tr("Add past match"));paragraph(content,tr("Add a separate completed match to history."));
        section(content,"Format & date");
        for(int option:draft.format.bestOptions()){
            boolean selected=option==draft.bestOf();
            Button length=choiceButton(content,tr("Best of ")+option,selected,()->{
                if(!selected){draft.chooseFormat(option);showManualMatch();}
            });
            length.setEnabled(selected||draft.canChooseFormat(option));
        }
        paragraph(content,tr(draft.format.name())+" · "+ui.rules(draft.format)+tr(" · Best of ")+draft.bestOf());
        navigationButton(content,tr("Date: ")+ui.date(draft.date()),()->{manualDate=draft.date();showManualDate();});
        if(draft.format.doubles){
            section(content,"Our team");
            personButton(content,tr("Partner: ")+playerName(draft.partnerId),()->pickPlayer(tr("Partner"),draft.partnerId,id->{draft.partnerId=id;showManualMatch();},this::showManualMatch));
        }
        section(content,draft.format.doubles?"Opposing team":"Players · optional");
        personButton(content,tr("Opponent: ")+(draft.opponentId().isEmpty()?tr("No name"):manualOpponent(draft))+tr(" (optional)"),this::showManualOpponent);
        if(draft.format.doubles)personButton(content,tr("Opponent 2: ")+playerName(draft.otherId),()->pickPlayer(tr("Opponent 2"),draft.otherId,id->{draft.otherId=id;showManualMatch();},this::showManualMatch));
        section(content,"Set scores");
        for(int i=0;i<draft.size();i++){final int index=i;ManualEntryUi.score(content,tr("Set ")+(i+1)+tr(" · tap to edit"),manualOpponent(draft),draft.points(i,0),draft.points(i,1),()->editManualSet(draft,index));}
        if(!draft.complete())primaryNavigationButton(content,tr("Add set ")+(draft.size()+1),()->editManualSet(draft,draft.size()));
        else paragraph(content,tr("Match complete. Check the set scores, opponent and date before saving."));
        if(draft.size()>0)deleteButton(content,tr("Remove last set"),()->{draft.removeLast();showManualMatch();});
        paragraph(content,tr("Match times are left as Not recorded. You are entering final set scores, not a rally log."));
        Button save=primaryButton(content,tr("Save match result"),()->saveManualMatch(draft));save.setEnabled(draft.complete());
        backButton(content,tr("Cancel"),()->{manualMatch=null;pastMatchReturn.run();});
    }
    private void editManualSet(ManualMatchEntry draft,int index){
        manualEditingIndex=index;int me=index<draft.size()?draft.points(index,0):0,other=index<draft.size()?draft.points(index,1):0;
        chooseSetWinner(tr("Set ")+(index+1)+tr(" score"),manualOpponent(draft),me,other,(a,b)->{if(manualMatch!=draft)return;try{draft.setScore(index,a,b);showManualMatch();}catch(Exception invalid){message(tr("Check set order"),safe(invalid),this::showManualMatch);}},this::showManualMatch);
    }
    private void showManualOpponent(){
        final ManualMatchEntry draft=manualMatch;if(draft==null){showResults(resultsPage);return;}LinearLayout content=panel(tr("Choose opponent"),"manual-opponent",MenuSection.PLAYERS);
        playerChoice(content,tr("No name"),draft.opponentId().isEmpty(),()->{draft.opponentId("");showManualMatch();});
        playerList(content,false,(rows,e)->savedPlayerChoice(rows,e.name,e.id.equals(draft.opponentId()),()->{draft.opponentId(e.id);showManualMatch();}));
        paragraph(content,tr("Names are optional. Add them from Opponents → Edit names on phone."));backButton(content,tr("Cancel"),this::showManualMatch);
    }
    private void showManualDate(){
        final ManualMatchEntry draft=manualMatch;if(draft==null){showResults(resultsPage);return;}LinearLayout content=manualPanel(tr("Match date"));paragraph(content,ui.date(manualDate));
        secondaryButton(content,tr("Today"),()->{draft.date(LocalDate.now(),LocalDate.now());showManualMatch();});secondaryButton(content,tr("Yesterday"),()->{draft.date(LocalDate.now().minusDays(1),LocalDate.now());showManualMatch();});
        section(content,"Choose a date");
        navigationButton(content,tr("Day: ")+manualDate.getDayOfMonth(),()->manualDateWheel(tr("Day"),1,manualDate.lengthOfMonth(),manualDate.getDayOfMonth(),v->manualDate=ManualMatchEntry.changeDate(manualDate,manualDate.getYear(),manualDate.getMonthValue(),v)));
        navigationButton(content,tr("Month: ")+manualDate.getMonth().getDisplayName(java.time.format.TextStyle.SHORT,ui.locale),()->manualDateWheel(tr("Month"),1,12,manualDate.getMonthValue(),v->manualDate=ManualMatchEntry.changeDate(manualDate,manualDate.getYear(),v,manualDate.getDayOfMonth())));
        navigationButton(content,tr("Year: ")+manualDate.getYear(),()->manualDateWheel(tr("Year"),1900,LocalDate.now().getYear(),manualDate.getYear(),v->manualDate=ManualMatchEntry.changeDate(manualDate,v,manualDate.getMonthValue(),manualDate.getDayOfMonth())));
        primaryButton(content,tr("Use date"),()->{try{draft.date(manualDate,LocalDate.now());showManualMatch();}catch(Exception invalid){message(tr("Check date"),safe(invalid),this::showManualDate);}});backButton(content,tr("Cancel"),this::showManualMatch);
    }
    private void manualDateWheel(String title,int min,int max,int value,java.util.function.IntConsumer apply){
        LinearLayout content=manualPanel(title);NumberPicker wheel=ManualEntryUi.wheel(content,title,min,max,value);if(title.equals(tr("Month"))){String[] months=new String[12];for(int i=1;i<=12;i++)months[i-1]=java.time.Month.of(i).getDisplayName(java.time.format.TextStyle.SHORT,ui.locale);wheel.setDisplayedValues(months);}
        primaryButton(content,ui.format("Use {0}","{0} übernehmen","Utiliser : {0}","Usar {0}",ui.code.equals("de")?title:title.toLowerCase(ui.locale)),()->{apply.accept(wheel.getValue());showManualDate();});backButton(content,"Cancel",this::showManualDate);
    }
    private void saveManualMatch(ManualMatchEntry draft){
        if(manualMatch!=draft)return;
        try{
            OpponentDirectory.Entry person=opponents.get(draft.opponentId());if(!draft.opponentId().isEmpty()&&(person==null||person.archived))throw new IllegalArgumentException(tr("Choose an available saved opponent or No name"));
            MatchBook next=MatchBook.decode(book.encode());OpponentDirectory names=OpponentDirectory.decode(opponents.encode());MatchResult saved=next.importResult(draft.result(UUID.randomUUID().toString()));names.assignTeam(saved.id,draft.opponentId(),draft.partnerId,draft.otherId);
            if(!preferences.edit().putString("match_book",next.encode()).putString("opponent_book",names.encode()).commit())throw new IllegalStateException(tr("The watch did not confirm saving. Your current match is kept."));
            book=next;opponents=names;manualMatch=null;counter.match(book.current());updateDisplay();showResult(saved.id,resultsPage);
        }catch(Exception invalid){message(tr("Match not saved"),safe(invalid),this::showManualMatch);}
    }
    private void showEndMatch(Runnable back){
        if(book.current().complete()){showMatchControls();return;}
        LinearLayout content=panel("Retirement result");paragraph(content,tr("Who is quitting? The other player wins by retirement. Scores already played are kept; no extra sets or points are awarded."));
        navigationButton(content,book.current().format().doubles?tr("Our team retires"):tr("I quit"),()->confirmRetirement(0,back));
        navigationButton(content,book.current().format().doubles?tr("Opposing team retires"):tr("Opponent quit"),()->confirmRetirement(1,back));
        backButton(content,tr("Cancel"),back);
    }
    private void showCancelMatch(){showCancelMatch(this::showMatchControls);}
    private void showCancelMatch(Runnable back){
        if(book.current().complete()){showMatchControls();return;}
        final String before=book.encode(),namesBefore=opponents.encode();
        LinearLayout content=panel("Cancel this match?");
        paragraph(content,tr(book.current().format().name())+" · "+tr(book.current().format().mode())+"\n"+currentGamesText());
        paragraph(content,tr("Discard this match and all its scores? No result, win/loss or statistics entry will be saved. Your saved history and player names are kept."));
        deleteButton(content,tr("Discard match"),()->{
            if(!before.equals(book.encode())||!namesBefore.equals(opponents.encode())){message(tr("Match changed"),tr("Review the match before cancelling it."),this::showMatchControls);return;}
            try{
                MatchBook next=MatchBook.decode(before);OpponentDirectory names=OpponentDirectory.decode(namesBefore);String old=next.current().id();
                next.discardCurrent(UUID.randomUUID().toString());names.forgetMatch(old);
                if(!preferences.edit().putString("match_book",next.encode()).putString("opponent_book",names.encode()).remove(MatchDisplayPolicy.ACTIVE_MATCH).remove("match_ready_id").putBoolean("match_paused",false).commit())throw new IllegalStateException(tr("The watch did not confirm saving. Your match is kept."));
                if(matchSensors!=null){if(matchSensors.isActive(old))matchSensors.stop(false);matchSensors.delete(old);}
                if(live!=null)live.discard();book=next;opponents=names;manualMatch=null;restoreLocalScore();showSportAfterDiscard();
            }catch(Exception error){message(tr("Match not cancelled"),safe(error),this::showMatchControls);}
        });
        backButton(content,tr("Keep playing"),back);
    }
    private void confirmRetirement(int player,Runnable back){
        if(book.current().complete()){showMatchControls();return;}
        final String before=book.encode();LinearLayout content=panel("Save retirement?");
        paragraph(content,(player==0?tr("You quit. ")+opponentName(book.current().id())+tr(" wins."):opponentName(book.current().id())+tr(" quits. You win."))+"\n\n"+currentGamesText()+tr("\n\nSave this result as retired? You can undo the retirement from the saved result."));
        primaryButton(content,tr("Save retirement"),()->{
            if(!before.equals(book.encode())){message(tr("Match changed"),tr("Review the current match before ending it."),()->showEndMatch(back));return;}
            if(book.retire(player)&&afterMatchChange()){
                if(book.result(book.current().id())!=null)showFinishedResult(book.current().id());else if(!book.currentDeleted())showSavePending();else showMatchControls();
            }
        });backButton(content,tr("Cancel"),()->showEndMatch(back));
    }
    private void quickRematch(){
        MatchState m=book.current();if(!m.complete()){showMatchControls();return;}
        selectSport(m.format().sport);newMatchFormat=m.format();newMatchBestOf=m.bestOf();newMatchOpponent=availablePlayer(opponents.roleId(m.id(),0));newMatchPartner=availablePlayer(opponents.roleId(m.id(),1));newMatchOther=availablePlayer(opponents.roleId(m.id(),2));newFirstServer=m.firstServer(0);newFirstReceiver=m.firstReceiver(0);newMatchReturn=this::showMatchControls;newMatchEvent="";startMatch(newMatchBestOf,newMatchOpponent);
    }
    private String availablePlayer(String id){OpponentDirectory.Entry e=opponents.get(id);return e==null||e.archived?"":id;}
    private MatchPresets presets(){return MatchPresets.decode(preferences.getString("favourite_formats",""));}
    private void showPresets(boolean setup){
        LinearLayout content=panel("Match presets",null,MenuSection.FAVOURITES);
        java.util.List<MatchPresets.Entry> list=presets().list(selectedSport);
        if(list.isEmpty())paragraph(content,tr("Save a preset from New match to reuse its scoring rules and match length."));
        for(MatchPresets.Entry entry:list){
            navigationButton(content,entry.name+"\n"+ui.rules(entry.format)+tr(" · BO")+entry.best,()->{
                if(!allowSport(entry.format.sport))return;
                if(!setup)showNewMatch(this::showMenu);
                newMatchFormat=entry.format;
                newMatchBestOf=entry.best;
                newFirstServer=entry.format.pickleball()?0:-1;
                newFirstReceiver=entry.format.pickleball()?1:-1;
                if(!entry.format.doubles)newMatchPartner=newMatchOther="";
                showNewMatchOptions();
            });
        }
        if(!list.isEmpty())navigationButton(content,tr("Remove a preset"),()->removePreset(setup));
        backButton(content,setup?"Back to setup":"Back to Menu",setup?this::showNewMatchOptions:this::showMenu);
    }
    private void removePreset(boolean setup){
        LinearLayout content=panel("Remove a preset");
        for(MatchPresets.Entry entry:presets().list(selectedSport)){
            deleteButton(content,entry.name,()->{
                MatchPresets saved=presets();
                saved.remove(entry.id);
                if(preferences.edit().putString("favourite_formats",saved.encode()).commit())showPresets(setup);
                else message(tr("Save failed"),tr("The preset is still saved."),()->showPresets(setup));
            });
        }
        backButton(content,tr("Cancel"),()->showPresets(setup));
    }
    private void savePreset(){
        LinearLayout content=panel("Save preset",null,MenuSection.FAVOURITES);
        EditText input=menuInput(content,tr("Preset name"),tr("Preset name"),android.text.InputType.TYPE_CLASS_TEXT);
        input.setText(tr(newMatchFormat.name())+" "+tr(newMatchFormat.mode())+" BO"+newMatchBestOf);
        primaryButton(content,tr("Save preset"),()->{
            try{
                MatchPresets saved=presets();
                saved.add(input.getText().toString(),newMatchFormat,newMatchBestOf);
                if(!preferences.edit().putString("favourite_formats",saved.encode()).commit())
                    throw new IllegalStateException(tr("Could not save the preset"));
                showNewMatchOptions();
            }catch(Exception e){input.setError(safe(e));}
        });
        backButton(content,tr("Cancel"),this::showNewMatchOptions);
    }
    private void showNewMatch(){
        if(panel==null)selectSport(book.current().format().sport);
        showNewMatch(this::closePanel);
    }
    private void showNewMatch(Runnable back){
        showNewMatch(back,this::closePanel,null);
    }
    private void showNewMatch(Runnable back,Runnable created,String createLabel){
        if(!allowSport(selectedSport))return;
        newMatchCreated=created;
        newMatchCreateLabel=createLabel;
        scrollPositions.remove("new-match-setup");
        newMatchReturn=back;try{newMatchFormat=MatchFormat.decode(preferences.getString("last_format_"+selectedSport,MatchFormat.defaults(selectedSport).encode()));if(!newMatchFormat.sport.equals(selectedSport))newMatchFormat=MatchFormat.defaults(selectedSport);}catch(Exception invalid){newMatchFormat=MatchFormat.defaults(selectedSport);}
        newMatchBestOf=preferences.getInt("last_best_"+selectedSport,selectedSport.equals("squash")?preferences.getInt("last_best_of",book.current().format().sport.equals("squash")?book.current().bestOf():5):3);try{newMatchFormat.validateBest(newMatchBestOf);}catch(Exception invalid){newMatchBestOf=3;}
        newMatchOpponent=newMatchPartner=newMatchOther=newMatchEvent="";newFirstServer=newMatchFormat.pickleball()?0:-1;newFirstReceiver=newMatchFormat.pickleball()?1:-1;showNewMatchOptions();
    }
    private void showNewMatchOptions(){
        OpponentDirectory.Entry chosen=opponents.get(newMatchOpponent);if(chosen==null||chosen.archived)newMatchOpponent="";
        LinearLayout content=panel("New match","new-match-setup",MenuSection.NEW_MATCH);section(content,"Scoring & format");
        formatControls(content,newMatchFormat,f->{newMatchFormat=f;newFirstServer=f.pickleball()?0:-1;newFirstReceiver=f.pickleball()?1:-1;if(!f.doubles){newMatchPartner=newMatchOther="";}showNewMatchOptions();},this::showNewMatchOptions);
        navigationButton(content,tr("Match length: Best of ")+newMatchBestOf,()->chooseLength(newMatchFormat,newMatchBestOf,value->{newMatchBestOf=value;showNewMatchOptions();},this::showNewMatchOptions));
        paragraph(content,ui.rules(newMatchFormat));
        if(newMatchFormat.doubles){
            section(content,"Our team");
            personButton(content,tr("Partner: ")+playerName(newMatchPartner),()->pickPlayer(tr("Partner"),newMatchPartner,id->{newMatchPartner=id;showNewMatchOptions();},this::showNewMatchOptions));
        }
        section(content,newMatchFormat.doubles?"Opposing team":"Players · optional");
        personButton(content,tr("Opponent: ")+(newMatchOpponent.isEmpty()?tr("No name"):chosen.name)+tr(" (optional)"),()->showOpponentPicker(null,false));
        if(newMatchFormat.doubles)personButton(content,tr("Opponent 2: ")+playerName(newMatchOther),()->pickPlayer(tr("Opponent 2"),newMatchOther,id->{newMatchOther=id;showNewMatchOptions();},this::showNewMatchOptions));
        section(content,newMatchFormat.pickleball()?"Starting servers":"Serving · optional");
        navigationButton(content,tr("First server: ")+slotName(newFirstServer,null),()->chooseServer(newMatchFormat,null,newFirstServer,slot->{if(slot!=newFirstServer){newFirstServer=slot;newFirstReceiver=newMatchFormat.pickleball()?1-slot%2:-1;}showNewMatchOptions();},this::showNewMatchOptions));
        if(newMatchFormat.doubles&&newFirstServer>=0)navigationButton(content,(newMatchFormat.nested()||newMatchFormat.pickleball()?tr("Next opposing server: "):tr("First receiver: "))+slotName(newFirstReceiver,null),()->chooseReceiver(newMatchFormat,null,newFirstServer,newFirstReceiver,slot->{newFirstReceiver=slot;showNewMatchOptions();},this::showNewMatchOptions));
        navigationButton(content,tr("Event: ")+(newMatchEvent.isEmpty()?tr("No event"):newMatchEvent),()->{
            java.util.LinkedHashSet<String> recent=new java.util.LinkedHashSet<>();
            for(MatchResult result:book.newestFirst()){
                String event=book.notes(result.id).event;
                if(!event.isEmpty())recent.add(event);
            }
            chooseEvent(new java.util.ArrayList<>(recent),newMatchEvent,false,0,
                event->{newMatchEvent=event;showNewMatchOptions();},this::showNewMatchOptions);
        });
        primaryButton(content,newMatchCreateLabel==null?tr("Create match"):newMatchCreateLabel,()->confirmNewMatch(newMatchBestOf));
        paragraph(content,tr("Tap the first point to start play and timing."));
        if(canOfferMatchNotification())paragraph(content,tr("The watch may ask to show a shortcut back to the match. You can play without it."));
        section(content,"Match presets");
        paragraph(content,tr("Mode, scoring rules and match length for future matches."));
        navigationButton(content,tr("Load preset"),()->showPresets(true));
        navigationButton(content,tr("Save as preset"),this::savePreset);
        backButton(content,tr("Cancel"),newMatchReturn);
    }
    private void confirmNewMatch(int bestOf){
        if(!allowSport(newMatchFormat.sport))return;
        final String selected=newMatchOpponent;
        if((hasCurrentMatch()||book.current().hasPoints())&&(!book.current().complete()||book.result(book.current().id())==null&&!book.currentDeleted())){
            LinearLayout confirm=panel("Replace this match?");paragraph(confirm,tr("The current match will be cleared. Saved results stay in history."));
            OpponentDirectory.Entry entry=opponents.get(selected);paragraph(confirm,tr("Opponent: ")+(entry==null?tr("No name"):entry.name));
            deleteButton(confirm,tr("Replace & create match"),()->startMatch(bestOf,selected,newMatchCreated));backButton(confirm,"Back to setup",this::showNewMatchOptions);
        }else startMatch(bestOf,selected,newMatchCreated);
    }
    private void startMatch(int bestOf,String opponentId){
        startMatch(bestOf,opponentId,this::closePanel);
    }
    private void startMatch(int bestOf,String opponentId,Runnable created){
        if(pendingMatchNotifications!=null||!allowSport(newMatchFormat.sport))return;
        MatchBook next;OpponentDirectory names;
        try{
            OpponentDirectory.Entry selected=opponents.get(opponentId);if(!opponentId.isEmpty()&&(selected==null||selected.archived))throw new IllegalArgumentException(tr("Choose a saved opponent or No name"));
            next=MatchBook.decode(book.encode());names=OpponentDirectory.decode(opponents.encode());next.newMatch(UUID.randomUUID().toString(),bestOf,newMatchFormat);names.assignTeam(next.current().id(),opponentId,newMatchPartner,newMatchOther);next.current().serving(newFirstServer,newFirstReceiver);
            if(!newMatchEvent.isEmpty())next.setNotes(next.current().id(),new MatchNotes("",newMatchEvent));
        }catch(Exception error){message(tr("Match not started"),safe(error),this::showNewMatchOptions);return;}
        if(!preferences.edit().putString("match_book",next.encode()).putString("opponent_book",names.encode()).putString("match_ready_id",next.current().id()).putInt("last_best_of",newMatchFormat.sport.equals("squash")?bestOf:preferences.getInt("last_best_of",3)).putInt("last_best_"+newMatchFormat.sport,bestOf).putString("last_format_"+newMatchFormat.sport,newMatchFormat.encode()).remove(MatchDisplayPolicy.ACTIVE_MATCH).putBoolean("match_paused",false).commit()){
            message(tr("Match not created"),tr("The watch did not confirm saving. Your previous match is kept."),this::showNewMatchOptions);return;
        }
        book=next;opponents=names;counter.match(book.current());updateDisplay();
        newMatchCreated=this::closePanel;newMatchCreateLabel=null;
        finishMatchSetup(next.current().id(),created);
    }
    private String currentGamesText(){
        MatchState match=book.current();StringBuilder text=new StringBuilder();
        for(int i=0;i<match.gameCount();i++){
            if(i>0)text.append('\n');ScoreState game=match.game(i);
            text.append(tr("Set ")).append(i+1).append(": ").append(game.blue()).append("–").append(game.red());
            if(game.entered())text.append(tr(" · entered score"));
            if(game.winner()==-1)text.append(match.retired()?tr(" · unfinished"):tr(" · playing"));
        }
        return text.toString();
    }
    /** The top scoreboard menu exposes every completed period without a second trip through Current match. */
    private void runningSetScoresButton(LinearLayout page,Runnable back,String backLabel){
        MatchState match=book.current();
        StringBuilder scores=new StringBuilder();
        int completed=0;
        for(int i=0;i<match.gameCount();i++){
            ScoreState period=match.game(i);
            if(period.winner()==ScoreState.NONE)continue;
            if(completed>0)scores.append(completed%2==0?'\n':' ').append(completed%2==0?"":"· ");
            scores.append(period.blue()).append('–').append(period.red());
            completed++;
        }
        if(completed==0)return;
        String title=tr("Set scores");
        navigationButton(page,title+"\n"+scores,()->showRunningSetScores(back,backLabel));
    }
    private void showRunningSetScores(Runnable back,String backLabel){
        MatchState match=book.current();
        LinearLayout page=panel("Set scores",null,MenuSection.CURRENT_MATCH);
        showSetScores(page,match,match.format().doubles?teamName(match.id(),0):ownName(),match.format().doubles?teamName(match.id(),1):opponentName(match.id()));
        backButton(page,backLabel,back);
    }
    private void showCurrentMatch(){
        MatchState match=book.current();LinearLayout content=panel("Match details",null,MenuSection.CURRENT_MATCH);
        showSetScores(content,match,match.format().doubles?teamName(match.id(),0):ownName(),match.format().doubles?teamName(match.id(),1):opponentName(match.id()));
        paragraph(content,ui.rules(match.format()));
        paragraph(content,tr("Started")+"\n"+ui.scoreTerms(book.currentStartedText()));
        if(match.retired())paragraph(content,match.retiredPlayer()==0?tr("Me retired · Opponent won"):tr("Opponent retired · You won"));
        if(match.nextReady())primaryButton(content,tr("Next set"),()->{book.nextGame();if(afterMatchChange())closePanel();});
        MatchResult result=book.result(match.id());if(result!=null)navigationButton(content,tr("View result"),()->showResult(result.id,this::showCurrentMatch,"Back to Match details"));
        if(match.complete()&&result==null&&!book.currentDeleted())primaryButton(content,tr("Save match result"),this::saveCurrentResult);
        if(match.complete()&&book.currentDeleted())paragraph(content,tr("This result was deleted."));
        if(book.canAnnotate(match.id()))matchNotesButton(content,match.id(),this::showCurrentMatch,"Back to Match details");
        backButton(content,"Back to Current match",this::showMatchControls);
    }
    void showSharedMatchDetails(){
        MatchState match=rooms.displayed();
        if(match==null){rooms.menu();return;}
        LinearLayout page=roomPanel(tr("Match details"),"room-details");
        showSetScores(page,match,rooms.team(0),rooms.team(1));
        backButton(page,"Back to Menu",rooms::menu);
    }
    boolean roomDetailsVisible(){return panel!=null&&"room-details".equals(panelScrollKey);}
    private void showSetScores(LinearLayout page,MatchState match,String left,String right){
        boolean sets=match.format().nested();
        String unit=ui.periodUnit(match.format(),false);
        String won=ui.pick(sets?"Sets won":"Games won","Gewonnene Sätze",sets?"Sets gagnés":"Manches gagnées",sets?"Sets ganados":"Juegos ganados");
        paragraph(page,won+" · "+tr("Best of ")+match.bestOf());
        TextView tally=paragraph(page,match.gamesWon(0)+"  –  "+match.gamesWon(1));
        tally.setTextSize(30);tally.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);tally.setTextColor(Color.WHITE);
        paragraph(page,left+"  /  "+right);
        for(int i=match.gameCount()-1;i>=0;i--){
            ScoreState game=match.game(i);
            String label=unit+" "+(i+1);
            if(match.matchTie(i))label+=" · "+tr("Match tie-break");
            if(game.entered())label+=tr(" · entered score");
            if(game.winner()<0)label+=match.retired()?tr(" · unfinished"):
                (i==match.gameCount()-1&&!match.complete()?" · "+ui.pick("Current","Aktuell","En cours","Actual"):"");
            LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(8),dp(6),dp(8),dp(6));row.setBackgroundColor(i%2==0?0xff172436:0xff101b2a);
            TextView name=new TextView(this);name.setText(label);name.setTextSize(14);name.setTextColor(0xffdae6f5);
            row.addView(name,new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));
            TextView score=new TextView(this);score.setText(game.blue()+" – "+game.red());score.setTextSize(20);
            score.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);score.setTextColor(Color.WHITE);
            score.setPadding(dp(5),0,0,0);row.addView(score);
            page.addView(row,new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }
    private void saveCurrentResult(){
        MatchState match=book.current();
        if(!match.complete()||book.currentDeleted()){showMatchControls();return;}
        if(book.saveCompleted(LocalDate.now())){if(afterMatchChange())showFinishedResult(match.id());}
        else showSavePending();
    }
    private void showSavePending(){
        LinearLayout content=panel("Result not saved yet",null,MenuSection.RESULTS);paragraph(content,tr("Result storage is full. Your completed match is kept on the scoreboard. Delete old results, then open Current match and Save match result."));
        primaryNavigationButton(content,tr("Results"),()->openResults(this::showMenu,"Back to Menu"));backButton(content,"Back to Current match",this::showMatchControls);
    }
    private void openResults(Runnable back,String label){
        resultsReturn=back;
        resultsReturnLabel=label;
        showResultsFromTop(0);
    }
    private void showResultsFromTop(int page){
        showResults(page);
        final ScrollView scroll=panelScroll;
        scroll.post(()->scroll.scrollTo(0,0));
    }
    private void showResults(int requestedPage){
        List<MatchResult> items=filteredResults();
        int pages=Math.max(1,(items.size()+9)/10);
        int page=Math.max(0,Math.min(requestedPage,pages-1));
        resultsPage=page;
        String eventKey=filterEvent==null?"all":"event:"+filterEvent;
        LinearLayout content=panel("Results","results:"+selectedSport+":"+filterMode+":"+page+":"+filterOpponent+":"+filterFrom+":"+filterTo+":"+eventKey+":"+sortResultsByEvent,MenuSection.RESULTS);
        boolean filtered=resultFiltersActive();
        int start=page*10, end=Math.min(start+10,items.size());
        if(items.isEmpty()){
            paragraph(content,tr(filtered?"No matches fit these filters.":"No saved matches yet. Finished matches are saved here automatically."));
            if(filtered)secondaryButton(content,tr("Reset all filters"),this::resetResultFilters);
            else primaryNavigationButton(content,tr("Add past match"),()->showAddPastMatch(()->showResults(resultsPage)));
        }else{
            historyCard(content,items.get(start),page);
        }
        resultTools(content,filtered);
        navigationButton(content,tr("Vitals history"),()->showSensorHistory(items,0,()->showResults(page),"Back to Results",null));
        if(!items.isEmpty()){
            if(filtered)secondaryButton(content,tr("Reset all filters"),this::resetResultFilters);
            quickStatsCard(content,filtered?"Filtered matches":"Match summary",MatchStatistics.from(items));
            journalStatsLink(content,()->showResults(page),"Back to Results");
            if(start+1<end)section(content,"More matches");
            for(int i=start+1;i<end;i++)historyCard(content,items.get(i),page);
            paragraph(content,items.size()+tr(" of ")+book.count()+tr(" saved\nPage ")+(page+1)+tr(" of ")+pages);
            if(page>0)secondaryButton(content,tr(sortResultsByEvent?"Previous page":"Newer results"),()->showResultsFromTop(page-1));
            if(page+1<pages)secondaryButton(content,tr(sortResultsByEvent?"Next page":"Older results"),()->showResultsFromTop(page+1));
        }
        Button back=backButton(content,resultsReturnLabel,resultsReturn);
        if(roundMenu()){
            int width=fitMenuButton(back,roundControlWidth());
            reserveRoundEnd(width);
        }
    }
    private void resultTools(LinearLayout content,boolean filtered){
        LinearLayout row=ManualEntryUi.row(content);
        Button filters=styledButton(row,tr("Filters"),this::showResultFilters,ButtonKind.RESULT_TOOL);
        Button options=styledButton(row,tr("Options"),this::showResultOptions,ButtonKind.RESULT_TOOL);
        filters.setContentDescription(tr("Filter results"));
        filters.setSelected(filtered);
        if(filtered)filters.setStateDescription(tr("Filters active"));
        options.setContentDescription(tr("Result options"));
        fitMenuPair(row,filters,options,roundControlWidth(),false);
    }
    private void showResultOptions(){
        LinearLayout content=panel("Result options",null,MenuSection.RESULTS);
        primaryNavigationButton(content,tr("Add past match"),()->showAddPastMatch(this::showResultOptions));
        navigationButton(content,tr("View results on phone"),()->openPhone("journal",false,()->showResults(resultsPage),"Back to Results"));
        section(content,"CSV");
        navigationButton(content,tr("Export CSV"),this::showCsvExport);
        navigationButton(content,tr("Import CSV"),()->openPhone("import",false,this::showResultOptions,"Back to Result options"));
        if(!sportResults(-1).isEmpty()){
            section(content,"Delete results");
            navigationButton(content,tr("Delete all results"),()->confirmDeleteAll(resultsPage));
        }
        backButton(content,"Back to Results",()->showResults(resultsPage));
    }
    private void showCsvExport(){
        LinearLayout content=panel("Export CSV");
        paragraph(content,tr("Scan a phone QR, then download the CSV in your browser."));
        navigationButton(content,tr("All results (")+book.count()+")",()->openPhone("results",false,this::showCsvExport,"Back to Export CSV"));
        Button selected=navigationButton(content,tr("Filtered results (")+filteredResults().size()+")",()->openPhone("results",true,this::showCsvExport,"Back to Export CSV"));selected.setEnabled(!filteredResults().isEmpty());
        backButton(content,"Back to Result options",this::showResultOptions);
    }
    private void showStatistics(){
        MatchStatistics totals=MatchStatistics.from(sportResults(filterMode));
        LinearLayout content=panel("Statistics",null,MenuSection.STATISTICS);
        paragraph(content,modeLabel()+tr(". Date/player filters do not apply."));if(!selectedSport.equals("squash")&&!selectedSport.equals("padel"))navigationButton(content,tr("Mode: ")+modeLabel(),()->chooseResultMode(this::showStatistics));
        if(totals.matchesPlayed()==0)paragraph(content,tr("No saved matches yet. Finish a match or import results to see your balance."));
        statisticsCard(content,tr("Matches"),tr("Played: ")+totals.matchesPlayed()+tr("\nWon: ")+totals.matchesWon+tr(" · Lost: ")+totals.matchesLost+tr("\nBalance: ")+signed(totals.matchBalance())+tr("\nWin rate: ")+(totals.matchesPlayed()==0?"—":Math.round(totals.matchWinRate())+"%"));
        statisticsCard(content,MatchFormat.defaults(selectedSport).nested()?tr("Sets"):tr("Games"),tr("Played: ")+totals.setsPlayed()+tr("\nWon: ")+totals.setsWon+tr(" · Lost: ")+totals.setsLost+tr("\nBalance: ")+signed(totals.setBalance()));
        statisticsCard(content,tr("Points"),tr("Played: ")+totals.pointsPlayed()+tr("\nFor: ")+totals.pointsFor+tr(" · Against: ")+totals.pointsAgainst+tr("\nBalance: ")+signed(totals.pointBalance()));
        if(MatchFormat.defaults(selectedSport).nested())statisticsCard(content,tr("Games"),totals.gamesFor+tr(" won · ")+totals.gamesAgainst+tr(" lost"));if(totals.unknownPointMatches>0)paragraph(content,tr("Point totals exclude unknown points in ")+totals.unknownPointMatches+tr(" manually entered matches."));
        navigationButton(content,tr("Results (")+sportResults(filterMode).size()+")",()->openResults(this::showStatistics,"Back to Statistics"));
        backButton(content,"Back to Menu",this::showMenu);
    }
    private static String signed(long value){return value>0?"+"+value:Long.toString(value);}
    private LinearLayout statisticsSurface(LinearLayout content,String title){
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(10),dp(8),dp(10),dp(8));
        GradientDrawable shape=new GradientDrawable();shape.setCornerRadius(dp(16));shape.setColor(MENU_CARD_SURFACE);card.setBackground(shape);
        TextView heading=paragraph(card,title);heading.setTextSize(16);heading.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);heading.setTextColor(location.section.accent);heading.setAccessibilityHeading(true);
        LinearLayout.LayoutParams position=new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);position.bottomMargin=dp(10);content.addView(card,position);
        return card;
    }
    private void statisticsCard(LinearLayout content,String title,String text){
        TextView values=paragraph(statisticsSurface(content,title),text);values.setTextSize(14);values.setTextColor(0xffedf4ff);
    }
    private void showFinishedResult(String id){
        checkFinishedReview();
        if(!reviewing()){openStart();return;}
        scrollPositions.remove("result:"+id);
        showResult(id,0);
    }
    private void showResult(String id,int page){
        showResult(id,()->showResults(page),"Back to Results");
    }
    private void showResult(String id,Runnable back,String backLabel){
        MatchResult result=book.result(id);if(result==null){back.run();return;}
        Runnable again=()->showResult(id,back,backLabel);
        boolean locallyControlled=rooms==null || !rooms.readOnly();
        boolean canStart=locallyControlled && !sportLocked() && !unsavedFinish();
        String resultTitle=tr("Match result");
        if(!canStart && result.startedAt>0)resultTitle+=" · "+result.heading();
        LinearLayout content=panel(resultTitle,"result:"+id,MenuSection.RESULTS);
        boolean openReview=locallyControlled && reviewing() && id.equals(FinishedMatchReview.result(preferences,book).id);
        boolean current=openReview && id.equals(book.current().id());
        if(canStart){
            paragraph(content,resultOutcome(result)+" · "+result.gamesWon(0)+"–"+result.gamesWon(1)).setPadding(0,0,0,dp(3));
            primaryNavigationButton(content,tr("New match"),()->{if(selectSport(result.format.sport))showNewMatch(again);});
            if(current)secondaryButton(content,tr("Quick rematch"),this::quickRematch);
            if(openReview)secondaryButton(content,tr("Mark match as done"),()->markMatchDone(id));
        }
        paragraph(content,tr(result.format.name())+" · "+ui.rules(result.format));
        resultDetailCard(content,result);paragraph(content,tr("Set scores: ")+ownName()+"–"+opponentName(result.id));
        if(matchSensors!=null&&matchSensors.has(id))navigationButton(content,matchVitalsTitle(),()->showMatchSensorReport(result,again));
        navigationButton(content,tr("Share result card"),()->openPhone("results",false,again,"Back to Result",id));
        section(content,"Manage result");
        matchNotesButton(content,id,again,"Back to Result");
        matchPlayerButton(content,id,result.format.doubles,again);
        if(current)secondaryButton(content,result.retired()?tr("Undo retirement"):book.current().undoEnteredSet()?tr("Undo entered set"):tr("Undo last point"),()->undoPoint(again));
        navigationButton(content,tr("Delete this result"),()->confirmDelete(id,again,back,backLabel));
        backButton(content,backLabel,back);
    }
    private void matchNotesButton(LinearLayout content,String id,Runnable back,String backLabel){
        MatchNotes notes=book.notes(id);
        navigationButton(content,tr(notes.isEmpty()?"Add match notes":"Match notes"),()->showMatchNotes(id,back,backLabel));
    }
    private String vitalsTitle(){return ui.pick("Vitals","Vitalwerte","Données vitales","Datos vitales");}
    private String matchVitalsTitle(){return ui.pick("Vitals for this match","Vitalwerte dieser Partie","Données vitales du match","Datos vitales del partido");}
    private String myVitalsTitle(){return ui.pick("My vitals","Meine Vitalwerte","Mes données vitales","Mis datos vitales");}
    private boolean canChooseMatchVitals(){
        return pilotLocalMatch()&&matchSensors.enabled()
            &&book.current().id().equals(preferences.getString("match_ready_id",""))
            &&!sessionOngoing()&&!needsResume()&&book.currentStartedAt()<=0
            &&!book.current().hasPoints()&&!book.current().hasEnteredSets();
    }
    private MatchState ownedSensorMatch(){
        if(book==null)return null;
        return rooms==null?book.current():rooms.ownedSensorMatch(book.current());
    }
    private boolean pilotLocalMatch(){return matchSensors!=null&&book!=null&&!book.current().complete()&&(rooms==null||!rooms.readOnly());}
    private void checkPilotWorkout(){
        if(resumed&&!ambient&&panel==null&&pilotLocalMatch()&&matchSensors.enabled()&&!matchSensors.disabledFor(book.current().id())&&matchSensors.selected())matchSensors.checkConflict(book.current().id());
    }
    private void startPilotAutomatically(boolean first){
        if(resumed&&!ambient&&!downloading&&pilotLocalMatch()&&sessionOngoing()&&!book.current().nextReady())
            matchSensors.requestAutoStart(this,book.current(),first);
    }
    private LinearLayout vitalBox(LinearLayout parent){
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(9),dp(5),dp(9),dp(5));
        android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();
        bg.setColor(0xff141e2b);bg.setCornerRadius(dp(14));bg.setStroke(dp(1),0xff34465b);card.setBackground(bg);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(7);
        parent.addView(card,lp);return card;
    }
    private void refreshPilotSensors(){
        if(counter==null||book==null||matchSensors==null)return;
        MatchState own=ownedSensorMatch();
        if(own==null){counter.pilotDisplay(false,false,"","");return;}
        String id=own.id();
        boolean recording=matchSensors.isRecording(id);
        MatchSensorSummary m=matchSensors.liveSummary(id);
        String hr=matchSensors.live(id);
        boolean validHr=hr.endsWith(" bpm");
        List<String> bits=new ArrayList<>();
        if(recording&&validHr)bits.add(hr);
        if(recording&&m!=null&&m.steps>=0){bits.add(m.steps+" "+tr("Steps"));bits.add(distanceLabel(m.distanceMeters()));}
        else if(recording&&m!=null&&m.calories>=0)bits.add(vitalNumber(m.calories,0)+" kcal");
        String metrics=android.text.TextUtils.join(" · ",bits);
        String conflict=pilotLocalMatch()&&matchSensors.enabled()&&!matchSensors.disabledFor(id)&&matchSensors.workoutConflict(id)
            ?ui.pick("OTHER WORKOUT ACTIVE","ANDERES TRAINING AKTIV","AUTRE ENTRAÎNEMENT ACTIF","OTRO ENTRENAMIENTO ACTIVO"):"";
        counter.pilotDisplay(matchSensors.isActive(id),recording,metrics,conflict);
        if(recording&&sensorRequestedFrom!=null&&panel==sensorRequestedFrom&&resumed&&!ambient)sensorRequestedFrom=null;
        if(panel!=null&&panel==pilotCurrentPanel&&pilotCurrent!=null)pilotCurrent.setText(matchSensors.enabled()?pilotPanelStatus():tr("Off"));
        if(panel!=null&&panel==pilotPanel&&pilotStatus!=null){
            pilotStatus.setText(pilotPanelStatus());
            if(pilotTimelinePanel!=null)renderPilotCharts(pilotTimelinePanel,pilotCharts,m,pilotLiveProfile,
                matchSensors.liveStartedAt(id),matchSensors.liveZoneId(id),book.currentStartedAt(),book.currentZoneId(),null);
        }
    }
    private String pilotPanelStatus(){
        String id=book.current().id();
        if(matchSensors.disabledFor(id))return ui.pick("Off for this match.","Für diese Partie ausgeschaltet.","Désactivé pour ce match.","Desactivado para este partido.");
        String message=matchSensors.message(id);
        String status=matchSensors.isActive(id)?pilotLiveText():message.isEmpty()
            ?ui.pick("Starts with the match when enabled.","Startet mit der Partie, wenn aktiviert.","Démarre avec le match si activé.","Empieza con el partido si está activada."):tr(message);
        String steps=matchSensors.stepsStatus(id);
        return steps==null||steps.isEmpty()?status:status+"\n"+tr(steps);
    }
    private String pilotLiveText(){
        String id=book.current().id();String pulse=matchSensors.live(id);
        String status=matchSensors.isRecording(id)?tr("Recording"):ui.pick("On a break","Messpause","Mesure en pause","Medición en pausa");
        if(pulse.endsWith(" bpm"))status+=" · "+pulse;
        else if(pulse.equals("HR …")&&matchSensors.isRecording(id))status=tr("Recording · waiting for heart rate");
        else if(pulse.equals("HR —")&&matchSensors.isRecording(id))status=tr("Recording · heart-rate signal stale");
        MatchSensorSummary summary=matchSensors.liveSummary(id);
        if(summary==null)return status;
        if(summary.steps>=0)status+="\n"+summary.steps+" "+tr("Steps")+" · "+distanceLabel(summary.distanceMeters());
        if(summary.calories>=0)status+="\n"+calorieLabel(summary.calories);
        return status;
    }
    private String vitalNumber(double value,int decimals){
        java.text.NumberFormat f=java.text.NumberFormat.getNumberInstance(ui.locale);
        f.setMaximumFractionDigits(decimals);return f.format(value);
    }
    private String distanceLabel(double meters){return "≈ "+vitalNumber(meters/1000,2)+" km";}
    private void showMatchSensors(){
        if(matchSensors==null||book.current().complete()){showMatchControls();return;}
        LinearLayout c=panel(vitalsTitle(),"running-vitals",MenuSection.CURRENT_MATCH);pilotPanel=panel;
        pilotStatus=paragraph(vitalBox(c),pilotPanelStatus());
        pilotLiveProfile=pilotProfile(book.current().format(),null);
        pilotTimelinePanel=new LinearLayout(this);pilotTimelinePanel.setOrientation(LinearLayout.VERTICAL);
        pilotCharts=new PilotSensorChartView[4];referenceToggle(c,this::refreshPilotSensors);c.addView(pilotTimelinePanel);
        refreshPilotSensors();
        if(!matchSensors.enabled()||!matchSensors.selected()){
            paragraph(c,tr("Enable measurement and choose a sensor in Settings."));
            navigationButton(c,tr("Sensor settings"),this::showMatchSensorPrivacy);
        }else if(matchSensors.disabledFor(book.current().id())){
            // The per-match opt-out also blocks manual measurement.
        }else if(matchSensors.isActive(book.current().id())){
            secondaryButton(c,tr("End sensor measurement"),()->{matchSensors.stop(true);showMatchControls();});
        }else if(!matchSensors.has(book.current().id())&&!book.current().hasEnteredSets()){
            boolean canStart=matchSensors.permitted();
            if(matchSensors.permissions().length>0){
                Runnable grant=()->requestPermissions(matchSensors.permissions(),MatchSensorPilot.PERMISSION_CODE);
                if(canStart)secondaryButton(c,tr("Choose sensor permissions"),grant);
                else primaryButton(c,tr("Choose sensor permissions"),grant);
            }
            Runnable start=()->{
                if(!resumed||book.current().complete()||rooms!=null&&rooms.readOnly())return;
                if(downloading){pilotStatus.setText(tr("Finish the app update before measuring."));return;}
                if(preferences.getBoolean("match_paused",false)){pilotStatus.setText(tr("Resume the match before starting measurement."));return;}
                if(!sessionOngoing()&&!book.current().hasPoints()){
                    pilotStatus.setText(ui.pick("Start the match first.","Starte zuerst die Partie.","Lancez d’abord le match.","Inicia primero el partido."));return;
                }
                sensorRequestedFrom=panel;
                matchSensors.requestStart(this,book.current());
            };
            if(canStart)primaryButton(c,tr("Start sensor measurement"),start);
            else secondaryButton(c,tr("Start sensor measurement"),start);
        }else paragraph(c,tr(matchSensors.has(book.current().id())?"A measurement is saved for this match. Start a new match to record again.":"A new measurement is not available for this match."));
        paragraph(c,tr("End other workouts before starting."));
        paragraph(c,ui.pick("Readings stay on this watch unless you choose to share.","Die Vitalwerte bleiben auf der Uhr, außer du gibst sie frei.","Les données restent sur la montre sauf si vous les partagez.","Los datos se quedan en el reloj salvo que los compartas."));
        navigationButton(c,tr("About this measurement"),()->{
            LinearLayout info=panel("About this measurement");
            paragraph(info,ui.pick("Recording pauses during breaks and resumes with play.","In Spielpausen pausiert die Messung. Beim Weiterspielen läuft sie weiter.","La mesure s’interrompt pendant les pauses et reprend avec le jeu.","La medición se pausa y se reanuda con el juego."));
            paragraph(info,tr("Only one workout can run on the watch. End other workouts before starting. Do not start another workout at the same time."));
            paragraph(info,ui.pick("No GPS. Sharing is off by default.","Kein GPS. Die Freigabe ist standardmäßig aus.","Sans GPS. Le partage est désactivé par défaut.","Sin GPS. El uso compartido está desactivado por defecto."));
            backButton(info,"Back",this::showMatchSensors);
        });
        backButton(c,"Back to Current match",this::showMatchControls);
    }
    private void showMatchSensorPrivacy(){
        LinearLayout c=panel(vitalsTitle(),"settings-vitals",MenuSection.SETTINGS);
        primaryButton(c,tr("Measurement")+": "+tr(matchSensors.enabled()?"On":"Off"),
            ()->{matchSensors.enabled(!matchSensors.enabled());showMatchSensorPrivacy();});
        if(matchSensors.enabled()){
            secondaryButton(c,tr("Heart rate")+": "+tr(matchSensors.wantHeart()?"On":"Off"),
                ()->{matchSensors.wantHeart(!matchSensors.wantHeart());showMatchSensorPrivacy();});
            secondaryButton(c,tr("Steps")+": "+tr(matchSensors.wantSteps()?"On":"Off"),
                ()->{matchSensors.wantSteps(!matchSensors.wantSteps());showMatchSensorPrivacy();});
            secondaryButton(c,tr("Calorie estimate")+": "+tr(matchSensors.wantCalories()?"On":"Off"),
                ()->{matchSensors.wantCalories(!matchSensors.wantCalories());showMatchSensorPrivacy();});
            if(!matchSensors.selected())paragraph(c,tr("Choose at least one sensor to measure a match."));
            if(matchSensors.permissions().length>0)secondaryButton(c,tr("Choose sensor permissions"),()->requestPermissions(matchSensors.permissions(),MatchSensorPilot.PERMISSION_CODE));
        }
        paragraph(c,ui.pick("This watch keeps up to 40 summaries. Backups exclude them. Private web transfer and live intensity sharing are each off by default.",
            "Die Uhr speichert bis zu 40 Zusammenfassungen. Sie sind nicht im Backup enthalten. Privater Webtransfer und Live-Anzeige sind jeweils standardmäßig aus.",
            "La montre conserve jusqu’à 40 résumés, exclus des sauvegardes. Le transfert web privé et l’intensité en direct sont désactivés par défaut.",
            "El reloj guarda hasta 40 resúmenes, excluidos de las copias de seguridad. La transferencia web privada y la intensidad en vivo están desactivadas por defecto."));
        deleteButton(c,tr("Delete all sensor summaries"),()->{
            LinearLayout confirmation=panel("Delete all sensor summaries");
            paragraph(confirmation,tr("This clears the history used for your personal range. Match scores are not changed."));
            deleteButton(confirmation,tr("Delete"),()->{matchSensors.stop(false);matchSensors.erase();showMatchSensorPrivacy();});
            backButton(confirmation,"Cancel",this::showMatchSensorPrivacy);
        });
        backButton(c,"Back to Settings",this::showSettings);
    }
    private void showSensorHistory(List<MatchResult> source,int requested,Runnable back,String backLabel,String opponent){
        List<MatchResult> recorded=new ArrayList<>();
        for(MatchResult result:source)if(matchSensors.has(result.id))recorded.add(result);
        recorded.sort((a,b)->b.date.compareTo(a.date));
        int page=Math.max(0,Math.min(requested,Math.max(0,(recorded.size()-1)/6)));
        LinearLayout c=panel("Vitals history","sensor-history:"+page,MenuSection.RESULTS);
        paragraph(c,opponent==null?tr("Only your watch readings from matches you opted into."):
            tr("Your watch readings while playing against")+": "+opponent+". "+tr("These are not the other player’s readings."));
        if(recorded.isEmpty())paragraph(c,tr("No measured matches in this view."));
        else{
            List<Integer> readings=new ArrayList<>();int low=0,peak=0,stepsSessions=0;long sum=0,steps=0;
            for(MatchResult result:recorded){
                MatchSensorPilot.Report report=matchSensors.report(result.id);
                if(report==null)continue;
                MatchSensorSummary m=report.totals;
                if(m.steps>=0){steps+=m.steps;stepsSessions++;}
                if(report.finished&&m.reliable()){
                    readings.add(m.average);sum+=m.average;low=low==0?m.minimum:Math.min(low,m.minimum);peak=Math.max(peak,m.peak);
                }
            }
            if(!readings.isEmpty()){
                section(c,"Heart-rate trend");
                paragraph(c,tr("Low / average / peak")+": "+low+" / "+Math.round(sum/(double)readings.size())+" / "+peak+" bpm");
                paragraph(c,readings.size()+"/"+recorded.size()+" "+tr("matches with enough readings"));
                String sport=recorded.get(0).format.sport;
                List<Integer> trend=new ArrayList<>();
                for(MatchResult result:recorded)if(result.format.sport.equals(sport)&&trend.size()<6){
                    MatchSensorPilot.Report report=matchSensors.report(result.id);
                    trend.add(report!=null&&report.finished&&report.totals.reliable()?report.totals.average:0);
                }
                java.util.Collections.reverse(trend);
                int[] points=new int[trend.size()];int observed=0;List<String> aria=new ArrayList<>();
                for(int i=0;i<trend.size();i++){points[i]=trend.get(i);if(points[i]>0)observed++;aria.add(points[i]>0?points[i]+" bpm":tr("No reliable readings"));}
                if(observed>=2){
                    String caption=tr(MatchFormat.name(sport))+" · "+tr("Recent match averages");
                    paragraph(c,caption);
                    c.addView(new PilotPulseTrend(this,points,caption+": "+android.text.TextUtils.join(", ",aria)),new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,dp(33)));
                    paragraph(c,tr("Oldest → newest"));
                }
            }
            if(stepsSessions>0)paragraph(c,tr("Watch-counted steps")+": "+steps+" · "+stepsSessions+"/"+recorded.size()+" "+tr("sessions"));
            section(c,"Measured matches");
            for(int i=page*6;i<Math.min(recorded.size(),page*6+6);i++){
                MatchResult result=recorded.get(i);
                MatchSensorPilot.Report report=matchSensors.report(result.id);
                if(report==null)continue;
                MatchSensorSummary m=report.totals;
                String value=m.samples==0?tr("No heart-rate readings."):m.reliable()?m.average+" bpm "+tr("average"):tr("Sparse readings");
                navigationButton(c,ui.date(LocalDate.parse(result.date))+" · "+tr(result.format.name())+"\n"+value,()->showMatchSensorReport(result,()->showSensorHistory(source,page,back,backLabel,opponent)));
            }
            if(page>0)secondaryButton(c,tr("Newer results"),()->showSensorHistory(source,page-1,back,backLabel,opponent));
            if((page+1)*6<recorded.size())secondaryButton(c,tr("Older results"),()->showSensorHistory(source,page+1,back,backLabel,opponent));
        }
        backButton(c,backLabel,back);
    }
    private String calorieLabel(double kcal){return tr("Estimated total energy")+": "+java.text.NumberFormat.getIntegerInstance(ui.locale).format(kcal)+" kcal";}
    private static long vitalDate(MatchResult result){
        return result.startedAt>0?result.startedAt:java.time.LocalDate.parse(result.date).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli();
    }
    private PilotVitalProfile pilotProfile(MatchFormat matchScope,MatchResult before){
        List<MatchResult> recent=new ArrayList<>(book.newestFirst());
        recent.sort((a,b)->{int date=Long.compare(vitalDate(b),vitalDate(a));return date!=0?date:Integer.compare(b.number,a.number);});
        PilotVitalProfile profile=new PilotVitalProfile();
        for(MatchResult match:recent){
            if(profile.matches>=PilotVitalProfile.WINDOW)break;
            if(matchScope!=null&&(!matchScope.sport.equals(match.format.sport)||matchScope.doubles!=match.format.doubles))continue;
            if(before!=null&&(match.id.equals(before.id)||vitalDate(match)>vitalDate(before)
                    ||vitalDate(match)==vitalDate(before)&&match.number>=before.number))continue;
            MatchSensorPilot.Report report=matchSensors.report(match.id);
            profile.add(report!=null&&report.finished?report.totals:null);
        }
        return profile;
    }
    private void showMyVitals(){
        LinearLayout c=panel(myVitalsTitle(),"my-vitals",MenuSection.PLAYERS);
        personButton(c,tr("Your name: ")+ownName(),()->editOwnName(this::showMyVitals));
        PilotVitalProfile profile=pilotProfile(null,null);
        paragraph(c,ui.pick("Your last 10 completed matches","Deine letzten 10 abgeschlossenen Partien","Vos 10 derniers matchs terminés","Tus últimos 10 partidos completados"));
        profileTile(c,tr("Heart rate"),"bpm",profile.heart,profile.matches,0);
        profileTile(c,tr("Steps"),"",profile.steps,profile.matches,0);
        if(profile.steps.count()>0)paragraph(c,ui.pick("Median estimated distance","Geschätzte Distanz (Median)","Distance estimée médiane","Distancia estimada mediana")+" · "+distanceLabel(profile.steps.median()*MatchSensorSummary.ESTIMATED_METERS_PER_STEP));
        profileTile(c,tr("Calorie estimate"),"kcal/min",profile.energyRate,profile.matches,1);
        navigationButton(c,tr("Measured matches"),()->showSensorHistory(book.newestFirst(),0,this::showMyVitals,"Back",null));
        backButton(c,"Back to Players",this::showOpponents);
    }
    private void profileTile(LinearLayout c,String label,String unit,PilotVitalProfile.Distribution v,int total,int decimals){
        LinearLayout card=vitalBox(c);
        paragraph(card,label).setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        if(v.count()>0){
            String suffix=unit.isEmpty()?"":" "+unit;
            paragraph(card,ui.pick("Mean","Mittelwert","Moyenne","Media")+"  "+vitalNumber(v.mean(),decimals)+suffix
                +"\n"+ui.pick("Median","Median","Médiane","Mediana")+"  "+vitalNumber(v.median(),decimals)+suffix
                +"\n"+ui.pick("Min–max","Min–max","Min–max","Mín–máx")+"  "+vitalNumber(v.quantile(0),decimals)+"–"+vitalNumber(v.quantile(1),decimals)+suffix).setTextSize(12);
        }
        paragraph(card,v.count()+"/"+total+" "+ui.pick("matches with data","Partien mit Daten","matchs avec données","partidos con datos")).setTextSize(11);
    }
    private String clockLabel(long epoch,String zone){
        return epoch>0&&!zone.isEmpty()?MatchResult.formatMoment(epoch,zone,"HH:mm"):"";
    }
    private void referenceToggle(LinearLayout c,Runnable render){
        android.widget.CheckBox box=new android.widget.CheckBox(this);
        box.setMinHeight(dp(48));box.setTextSize(12);box.setTextColor(0xffdde7f4);
        box.setText(ui.pick("Show my usual values","Meine üblichen Werte","Afficher mes valeurs habituelles","Mostrar mis valores habituales"));
        box.setButtonTintList(android.content.res.ColorStateList.valueOf(0xffa4d6db));
        box.setChecked(preferences.getBoolean("pilot_vital_reference",true));
        box.setOnCheckedChangeListener((v,checked)->{
            preferences.edit().putBoolean("pilot_vital_reference",checked).apply();render.run();
        });
        c.addView(box,new LinearLayout.LayoutParams(-1,-2));
    }
    private String pilotMetricTitle(int metric,boolean rate){
        if(metric==0)return tr("Heart rate")+" · bpm";
        if(metric==1)return rate?ui.pick("Steps / min","Schritte / Min.","Pas / min","Pasos / min"):tr("Steps");
        if(metric==2)return ui.pick("Estimated distance","Geschätzte Distanz","Distance estimée","Distancia estimada")+(rate?" · m/min":" · km");
        return tr("Calorie estimate")+(rate?" · kcal/min":" · kcal");
    }
    private float pilotChartValue(MatchSensorSummary.ChartPoint p,int metric,boolean rate){
        if(metric==0)return p.bpm==null?Float.NaN:p.bpm;
        if(metric==1)return p.steps==null?Float.NaN:p.steps;
        if(metric==2)return p.steps==null?Float.NaN:(float)(MatchSensorSummary.estimatedMeters(p.steps)/(rate?1:1000));
        return p.calories==null?Float.NaN:p.calories.floatValue();
    }
    private void renderPilotCharts(LinearLayout target,PilotSensorChartView[] charts,MatchSensorSummary summary,
            PilotVitalProfile profile,long measurementStart,String measurementZone,long matchStart,String matchZone,
            java.util.SortedMap<Integer,Long> setEnds){
        boolean postMatch=setEnds!=null;
        String origin=clockLabel(measurementStart,measurementZone);
        String matchClock=clockLabel(matchStart,matchZone);
        String sourceCaption=matchClock.isEmpty()?"":tr("Start")+": "+matchClock;
        if(!origin.isEmpty())
            sourceCaption+=(sourceCaption.isEmpty()?"":" · ")+ui.pick("Recording","Messung","Mesure","Medición")+": "+origin;
        if(postMatch)sourceCaption=setEnds.isEmpty()?"":ui.pick("Markers: set ends","Markierungen: Satzenden","Repères : fins de manche","Marcas: fin de sets");
        TextView clock=(TextView)target.getTag();
        if(clock==null){clock=paragraph(target,sourceCaption);clock.setTextSize(11);target.setTag(clock);}
        clock.setText(sourceCaption);clock.setVisibility(sourceCaption.isEmpty()?View.GONE:View.VISIBLE);
        final int[] colors={0xffffaeb4,0xff9adacd,0xffa0c9ff,0xffffd093};
        boolean showReference=profile!=null&&preferences.getBoolean("pilot_vital_reference",true);
        for(int metric=0;metric<charts.length;metric++){
            boolean rate=summary!=null&&(metric==3&&summary.hasCaptureTimes(metric)||postMatch&&(metric==1||metric==2)&&summary.hasVerifiedStepCaptureTimes());
            List<Float> entries=new ArrayList<>();List<Long> times=new ArrayList<>();
            long previousTime=-1;
            int previousSegment=-1,pairs=0;
            float previousValue=Float.NaN;
            if(summary!=null)for(MatchSensorSummary.ChartPoint point:summary.chart()){
                float value=pilotChartValue(point,metric,rate);
                Long stamp=point.capturedAt(metric);
                if(!Float.isFinite(value)||rate&&stamp==null||rate&&(metric==1||metric==2)&&point.stepsSource!=1)continue;
                long time=stamp==null?point.millis:stamp;
                if(previousTime>=0){
                    long interval=time-previousTime;
                    if(previousSegment!=point.segment||interval>PilotVitalProfile.MAX_INTERVAL_MS||interval<=0||rate&&value<previousValue){
                        entries.add(Float.NaN);times.add((previousTime+time)/2);
                    }else if(rate)pairs++;
                }
                entries.add(value);times.add(time);previousTime=time;
                previousSegment=point.segment;previousValue=value;
            }
            boolean visible=rate?pairs>0:!entries.isEmpty();
            PilotSensorChartView view=charts[metric];
            if(!visible){if(view!=null){view.setVisibility(View.GONE);((View)view.getTag()).setVisibility(View.GONE);}continue;}
            long duration=Math.max(1,summary.millis);
            String atEnd="+"+clockDuration(duration);
            String start=origin.isEmpty()?"0:00":origin;
            float reference=Float.NaN;
            if(showReference&&metric==0&&profile.heart.count()>=3)reference=(float)profile.heart.median();
            if(showReference&&metric==3&&rate&&profile.energyRate.count()>=3)reference=(float)profile.energyRate.median();
            String title=pilotMetricTitle(metric,rate);
            String ref=Float.isFinite(reference)?ui.pick("Usual","Üblich","Habituel","Habitual")+" "+vitalNumber(reference,metric==3?1:0):"";
            String spoken=title+" · "+start+" · "+atEnd+(ref.isEmpty()?"":" · "+ref);
            if(postMatch)for(java.util.Map.Entry<Integer,Long> end:setEnds.entrySet()){
                spoken+=" · "+ui.pick("End of set ","Ende von Satz ","Fin de manche ","Fin del set ")+(end.getKey()+1)+" +"+clockDuration(end.getValue());
            }
            float[] series=new float[entries.size()];long[] elapsed=new long[times.size()];
            for(int i=0;i<series.length;i++){series[i]=entries.get(i);elapsed[i]=times.get(i);}
            if(view==null){
                TextView heading=paragraph(target,title);heading.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
                view=new PilotSensorChartView(this,spoken,series,elapsed,duration,start,atEnd,colors[metric],rate,reference,ref);
                view.setTag(heading);if(postMatch)view.setPeriodEnds(setEnds);charts[metric]=view;target.addView(view,new LinearLayout.LayoutParams(-1,-2));
            }else{
                view.setVisibility(View.VISIBLE);((View)view.getTag()).setVisibility(View.VISIBLE);
                view.update(spoken,series,elapsed,duration,start,atEnd,colors[metric],rate,reference,ref);
            }
        }
    }
    private String clockDuration(long millis){
        long secs=millis/1000;return (secs/60)+":"+String.format(java.util.Locale.ROOT,"%02d",secs%60);
    }
    private void showMatchSensorReport(MatchResult result,Runnable back){
        MatchSensorPilot.Report report=matchSensors.report(result.id);
        LinearLayout c=panel(matchVitalsTitle(),"result-vitals:"+result.id,MenuSection.RESULTS);
        if(report==null){paragraph(c,tr("No readings available."));backButton(c,"Back to Result",back);return;}
        if(!report.sets.isEmpty()){
            section(c,ui.pick("Average pulse by set","Ø Puls je Satz","Pouls moyen par manche","Pulso medio por set"));
            LinearLayout comparison=vitalBox(c);
            java.util.SortedMap<Integer,MatchSensorSummary> bySet=new java.util.TreeMap<>();
            for(int i=0;i<result.gameCount();i++)if(result.setComplete(i)&&report.sets.containsKey(i))bySet.put(i,report.sets.get(i));
            int highest=MatchVitalTimeline.highestAverage(bySet,result.gameCount());
            int scale=1;
            for(MatchSensorSummary part:bySet.values())if(MatchVitalTimeline.comparable(part))scale=Math.max(scale,part.average);
            for(int i=0;i<result.gameCount();i++){
                MatchSensorSummary part=bySet.get(i);
                boolean comparable=MatchVitalTimeline.comparable(part),top=i==highest;
                String label=ui.periodUnit(result.format,false)+" "+(i+1);
                TextView row=paragraph(comparison,label+"  ·  "+(comparable?part.average+" bpm":"—"));
                row.setTextSize(13);row.setPadding(0,dp(4),0,dp(3));row.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
                row.setContentDescription(label+": "+(comparable?part.average+" bpm":ui.pick("Not enough pulse data","Zu wenige Pulswerte","Pouls insuffisant","Pulso insuficiente")));
                if(comparable){
                    ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
                    bar.setMax(scale);bar.setProgress(part.average);
                    bar.setProgressTintList(android.content.res.ColorStateList.valueOf(top?0xffffcf86:0xff9adacd));
                    bar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff34465b));
                    bar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                    comparison.addView(bar,new LinearLayout.LayoutParams(-1,dp(6)));
                }
                if(top)paragraph(comparison,ui.pick("Highest average","Höchster Ø-Puls","Moyenne la plus haute","Media más alta")).setTextSize(11);
            }
        }
        LinearLayout head=vitalBox(c);
        MatchSensorSummary total=report.totals;
        if(total.samples>0){
            TextView pulse=paragraph(head,"Ø "+total.average+" bpm");
            pulse.setTextSize(22);pulse.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            paragraph(head,ui.pick("Peak ","Spitze ","Pic ","Máx. ")+total.peak+" bpm").setTextSize(12);
        }
        if(total.steps>=0)paragraph(head,total.steps+" "+tr("Steps")+" · "+distanceLabel(total.distanceMeters())).setTextSize(12);
        if(total.calories>=0)paragraph(head,"≈ "+vitalNumber(total.calories,0)+" kcal").setTextSize(12);
        if(total.samples==0&&total.steps<0&&total.calories<0)paragraph(head,tr("No readings available."));
        if(!report.finished)paragraph(head,ui.pick("Partial recording","Teilmessung","Mesure partielle","Medición parcial")).setTextSize(11);
        PilotVitalProfile profile=pilotProfile(result.format,result);
        PilotVitalProfile.Level level=profile.rate(report.finished?total:null);
        if(level!=PilotVitalProfile.Level.INSUFFICIENT){
            String comparison;
            switch(level){
                case LOWER:comparison=ui.pick("↓ Below usual","↓ Unter deinem üblichen Puls","↓ Sous ton pouls habituel","↓ Por debajo del pulso habitual");break;
                case HIGHER:comparison=ui.pick("↑ Above usual","↑ Über deinem üblichen Puls","↑ Au-dessus de ton pouls habituel","↑ Por encima del pulso habitual");break;
                default:comparison=ui.pick("● As usual","● Puls im üblichen Bereich","● Pouls habituel","● Pulso habitual");
            }
            paragraph(head,comparison).setTextSize(12);
        }

        if(!total.chart().isEmpty()){
            section(c,ui.pick("Timeline","Verlauf","Courbes","Evolución"));
            LinearLayout timeline=new LinearLayout(this);timeline.setOrientation(LinearLayout.VERTICAL);
            PilotSensorChartView[] charts=new PilotSensorChartView[4];
            java.util.SortedMap<Integer,Long> ends=new java.util.TreeMap<>();
            for(java.util.Map.Entry<Integer,Long> end:report.setEnds.entrySet())
                if(end.getKey()<result.gameCount()&&result.setComplete(end.getKey()))ends.put(end.getKey(),end.getValue());
            Runnable draw=()->renderPilotCharts(timeline,charts,total,profile,report.startedAt,report.zoneId,result.startedAt,result.zoneId,ends);
            c.addView(timeline);draw.run();
            if(profile.heart.count()>=3||profile.energyRate.count()>=3)referenceToggle(c,draw);
        }
        backButton(c,"Back to Result",back);
    }

    private void showMatchNotes(String id,Runnable back,String backLabel){
        if(!book.canAnnotate(id)){back.run();return;}
        MatchNotes notes=book.notes(id);
        if(notes.isEmpty()){editMatchNotes(id,notes,back,backLabel);return;}
        LinearLayout content=panel("Match notes");
        primaryNavigationButton(content,tr("Edit match notes"),()->editMatchNotes(id,notes,back,backLabel));
        showNoteFields(content,notes);
        backButton(content,backLabel,back);
    }
    private void showNoteFields(LinearLayout content,MatchNotes notes){
        if(!notes.event.isEmpty())showNoteField(content,"Event",notes.event);
        if(!notes.text.isEmpty())showNoteField(content,"Note",notes.text);
    }
    private void showNoteField(LinearLayout content,String label,String value){
        section(content,label);
        paragraph(content,value).setGravity(Gravity.START);
    }
    private void editMatchNotes(String id,MatchNotes original,Runnable back,String backLabel){
        editMatchNotes(id,original,original.text,original.event,back,backLabel);
    }
    private void editMatchNotes(String id,MatchNotes original,String draft,String event,Runnable back,String backLabel){
        LinearLayout content=panel("Edit match notes");
        paragraph(content,tr("All fields are optional and apply to this match."));
        EditText text=noteInput(content,"Note",draft,MatchNotes.TEXT_LIMIT,true);
        section(content,"Event");
        navigationButton(content,event.isEmpty()?tr("Choose event"):event,()->{
            String typed=text.getText().toString();
            java.util.function.Consumer<String> returnWith=value->editMatchNotes(id,original,typed,value,back,backLabel);
            chooseEvent(ResultFilter.eventLabels(book,book.newestFirst(),true,ui.locale),event,false,0,
                returnWith,()->returnWith.accept(event));
        });
        Runnable again=()->showMatchNotes(id,back,backLabel);
        primaryButton(content,tr("Save match notes"),()->{
            if(!book.canAnnotate(id)||!original.equals(book.notes(id))){
                message(tr("Match notes changed"),tr("Open the match notes again."),again);
                return;
            }
            try{
                MatchNotes updated=new MatchNotes(text.getText().toString(),event);
                MatchBook changed=MatchBook.decode(book.encode());
                changed.setNotes(id,updated);
                if(!preferences.edit().putString("match_book",changed.encode()).commit())
                    throw new IllegalStateException(tr("Match notes could not be saved."));
                book=changed;
                counter.match(book.current());
                updateDisplay();
                if(updated.isEmpty())back.run();else again.run();
            }catch(IllegalArgumentException|IllegalStateException error){
                text.setError(safe(error));
            }
        });
        backButton(content,"Cancel",original.isEmpty()?back:again);
        content.setFocusableInTouchMode(true);
        content.requestFocus();
    }
    private void chooseEvent(List<String> events,String selected,boolean filter,int page,
            java.util.function.Consumer<String> pick,Runnable back){
        LinearLayout content=panel(filter?"Filter by event":"Choose event");
        if(filter)choiceButton(content,tr("All events"),selected==null,()->pick.accept(null));
        else primaryNavigationButton(content,tr("New event"),()->newEvent(pick,
            ()->chooseEvent(events,selected,false,page,pick,back)));
        choiceButton(content,tr("No event"),"".equals(selected),()->pick.accept(""));
        int start=page*10;
        for(String name:events.subList(start,Math.min(start+10,events.size())))
            choiceButton(content,name,name.equals(selected),()->pick.accept(name));
        if(page>0)secondaryButton(content,tr("Previous page"),()->chooseEvent(events,selected,filter,page-1,pick,back));
        if(start+10<events.size())secondaryButton(content,tr("Next page"),()->chooseEvent(events,selected,filter,page+1,pick,back));
        backButton(content,"Cancel",back);
    }
    private void newEvent(java.util.function.Consumer<String> pick,Runnable back){
        LinearLayout content=panel("New event");
        EditText field=noteInput(content,"Event name","",MatchNotes.LABEL_LIMIT,false);
        primaryButton(content,tr("Use event"),()->{
            try{
                String name=new MatchNotes("",field.getText().toString()).event;
                if(name.isEmpty()){field.setError(tr("Enter an event name."));return;}
                pick.accept(name);
            }catch(IllegalArgumentException error){field.setError(safe(error));}
        });
        backButton(content,"Cancel",back);
    }
    private EditText noteInput(LinearLayout content,String label,String value,int limit,boolean multiline){
        section(content,label);
        int type=android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES;
        if(multiline)type|=android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE;
        EditText field=menuInput(content,tr(label),tr(label),type);
        if(multiline){
            field.setSingleLine(false);
            field.setMinLines(3);
            field.setMaxLines(5);
            field.setGravity(Gravity.TOP|Gravity.START);
        }
        field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(limit)});
        field.setText(value);
        return field;
    }
    private void confirmDelete(String id,Runnable cancel,Runnable back,String backLabel){
        MatchResult result=book.result(id);if(result==null){back.run();return;}
        LinearLayout content=panel("Delete result?");paragraph(content,ui.scoreTerms(result.title())+"\n"+ui.scoreTerms(result.summary())+tr("\n\nThis cannot be undone. Other results and your active match are kept."));
        deleteButton(content,tr("Delete result"),()->{
            String before=book.encode();book.delete(id);
            if(persistScore()){if(matchSensors!=null)matchSensors.delete(id);back.run();}else{book=MatchBook.decode(before);showDeleteFailure(back,backLabel);}
        });backButton(content,tr("Cancel"),cancel);
    }
    private void confirmDeleteAll(int page){
        LinearLayout content=panel("Delete all results?");paragraph(content,tr("Delete ")+sportResults(-1).size()+" "+tr(MatchFormat.name(selectedSport))+tr(" saved results? This cannot be undone. Your active scoreboard is kept, and match numbers will not be reused."));
        deleteButton(content,tr("Delete all"),()->{
            String before=book.encode();for(MatchResult result:sportResults(-1))book.delete(result.id);
            if(persistScore()){if(matchSensors!=null)for(MatchResult result:MatchBook.decode(before).newestFirst())if(result.format.sport.equals(selectedSport))matchSensors.delete(result.id);showResults(0);}else{book=MatchBook.decode(before);showDeleteFailure(()->showResults(page),"Back to results");}
        });backButton(content,tr("Cancel"),this::showResultOptions);
    }
    private void showDeleteFailure(Runnable back,String backLabel){counter.match(book.current());LinearLayout content=panel("Delete was not saved");paragraph(content,tr("The watch could not save the deletion. Your results have been kept. Free storage and retry."));backButton(content,backLabel,back);}
    private void showHome(){
        if(sportLocked()||unsavedFinish()||rooms!=null&&rooms.readOnly()){openStart();return;}
        sharedArea=true;scoreMenu=false;
        scrollPositions.remove("home");
        LinearLayout content=panel("Home","home",PanelTitle.CUSTOM,MenuSection.HOME);
        String firstName=SpokenScore.forename(preferences.getString("my_name",""));
        String greeting=firstName.isEmpty()?ui.pick("Hi!","Hi!","Salut !","¡Hola!")
            :ui.format("Hi {0}","Hi {0}","Salut {0}","Hola {0}",firstName);
        content.setAccessibilityPaneTitle(greeting);
        LinearLayout heading=homeHeader(content,greeting);
        LinearLayout first=ManualEntryUi.row(content);
        Button start=homeTile(first,MenuSection.NEW_MATCH,tr("New match"),this::chooseHomeSport);
        Button results=homeTile(first,MenuSection.RESULTS,tr("Results"),()->{sharedArea=false;openResults(this::showHome,"Back to Home");});
        results.setContentDescription(tr("Results")+" · "+tr(MatchFormat.name(selectedSport)));
        LinearLayout second=ManualEntryUi.row(content);
        Button players=homeTile(second,MenuSection.PLAYERS,tr("Players"),()->openPlayers(this::showHome,"Back to Home"));
        Button sports=homeTile(second,MenuSection.SPORTS,tr("Sports"),this::showSports);
        int width=menuWidth();
        if(roundMenu()){
            heading.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
        }
        for(Button tile:new Button[]{start,results,players,sports})centerHomeAction(tile,3);
        fitMenuPair(first,start,results,width,true);
        fitMenuPair(second,players,sports,width,true);
        Button settings=homeTile(content,MenuSection.SETTINGS,tr("Settings"),()->openSettings(this::showHome,"Back to Home"));
        settings.setIncludeFontPadding(false);
        centerHomeAction(settings,8);
        int settingsWidth=fitMenuButton(settings,roundControlWidth());
        if(roundMenu())layoutRoundHome(content,heading,first,second,settings,settingsWidth);
        bindBack(this::finish);
    }

    private void layoutRoundHome(LinearLayout content,LinearLayout heading,LinearLayout first,LinearLayout second,
                                 Button settings,int settingsWidth){
        int bottomInset=roundInsetForWidth(settingsWidth);
        panelScroll.setPadding(panelScroll.getPaddingLeft(),0,panelScroll.getPaddingRight(),bottomInset+dp(3));
        if(first.getOrientation()!=LinearLayout.HORIZONTAL||second.getOrientation()!=LinearLayout.HORIZONTAL)return;

        int height=getResources().getDisplayMetrics().heightPixels;
        int headerHeight=heading.getMeasuredHeight();
        int settingsTop=headerHeight+measureMenuRow(first)+measureMenuRow(second);
        int brandTop=heading.getChildAt(0).getPaddingTop();
        settings.measure(View.MeasureSpec.makeMeasureSpec(settingsWidth,View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
        // Center the visible group. On a smaller face preserve room for a readable Settings tile.
        int centerOffset=Math.round((height-brandTop-settingsTop-settings.getMeasuredHeight())/2f);
        int bottomLimit=height-bottomInset;
        android.graphics.Paint.FontMetricsInt font=settings.getPaint().getFontMetricsInt();
        int labelHeight=font.descent-font.ascent+dp(4);
        int offset=Math.max(0,Math.min(Math.max(dp(4),centerOffset),bottomLimit-settingsTop-labelHeight));
        content.setPadding(0,offset,0,0);

        int top=headerHeight+offset;
        fitRoundHomeRow(first,top);
        top+=measureMenuRow(first);
        fitRoundHomeRow(second,top);
        fitHomeSettings(settings,bottomLimit-top-measureMenuRow(second),labelHeight);
    }

    private void fitRoundHomeRow(LinearLayout row,int top){
        int bottom=top+measureMenuRow(row)-dp(4);
        int width=Math.min(menuWidth(),Math.min(roundWidthAt(top),roundWidthAt(bottom)));
        Button left=(Button)row.getChildAt(0),right=(Button)row.getChildAt(1);
        // Keep the measured row if the curve would force these labels to stack.
        if(width>=menuPairLabelWidth(left,right,true))fitMenuPair(row,left,right,width,true);
    }

    private void centerHomeAction(Button button,int sidePadding){
        button.setGravity(Gravity.CENTER);
        button.setCompoundDrawablesRelative(null,null,null,null);
        button.setCompoundDrawablePadding(0);
        button.setPadding(dp(sidePadding),dp(4),dp(sidePadding),dp(4));
    }

    private int measureMenuRow(LinearLayout row){
        int width=row.getLayoutParams().width;
        row.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
        return row.getMeasuredHeight();
    }

    private void fitHomeSettings(Button settings,int available,int labelHeight){
        int height=settings.getMeasuredHeight();
        if(available>=height||available<labelHeight)return;
        // Fit the visible pill to the lower curve and keep a 48 dp touch target.
        int inset=height-available;
        int left=settings.getPaddingLeft(),right=settings.getPaddingRight();
        settings.setBackground(new android.graphics.drawable.InsetDrawable(settings.getBackground(),0,0,0,inset));
        settings.setPadding(left,dp(2),right,inset+dp(2));
    }

    private boolean roundMenu(){return getResources().getConfiguration().isScreenRound();}

    private int menuWidth(){
        return getResources().getDisplayMetrics().widthPixels-panelScroll.getPaddingLeft()-panelScroll.getPaddingRight();
    }

    private int roundControlWidth(){
        if(!roundMenu())return menuWidth();
        return Math.min(menuWidth(),Math.round(getResources().getDisplayMetrics().widthPixels*.73f));
    }

    private double safeScreenRadius(){
        android.util.DisplayMetrics screen=getResources().getDisplayMetrics();
        return Math.min(screen.widthPixels,screen.heightPixels)/2.0-dp(2);
    }

    private int roundWidthAt(int y){
        android.util.DisplayMetrics screen=getResources().getDisplayMetrics();
        return (int)TouchTargets.roundWidthAt(screen.widthPixels,screen.heightPixels,y,dp(2));
    }

    private int roundInsetForWidth(float width){
        double radius=safeScreenRadius();
        return (int)Math.ceil(getResources().getDisplayMetrics().heightPixels/2.0-
            Math.sqrt(Math.max(0,radius*radius-width*width/4.0)));
    }

    private void reserveRoundEnd(int visibleWidth){
        if(!roundMenu())return;
        panelScroll.setPadding(panelScroll.getPaddingLeft(),panelScroll.getPaddingTop(),panelScroll.getPaddingRight(),
            Math.max(panelScroll.getPaddingBottom(),roundInsetForWidth(visibleWidth)+dp(5)));
    }

    private int buttonLabelWidth(Button button,boolean allowWrap){
        float width=0;
        String label=button.getText().toString();
        for(String line:allowWrap?label.split(" "):new String[]{label})
            width=Math.max(width,button.getPaint().measureText(line));
        return Math.max(dp(48),(int)Math.ceil(width)+button.getCompoundPaddingLeft()+button.getCompoundPaddingRight());
    }

    private int fitMenuButton(Button button,int maximum){
        int width=Math.min(maximum,buttonLabelWidth(button,false));
        LinearLayout.LayoutParams position=(LinearLayout.LayoutParams)button.getLayoutParams();
        position.width=width;
        position.gravity=Gravity.CENTER_HORIZONTAL;
        button.setLayoutParams(position);
        return width;
    }

    private int menuPairLabelWidth(Button left,Button right,boolean allowWrap){
        return dp(6)+2*Math.max(buttonLabelWidth(left,allowWrap),buttonLabelWidth(right,allowWrap));
    }

    private void fitMenuPair(LinearLayout row,Button left,Button right,int width,boolean allowWrap){
        LinearLayout.LayoutParams position=(LinearLayout.LayoutParams)row.getLayoutParams();
        position.width=width;
        position.gravity=Gravity.CENTER_HORIZONTAL;
        row.setLayoutParams(position);
        if(width<menuPairLabelWidth(left,right,allowWrap)){
            row.setOrientation(LinearLayout.VERTICAL);
            for(Button button:new Button[]{left,right}){
                LinearLayout.LayoutParams tile=(LinearLayout.LayoutParams)button.getLayoutParams();
                tile.width=ViewGroup.LayoutParams.MATCH_PARENT;
                tile.weight=0;
                tile.rightMargin=0;
                button.setLayoutParams(tile);
            }
            return;
        }
        ManualEntryUi.equal(left,right);
        if(allowWrap){
            for(Button tile:new Button[]{left,right}){
                LinearLayout.LayoutParams tilePosition=(LinearLayout.LayoutParams)tile.getLayoutParams();
                tilePosition.bottomMargin=dp(4);
                tile.setLayoutParams(tilePosition);
            }
        }
    }

    private void chooseHomeSport(){
        if(sportLocked()){openStart();return;}
        sharedArea=true;
        LinearLayout content=panel("New match","home-new-sport",MenuSection.NEW_MATCH);
        for(String sport:ui.sortedSports()){
            Button choice=navigationButton(content,tr(MatchFormat.name(sport)),()->{
                if(!selectSport(sport))return;
                location.title=MatchFormat.name(sport);
                sharedArea=false;
                showNewMatch(this::chooseHomeSport);
            });
            sportButton(choice,sport);
        }
        backButton(content,"Back to Home",this::showHome);
    }

    void showSports(){
        if(rooms!=null && rooms.readOnly()){rooms.menu();return;}
        sharedArea=true;scoreMenu=false;
        LinearLayout content=panel("Choose sport","sports",MenuSection.SPORTS);
        if(hasCurrentMatch()&&!book.current().complete())primaryNavigationButton(content,(needsResume()?tr("Resume "):tr("Current match")+" · ")+tr(book.current().format().name()),()->openMatchControls(this::showSports,"Back to sports"));
        else if(unsavedFinish())primaryButton(content,tr("Save match result"),this::saveCurrentResult);
        else primaryNavigationButton(content,newSportMatchLabel(),()->{sharedArea=false;showNewMatch(this::showSports);});
        if(sportLocked())paragraph(content,ui.format("Finish or cancel your {0} match to change sport. Paused matches stay locked.","Beende deine Partie ({0}) oder brich sie ab, um die Sportart zu wechseln. Bei einer Pause bleibt sie gesperrt.","Termine ou annule ton match de {0} pour changer de sport. Une pause conserve le sport actuel.","Termina o cancela tu partido de {0} para cambiar de deporte. Una pausa mantiene el deporte actual.",tr(book.current().format().name())));
        for(String sport:ui.sortedSports()){Button choice=navigationButton(content,tr(MatchFormat.name(sport)),()->{if(selectSport(sport)){sportMenuFromSelector=true;showMenu();}});sportButton(choice,sport);boolean enabled=!sportLocked()||sport.equals(book.current().format().sport);choice.setEnabled(enabled);choice.setAlpha(enabled?1f:.4f);choice.setContentDescription(tr(MatchFormat.name(sport))+(enabled?tr(", choose sport"):tr(", locked until the current match is finished or cancelled")));}
        personButton(content,tr("Players"),()->openPlayers(this::showSports,"Back to sports"));
        section(content,"Sharing");
        sharingButton(content,MatchRooms.Entry.SPORTS);
        section(content,"App");
        navigationButton(content,tr("Settings"),()->openSettings(this::showSports,"Back to sports"));
        if(location.parent!=null&&location.parent.key.equals("home"))backButton(content,"Back to Home",this::showHome);
        else backButton(content,tr("Close app"),this::finish);
    }
    void showSportAfterDiscard(){
        if(!selectSport(book.current().format().sport))return;
        MenuLocation home=MenuLocation.open(null,"home","Home",MenuSection.HOME);
        location=MenuLocation.open(home,"sports","Choose sport",MenuSection.SPORTS);
        sportMenuFromSelector=true;
        scoreMenu=false;
        showMenu();
    }
    private boolean selectSport(String sport){if(!allowSport(sport))return false;if(!selectedSport.equals(sport)){filterOpponent=filterEvent=null;filterFrom=filterTo=null;filterMode=-1;resultsPage=0;}selectedSport=sport;preferences.edit().putString("selected_sport",sport).apply();return true;}
    private void showSportRules(){
        LinearLayout content=panel(tr(MatchFormat.name(selectedSport))+tr(" rules"),null,MenuSection.RULES);
        String rules;
        switch(selectedSport){
            case "squash":rules=tr("One point per rally. Games to 11, win by two, without a point cap. A match is normally best of 5 games; best of 3 is also permitted.\n\nThe rally winner serves next. A let replays the rally without a score change. A stroke or service fault awards a point to the appropriate player: tap that player's score.\n\nThe indicator shows who serves, not the service box. At hand-out the server chooses a box; while retaining service the boxes alternate. A let retains the same box.\n\nGame Ball / Match Ball is highlighted. Pause is available for interruptions; its duration is included in elapsed match time.\n\nThis is a scorekeeper. Injury allowances, conduct game/match awards and other referee decisions are not automated. Awarded/conceded games cannot be represented by inventing an 11-point score.\n\nWorld Squash singles rules, effective September 2025.");break;
            case "badminton":rules=tr("Singles or doubles. Best of 3 games. Choose 21-point games (win by two, cap 30) or 15-point games (win by two, cap 21).\n\nThe 15-point format applies internationally from 4 January 2027; specified Austrian competitions switch on 1 January 2027. Local competitions may differ. Both presets remain available.\n\nThe rally winner serves. For doubles, choose the initial server and receiver for each game to show the individual server. Otherwise the indicator can show the serving team.\n\nBWF Laws of Badminton 2025 / 2027.");break;
            case "table-tennis":rules=tr("Singles or doubles. Games to 11, win by two, no point cap. Choose best of 3, 5 or 7.\n\nService changes after two points, and after every point from 10–10. In doubles, the previous receiver becomes server; the previous server's partner receives. Receiving order changes at five points in the deciding game.\n\nChoose the initial server and, for doubles, receiver. A let has no score change. The tournament expedite system is not automated.\n\nITTF Laws of Table Tennis 2026.");break;
            case "pickleball":rules=tr("Singles or doubles. Choose Traditional side-out (only the serving team scores), Rally 2026 (every rally scores), or Rally 2025 (game point must be won while serving). Games to 11, 15 or 21, win by two. One game, best of 3 or best of 5; choose your event or club format.\n\nTap the rally winner even when only service changes. Traditional doubles starts 0–0–2; both players serve on later possessions. Rally doubles uses one server per possession. Choose each team’s starting player before scoring; Undo restores scores, server number and court. Both rally versions stay available.\n\nUSA Pickleball Official Rulebooks 2025 and 2026.");break;
            case "padel":rules=tr("Doubles. Points: 0, 15, 30, 40. Sets to 6 games, win by two, tie-break at 6–6 to 7 points, win by two. Best of 3 sets.\n\nChoose Advantage, Golden Point (a deciding point at deuce), or Star Point (two advantage cycles, then a deciding point at the third deuce). Star Point entered FIP circuits in 2026.\n\nOptionally replace the deciding set with a match tie-break to 10, win by two. Choose the first server and next opposing server for service rotation; the pair may choose their order at a new set.\n\nFIP Rules of Padel 2026.");break;
            default:rules=tr("Singles or doubles. Points: 0, 15, 30, 40, advantage. Choose standard advantage or No-Ad (a deciding point at deuce).\n\nSets to 6 games, win by two, tie-break at 6–6 to 7, win by two. Best of 3 or 5 sets. Optionally replace the deciding set with a match tie-break to 10, win by two.\n\nService rotates after each game. In a tie-break the first server serves one point, then servers alternate for two points each. For doubles, choose the first and next opposing server; the pair may choose their order at a new set.\n\nOnly point winners are recorded, without first/second serve attempts.\n\nITF Rules of Tennis 2026.");
        }
        paragraph(content,rules);backButton(content,"Back to Menu",this::showMenu);
    }
    private void formatControls(LinearLayout content,MatchFormat f,java.util.function.Consumer<MatchFormat> apply,Runnable back){
        if(!f.sport.equals("squash")&&!f.sport.equals("padel"))navigationButton(content,tr("Mode: ")+tr(f.mode()),()->selectOption(tr("Match mode"),tr("Choose the number of players."),new String[]{tr("Singles"),tr("Doubles")},f.doubles?1:0,value->apply.accept(f.mode(value==1)),back));
        if(f.sport.equals("badminton"))navigationButton(content,tr("Rules: ")+f.target+tr(" points · cap ")+f.cap(),()->selectOption(tr("Scoring system"),tr("Both rule sets stay available. Choose the format used by your competition."),new String[]{tr("21 points · cap 30"),tr("15 points · cap 21")},f.target==21?0:1,value->apply.accept(f.target(value==0?21:15)),back));
        if(f.pickleball()){
            String[] rules={tr("Traditional side-out"),tr("Rally 2026 · every rally scores"),tr("Rally 2025 · win on serve")};String[] values={"side-out","rally-2026","rally-2025"};int selected=java.util.Arrays.asList(values).indexOf(f.deuce);
            navigationButton(content,tr("Scoring: ")+rules[selected],()->selectOption(tr("Pickleball scoring"),tr("Tap the rally winner, including rallies that only change service. Each match keeps its chosen rules."),rules,selected,value->apply.accept(f.deuce(values[value])),back));
            navigationButton(content,tr("Target: ")+f.target+tr(" points"),()->selectOption(tr("Game points"),tr("Win by two. Choose your event or club format."),new String[]{tr("11 points"),tr("15 points"),tr("21 points")},f.target==11?0:f.target==15?1:2,value->apply.accept(f.target(new int[]{11,15,21}[value])),back));
        }
        if(f.nested()){
            String[] labels=f.sport.equals("padel")?new String[]{tr("Advantage"),tr("Golden Point"),tr("Star Point")}:new String[]{tr("Advantage"),tr("No-Ad")};
            int selected=f.deuce.equals("advantage")?0:f.deuce.equals("no-ad")?1:2;
            navigationButton(content,tr("Deuce: ")+labels[selected],()->selectOption(tr("Deuce scoring"),tr("Advantage: win by two. No-Ad / Golden Point: one deciding point at deuce.")+(f.sport.equals("padel")?tr(" Star Point: two advantage cycles, then a deciding point at the third deuce."):""),labels,selected,value->apply.accept(f.deuce(value==0?"advantage":value==1?"no-ad":"star")),back));
            navigationButton(content,tr("Decider: ")+(f.finalTie?tr("Match tie-break to 10"):tr("Full set")),()->selectOption(tr("Deciding set"),tr("Choose how to finish when both sides reach the final set."),new String[]{tr("Full set"),tr("Match tie-break to 10")},f.finalTie?1:0,value->apply.accept(f.finalTie(value==1)),back));
        }
    }
    private void selectOption(String title,String help,String[] labels,int selected,java.util.function.IntConsumer apply,Runnable back){
        LinearLayout content=panel(title);
        for(int i=0;i<labels.length;i++){final int value=i;choiceButton(content,labels[i],i==selected,()->{if(value!=selected)apply.accept(value);});}
        paragraph(content,help);
        backButton(content,tr("Cancel"),back);
    }
    private void chooseLength(MatchFormat format,int current,java.util.function.IntConsumer apply,Runnable back){
        int[] values=format.bestOptions();String[] labels=new String[values.length];int selected=-1;
        for(int i=0;i<values.length;i++){labels[i]=tr("Best of ")+values[i]+tr(" · first to ")+(values[i]/2+1);if(values[i]==current)selected=i;}
        selectOption(tr("Match length"),tr("Choose how many ")+(format.nested()?tr("sets"):tr("games"))+tr(" decide the match."),labels,selected,index->apply.accept(values[index]),back);
    }
    private void chooseResultMode(Runnable back){selectOption(tr("Filter match mode"),tr("Show saved results for the selected sport."),new String[]{tr("All modes"),tr("Singles"),tr("Doubles")},filterMode+1,value->{filterMode=value-1;resultsPage=0;back.run();},back);}
    private String playerName(String id){OpponentDirectory.Entry entry=opponents.get(id);return entry==null?tr("No name"):entry.name;}
    private String teamName(String id,int side){return teamName(id,side,true);}
    private String teamName(String id,int side,boolean translate){
        return scoreName(id,side,translate)+" + "+scoreName(id,side==0?2:3,translate);
    }
    private String slotName(int slot,String matchId){return slotName(slot,matchId,true);}
    private String slotName(int slot,String matchId,boolean translate){
        if(slot<0||slot>=4){
            String label=slot<0?"Not set":slot==4?"Our team":"Opposing team";
            return translate?tr(label):label;
        }
        if(matchId!=null||slot==0)return scoreName(matchId,slot,translate);
        OpponentDirectory.Entry chosen=opponents.get(slot==1?newMatchOpponent:slot==2?newMatchPartner:newMatchOther);
        return chosen==null?scoreName(null,slot,translate):chosen.name;
    }
    private void chooseServer(MatchFormat f,String matchId,int selected,java.util.function.IntConsumer apply,Runnable back){
        LinearLayout content=panel("First server");
        if(!f.pickleball())choiceButton(content,tr("Not set"),selected<0,()->apply.accept(-1));
        for(int slot=0;slot<(f.doubles?4:2);slot++){
            final int choice=slot;
            playerChoice(content,slotName(choice,matchId),choice==selected,()->apply.accept(choice));
        }
        paragraph(content,f.nested()&&f.doubles?tr("Choose the first server for this set. Set the next opposing server in the following option."):tr("Choose the initial server for this game. The indicator follows recorded points; Undo restores it."));
        backButton(content,tr("Cancel"),back);
    }
    private void chooseReceiver(MatchFormat f,String matchId,int server,int selected,java.util.function.IntConsumer apply,Runnable back){
        LinearLayout content=panel(f.nested()||f.pickleball()?tr("Next opposing server"):tr("First receiver"));
        for(int slot=0;slot<4;slot++)if(server<0||slot%2!=server%2){
            final int choice=slot;
            playerChoice(content,slotName(choice,matchId),choice==selected,()->apply.accept(choice));
        }
        backButton(content,tr("Cancel"),back);
    }
    private void showServing(){
        MatchState match=book.current();int index=match.gameCount()-1;LinearLayout content=panel("Serving indicator","serving:"+match.id(),MenuSection.CURRENT_MATCH);
        paragraph(content,tr("Next serve: ")+slotName(match.server(),match.id())+(match.format().pickleball()?tr("\nServe call: ")+match.game().pickleCall():"")+tr("\nInitial choices apply to ")+tr(match.format().unit()).toLowerCase()+" "+(index+1)+".");
        if(match.format().pickleball()&&match.game().rallies()>0){paragraph(content,tr("Starting servers are fixed once rallies are recorded. Undo to zero to change them."));backButton(content,"Back to Match options",this::showMatchOptions);return;}
        navigationButton(content,tr("First server: ")+slotName(match.firstServer(index),match.id()),()->chooseServer(match.format(),match.id(),match.firstServer(index),slot->{if(slot==match.firstServer(index)){showServing();return;}match.serving(slot,match.format().pickleball()?1-slot%2:-1);if(persistScore()){counter.refresh();showServing();}},this::showServing));
        if(match.format().doubles&&match.firstServer(index)>=0)navigationButton(content,(match.format().nested()||match.format().pickleball()?tr("Next opposing server: "):tr("First receiver: "))+slotName(match.firstReceiver(index),match.id()),()->chooseReceiver(match.format(),match.id(),match.firstServer(index),match.firstReceiver(index),slot->{match.serving(match.firstServer(index),slot);if(persistScore()){counter.refresh();showServing();}},this::showServing));
        backButton(content,"Back to Match options",this::showMatchOptions);
    }
    private void pickPlayer(String title,String selected,java.util.function.Consumer<String> choose,Runnable back){
        LinearLayout content=panel(title,"role-player:"+title,MenuSection.PLAYERS);
        playerChoice(content,tr("No name"),selected.isEmpty(),()->choose.accept(""));
        if(playerList(content,false,(rows,entry)->markChoice(playerButton(rows,entry,ButtonKind.PLAYER_CHOICE,null,()->choose.accept(entry.id)),entry.id.equals(selected))))section(content,"Manage names");
        navigationButton(content,tr("Add player"),()->showNameEditor(null,null,back,choose));backButton(content,tr("Cancel"),back);
    }
    private void showTeam(String id,Runnable back){
        LinearLayout content=panel("Players",null,MenuSection.PLAYERS);
        Runnable again=()->showTeam(id,back);
        section(content,"Our team");
        paragraph(content,ownName());
        teamPlayer(content,id,1,"Partner",again);
        section(content,"Opposing team");
        teamPlayer(content,id,0,"Opponent 1",again);
        teamPlayer(content,id,2,"Opponent 2",again);
        backButton(content,tr("Back"),back);
    }
    private void teamPlayer(LinearLayout content,String matchId,int slot,String label,Runnable again){
        personButton(content,tr(label)+": "+playerName(opponents.roleId(matchId,slot)),()->pickPlayer(tr("Choose player"),opponents.roleId(matchId,slot),chosen->{
            String before=opponents.encode();
            try{
                String[] team={opponents.roleId(matchId,0),opponents.roleId(matchId,1),opponents.roleId(matchId,2)};
                team[slot]=chosen;
                opponents.assignTeam(matchId,team[0],team[1],team[2]);
                if(!persistScore())throw new IllegalStateException(tr("Save failed"));
                updateDisplay();
                again.run();
            }catch(Exception error){
                opponents=OpponentDirectory.decode(before);
                message(tr("Player not saved"),safe(error),again);
            }
        },again));
    }
    private String sportsText(String id){java.util.Set<String> sports=opponents.sportsFor(id,book.newestFirst());java.util.List<String> names=new java.util.ArrayList<>();for(String sport:ui.sortedSports())if(sports.contains(sport))names.add(tr(MatchFormat.name(sport)));return names.isEmpty()?tr("No saved results yet"):tr("Results: ")+android.text.TextUtils.join(", ",names);}
    private Button playerButton(LinearLayout content,OpponentDirectory.Entry entry,ButtonKind kind,PlayerBalance balance,Runnable action){
        java.util.Set<String> sports=opponents.sportsFor(entry.id,book.newestFirst());
        android.text.SpannableStringBuilder label=new android.text.SpannableStringBuilder(entry.name);
        if(balance!=null||!sports.isEmpty()){
            label.append('\n');
            if(balance!=null){
                if(balance.played()){
                    appendColor(label,Integer.toString(balance.won),PlayerBalanceBorder.WON);
                    label.append('–');
                    appendColor(label,Integer.toString(balance.lost),PlayerBalanceBorder.LOST);
                }else label.append('—');
                if(!sports.isEmpty())label.append("   ");
            }
            for(String sport:ui.sortedSports())if(sports.contains(sport)){
                SportIcons icon=new SportIcons(sport,dp(18));
                icon.setBounds(0,0,dp(18),dp(18));
                int start=label.length();
                label.append("◦ ");
                label.setSpan(new android.text.style.ImageSpan(icon,android.text.style.ImageSpan.ALIGN_BASELINE),
                    start,start+1,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        Button button=styledButton(content,entry.name,action,kind);
        button.setText(label);
        button.setContentDescription(entry.name+". "+sportsText(entry.id)+(balance==null?"":". "+balanceText(balance)));
        return button;
    }
    private static void appendColor(android.text.SpannableStringBuilder label,String value,int color){
        int start=label.length();
        label.append(value);
        label.setSpan(new android.text.style.ForegroundColorSpan(color),start,label.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }
    private static final class PlayerBalance {
        int won,lost;
        void record(MatchResult result){if(result.winner()==0)won++;else lost++;}
        boolean played(){return won+lost>0;}
    }
    private void quickStatsCard(LinearLayout content,String title,MatchStatistics stats){
        long played=stats.matchesPlayed();
        if(played==0)return;
        LinearLayout card=statisticsSurface(content,tr(title));
        quickStatRow(card,tr("Win rate"),stats.matchesWon,stats.matchesLost);
        boolean flat=stats.nestedMatches<played,nested=stats.nestedMatches>0;
        if(flat)quickStatRow(card,tr("Games"),stats.flatGamesWon,stats.flatGamesLost);
        if(nested){
            quickStatRow(card,tr("Sets"),stats.nestedSetsWon,stats.nestedSetsLost);
            quickStatRow(card,tr(flat?"Tennis/padel games":"Games"),stats.gamesFor,stats.gamesAgainst);
        }
        quickStatRow(card,tr("Points"),stats.knownPointSegments==0?0:stats.pointsFor,
            stats.knownPointSegments==0?0:stats.pointsAgainst);
        if(stats.knownPointSegments>0&&stats.unknownPointMatches>0)
            quickStatCaption(card,tr("Some points not recorded"));
        long seconds=stats.averageDurationSeconds(),hours=seconds/3600,minutes=seconds/60%60;
        String duration=seconds<0?"—":ui.scoreTerms((hours>0?hours+" h ":"")
            +(hours>0||minutes>0?minutes+" min ":"")+seconds%60+" sec");
        quickStatHeader(card,tr("Avg. duration"),duration);
        if(seconds>=0&&stats.timedMatches<played)
            quickStatCaption(card,ui.fill(tr("({0}/{1} timed)"),stats.timedMatches,played));
    }
    private LinearLayout quickStatHeader(LinearLayout card,String label,CharSequence value){
        LinearLayout header=new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0,dp(3),0,0);
        card.addView(header,new LinearLayout.LayoutParams(-1,-2));
        TextView name=new TextView(this);
        name.setText(label);name.setTextSize(12);name.setTextColor(0xffedf4ff);
        header.addView(name,new LinearLayout.LayoutParams(0,-2,1));
        TextView number=new TextView(this);
        number.setText(value);number.setTextSize(12);number.setTextColor(0xffedf4ff);
        number.setGravity(Gravity.END);number.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        number.setPaddingRelative(dp(4),0,0,0);
        header.addView(number,new LinearLayout.LayoutParams(-2,-2));
        return header;
    }
    private void quickStatRow(LinearLayout card,String label,long won,long lost){
        QuickStatBar bar=new QuickStatBar(this,won,lost);
        boolean known=!Double.isNaN(bar.share);
        android.text.SpannableStringBuilder value=new android.text.SpannableStringBuilder();
        if(known){
            if(won!=lost)appendColor(value,won>lost?"↑ ":"↓ ",won>lost?PlayerBalanceBorder.WON:PlayerBalanceBorder.LOST);
            value.append(won+"–"+lost+" · "+Math.round(bar.share*100)+"%");
        }else value.append("—");
        LinearLayout header=quickStatHeader(card,label,value);
        header.setContentDescription(label+": "+(known?ui.fill(tr("Won {0} · Lost {1}"),won,lost)
            +" · "+Math.round(bar.share*100)+"%":tr("Not recorded")));
        header.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        for(int i=0;i<header.getChildCount();i++)
            header.getChildAt(i).setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        card.addView(bar,new LinearLayout.LayoutParams(-1,dp(12)));
    }
    private void quickStatCaption(LinearLayout card,String value){
        TextView view=paragraph(card,value);
        view.setTextSize(11);view.setGravity(Gravity.END);view.setPadding(0,0,0,dp(2));
    }
    private void journalStatsLink(LinearLayout content,Runnable back,String backLabel){
        navigationButton(content,tr("More stats on phone"),()->openPhone("journal",false,back,backLabel));
    }
    private String balanceText(PlayerBalance balance){
        return balance.played()?ui.fill(tr("Against this player · Won {0}, lost {1}"),balance.won,balance.lost)
            :tr("No matches against this player");
    }
    private Map<String,PlayerBalance> playerBalances(){
        Map<String,PlayerBalance> balances=new HashMap<>();
        for(MatchResult match:book.newestFirst()){
            for(int role:new int[]{0,2}){
                String opponent=opponents.roleId(match.id,role);
                if(!opponent.isEmpty())balances.computeIfAbsent(opponent,id->new PlayerBalance()).record(match);
            }
        }
        return balances;
    }
    private void choosePastFormat(){
        if(selectedSport.equals("squash")){manualMatch=new ManualMatchEntry(LocalDate.now());showManualMatch();return;}
        MatchFormat f;try{f=MatchFormat.decode(preferences.getString("last_format_"+selectedSport,MatchFormat.defaults(selectedSport).encode()));}catch(Exception error){f=MatchFormat.defaults(selectedSport);}showPastFormat(f);
    }
    private void showPastFormat(MatchFormat f){LinearLayout content=panel("Past match rules",null,MenuSection.RESULTS);paragraph(content,tr(f.name())+" · "+ui.rules(f));formatControls(content,f,this::showPastFormat,()->showPastFormat(f));primaryNavigationButton(content,tr("Continue"),()->{manualMatch=new ManualMatchEntry(LocalDate.now(),f);showManualMatch();});backButton(content,tr("Cancel"),pastMatchReturn);}
    private void chooseGenericScore(String title,String opponent,MatchFormat f,boolean tie,int me,int other,java.util.function.BiConsumer<Integer,Integer> apply,Runnable back){
        LinearLayout content=manualPanel(title,"set-winner:"+title);paragraph(content,tr(f.name())+" · "+(tie?tr("Match tie-break to 10"):ui.rules(f))+tr("\nChoose the winner, then the losing score."));
        navigationButton(content,tr("Me / our team won"),()->genericScoreWheel(title,opponent,f,tie,0,Math.min(me,other),apply,back));navigationButton(content,tr("Opponent / other team won"),()->genericScoreWheel(title,opponent,f,tie,1,Math.min(me,other),apply,back));backButton(content,tr("Cancel"),back);
    }
    private void genericScoreWheel(String title,String opponent,MatchFormat f,boolean tie,int winner,int initial,java.util.function.BiConsumer<Integer,Integer> apply,Runnable back){
        LinearLayout content=manualPanel(title,"set-points:"+title);int max=f.nested()&&!tie?6:Math.min(4999,tie?4999:f.cap()-1);NumberPicker wheel=ManualEntryUi.wheel(content,tr("Losing score"),0,max,Math.min(max,initial));TextView preview=paragraph(content,"");Runnable refresh=()->{int low=wheel.getValue(),high=ManualMatchEntry.winningScore(f,tie,low);preview.setText((winner==0?tr("Me / our team "):tr("Opponent / other team "))+high+"–"+low);};wheel.setOnValueChangedListener((picker,a,b)->refresh.run());refresh.run();
        primaryButton(content,tr("Use score"),()->{int low=wheel.getValue(),high=ManualMatchEntry.winningScore(f,tie,low);apply.accept(winner==0?high:low,winner==0?low:high);});backButton(content,tr("Cancel"),back);
    }
    private String updateDetails(){
        String text=tr("Installed: v")+BuildConfig.VERSION_NAME;
        if(latest!=null&&latest.newerThan(BuildConfig.VERSION_CODE))text+="\n\nv"+latest.versionName+"\n"+latest.notes;
        String install=preferences.getString("install_status","");
        if(!install.isEmpty())text+="\n\n"+ui.status(install);
        return text;
    }
    private String opponentName(String matchId){return singleOpponent(matchId,true);}
    private List<MatchResult> filteredResults(){
        List<MatchResult> out=ResultFilter.select(book,opponents,filterOpponent,filterFrom,filterTo);
        out.removeIf(result->!result.format.sport.equals(selectedSport)||filterMode>=0&&result.format.doubles!=(filterMode==1));
        ResultFilter.organizeByEvent(out,book,filterEvent,sortResultsByEvent,ui.locale);
        return out;
    }
    private List<MatchResult> sportResults(int mode){List<MatchResult> out=new java.util.ArrayList<>();for(MatchResult result:book.newestFirst())if(result.format.sport.equals(selectedSport)&&(mode<0||result.format.doubles==(mode==1)))out.add(result);return out;}
    private String modeLabel(){return filterMode<0?tr("All modes"):filterMode==0?tr("Singles"):tr("Doubles");}
    private void message(String title,String text,Runnable back){LinearLayout content=panel(title);paragraph(content,text);backButton(content,tr("Back"),back);}
    private void showOpponents(){
        LinearLayout content=panel("Players","opponents",MenuSection.PLAYERS);
        Runnable again=this::showOpponents;
        personButton(content,tr("Me")+" · "+ownName(),this::showMyVitals);
        Map<String,PlayerBalance> balances=playerBalances();
        PlayerBalance empty=new PlayerBalance();
        if(playerList(content,false,(rows,entry)->playerButton(rows,entry,ButtonKind.PLAYER_LINK,
                balances.getOrDefault(entry.id,empty),()->showOpponent(entry.id)))){
            TextView legend=paragraph(content,tr("Icons show sports in saved results.")+" "+tr("The balance shows wins and losses against the player."));
            legend.setTextSize(11);
        }else paragraph(content,tr("No names saved. Names are optional; you can keep playing without one."));
        section(content,"Manage names");
        primaryNavigationButton(content,tr("Add player"),()->showNameEditor(null,null,again));
        personButton(content,tr("Your name: ")+ownName(),()->editOwnName(again));
        navigationButton(content,tr("Edit names on phone"),()->openPhone("opponents",false,again,"Back to Players"));
        backButton(content,playersReturnLabel,playersReturn);
    }
    private boolean playerList(LinearLayout content,boolean archived,PlayerListPanel.Row row){
        if(!opponents.hasPlayers(archived))return false;
        new PlayerListPanel(this,content,ui,preferences,location,(order,recent)->opponents.playerList(archived,order,ui.locale,book,
                sessionOngoing()||book.current().hasPoints()||book.currentStartedAt()>0,recent?LocalDate.now():null),row);
        panel.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
                | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        return true;
    }
    private void showOpponent(String id){
        OpponentDirectory.Entry entry=opponents.get(id);
        if(entry==null){showOpponents();return;}
        LinearLayout content=panel(entry.name,"player:"+id,PanelTitle.PLAYER_NAME,MenuSection.PLAYERS);
        List<MatchResult> matches=ResultFilter.select(book,opponents,id,null,null);
        Runnable profile=()->showOpponent(id);
        if(matches.isEmpty()){
            paragraph(content,tr("No saved results yet"));
        }else{
            List<MatchResult> headToHead=new ArrayList<>();
            for(MatchResult match:matches){
                if(id.equals(opponents.opponentId(match.id))||id.equals(opponents.roleId(match.id,2)))headToHead.add(match);
            }
            MatchStatistics stats=MatchStatistics.from(headToHead);
            if(stats.matchesPlayed()>0){
                View frame=(View)panelScroll.getParent();
                frame.setForeground(new PlayerBalanceBorder(roundMenu(),dp(4),dp(3),MENU_SURFACE,(int)stats.matchesWon,(int)stats.matchesLost));
                panelScroll.setVerticalScrollBarEnabled(false);
                quickStatsCard(content,"Against this player",stats);
                navigationButton(content,tr("My sensors against this player"),()->showSensorHistory(headToHead,0,profile,"Back to player",entry.name));
            }else paragraph(content,tr("No matches against this player"));
            section(content,"Recent results");
            playerResultCard(content,matches.get(0),profile,"Back to player");
            primaryNavigationButton(content,tr("View all results"),()->showPlayerResults(id,0));
            journalStatsLink(content,profile,"Back to player");
            for(int i=1;i<Math.min(3,matches.size());i++)playerResultCard(content,matches.get(i),profile,"Back to player");
        }
        section(content,"Manage names");
        navigationButton(content,tr("Rename"),()->showNameEditor(id,null,()->showOpponent(id)));
        navigationButton(content,tr("Remove from player list"),()->{LinearLayout confirm=panel("Remove opponent?");paragraph(confirm,tr("Remove ")+entry.name+tr(" from future selection? Past match results keep this name and remain filterable."));deleteButton(confirm,tr("Remove name"),()->{String before=opponents.encode();opponents.archive(id);if(persistScore())showOpponents();else{opponents=OpponentDirectory.decode(before);message(tr("Save failed"),tr("The name was not removed."),()->showOpponent(id));}});backButton(confirm,tr("Cancel"),()->showOpponent(id));});
        backButton(content,"Back to Players",this::showOpponents);
    }
    private void showPlayerResults(String id,int requestedPage){
        List<MatchResult> matches=ResultFilter.select(book,opponents,id,null,null);
        int pageSize=10,lastPage=Math.max(0,(matches.size()-1)/pageSize);
        int page=Math.max(0,Math.min(requestedPage,lastPage));
        LinearLayout content=panel("Player results","player-results:"+id+":"+page,MenuSection.RESULTS);
        paragraph(content,playerName(id));
        if(matches.isEmpty())paragraph(content,tr("No saved results yet"));
        Runnable back=()->showPlayerResults(id,page);
        for(MatchResult match:matches.subList(page*pageSize,Math.min(matches.size(),(page+1)*pageSize)))
            playerResultCard(content,match,back,"Back to Results");
        if(page>0)secondaryButton(content,tr("Previous page"),()->showPlayerResults(id,page-1));
        if(page<lastPage)secondaryButton(content,tr("Next page"),()->showPlayerResults(id,page+1));
        backButton(content,"Back to player",()->showOpponent(id));
    }
    private void playerResultCard(LinearLayout content,MatchResult match,Runnable back,String backLabel){
        historyCard(content,match,true,()->showResult(match.id,back,backLabel));
    }
    private void showNameEditor(String id,String matchId,Runnable back){
        showNameEditor(id,matchId,back,null);
    }
    private String ownName(){return scoreName(null,0,true);}
    private String scoreName(String id,int slot,boolean translate){
        String value=slot==0?preferences.getString("my_name",""):id==null?"":opponents.roleName(id,slot==1?0:slot==2?1:2);
        String fallback=slot==0?"Me":slot==1?"Opponent 1":slot==2?"Partner":"Opponent 2";
        return value.isEmpty()?(translate?tr(fallback):fallback):value;
    }
    private String singleOpponent(String id,boolean translate){
        String name=opponents.nameFor(id);
        return name.isEmpty()?(translate?tr("Opponent"):"Opponent"):name;
    }
    private void editOwnName(Runnable back){
        LinearLayout content=panel("Your name",null,MenuSection.PLAYERS);
        paragraph(content,tr("Your first name appears on Home. Your display name appears on scoreboards. Leave blank to use Me."));
        nameInput=menuInput(content,tr("Your name"),tr("Your name"),android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        nameInput.setText(preferences.getString("my_name",""));
        final EditText input=nameInput;
        primaryButton(content,tr("Save your name"),()->{try{String value=input.getText().toString().trim();if(!value.isEmpty())value=OpponentDirectory.validName(value);if(!preferences.edit().putString("my_name",value).commit())throw new IllegalStateException(tr("Name was not saved"));updateDisplay();back.run();}catch(Exception e){input.setError(safe(e));}});
        backButton(content,tr("Cancel"),back);
    }
    private void showNameEditor(String id,String matchId,Runnable back,java.util.function.Consumer<String> afterSave){
        OpponentDirectory.Entry entry=id==null?null:opponents.get(id);LinearLayout content=panel(entry==null?tr("Add player"):tr("Rename player"),null,MenuSection.PLAYERS);
        nameInput=menuInput(content,tr("Player name"),tr("Player name"),android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        if(entry!=null)nameInput.setText(entry.name);
        final EditText input=nameInput;
        secondaryButton(content,tr("Speak name"),()->{try{Intent voice=new Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT,tr("Player name"));startActivityForResult(voice,81);}catch(Exception absent){input.setError(tr("Speech input is unavailable. Type a name or use Edit names on phone."));}});
        primaryButton(content,tr("Save name"),()->{String before=opponents.encode();try{String selected=id;if(selected==null)selected=opponents.add(input.getText().toString());else opponents.rename(selected,input.getText().toString());if(matchId!=null)opponents.assign(matchId,selected);if(!persistScore())throw new IllegalStateException(tr("The watch did not confirm saving"));if(afterSave!=null)afterSave.accept(selected);updateDisplay();back.run();}catch(Exception error){opponents=OpponentDirectory.decode(before);input.setError(safe(error));}});
        paragraph(content,tr("You can also type names from Opponents → Edit names on phone."));backButton(content,tr("Cancel"),back);
    }
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==81&&result==RESULT_OK&&data!=null&&nameInput!=null){java.util.ArrayList<String> names=data.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS);if(names!=null&&!names.isEmpty())nameInput.setText(names.get(0));}}
    private void showOpponentPicker(String matchId,boolean filtering){
        showOpponentPicker(matchId,filtering,filtering?this::showResultFilters:matchId==null?this::showNewMatchOptions:this::showMatchOptions);
    }
    private void showOpponentPicker(String matchId,boolean filtering,Runnable back){
        boolean starting=!filtering&&matchId==null;
        LinearLayout content=panel(filtering?tr("Filter by opponent"):tr("Choose opponent"),filtering?"filter-opponent":starting?"new-opponent":"match-opponent:"+matchId,MenuSection.PLAYERS);
        String selected=filtering?filterOpponent:starting?newMatchOpponent:opponents.opponentId(matchId);
        if(filtering)playerChoice(content,tr("All opponents"),selected==null,()->{filterOpponent=null;resultsPage=0;showResultFilters();});
        playerChoice(content,filtering?tr("Unnamed"):tr("No name"),"".equals(selected),()->{if(filtering){filterOpponent="";resultsPage=0;showResultFilters();}else if(starting){newMatchOpponent="";showNewMatchOptions();}else assignOpponent(matchId,"",back);});
        boolean hasNames=playerList(content,filtering,(rows,e)->savedPlayerChoice(rows,e.name+(e.archived?tr(" (removed)"):""),e.id.equals(selected),()->{
            if(filtering){filterOpponent=e.id;resultsPage=0;showResultFilters();}else if(starting){newMatchOpponent=e.id;showNewMatchOptions();}else assignOpponent(matchId,e.id,back);}));
        if(!filtering&&hasNames)section(content,"Manage names");
        if(starting)navigationButton(content,tr("Add player"),()->showNameEditor(null,null,this::showNewMatchOptions,id->newMatchOpponent=id));
        else if(!filtering){navigationButton(content,tr("Add player"),()->showNameEditor(null,matchId,back));navigationButton(content,tr("Edit names on phone"),()->openPhone("opponents",false,()->showOpponentPicker(matchId,false,back),"Back to Choose opponent"));}
        backButton(content,tr("Cancel"),back);
    }
    private void assignOpponent(String matchId,String id,Runnable back){String before=opponents.encode();try{opponents.assign(matchId,id);if(!persistScore())throw new IllegalStateException(tr("The watch did not confirm saving"));updateDisplay();back.run();}catch(Exception error){opponents=OpponentDirectory.decode(before);message(tr("Name not saved"),safe(error),back);}}
    private void showResultFilters(){
        LinearLayout content=panel("Result filters",null,MenuSection.RESULTS);
        secondaryButton(content,tr("Reset all filters"),this::resetResultFilters);
        section(content,"Match");
        if(!selectedSport.equals("squash")&&!selectedSport.equals("padel"))navigationButton(content,tr("Mode: ")+modeLabel(),()->chooseResultMode(this::showResultFilters));
        OpponentDirectory.Entry e=filterOpponent==null?null:opponents.get(filterOpponent);
        personButton(content,tr("Opponent: ")+(filterOpponent==null?tr("All"):filterOpponent.isEmpty()?tr("Unnamed"):e==null?tr("Unknown"):e.name),()->showOpponentPicker(null,true));
        String eventLabel=filterEvent==null?tr("All events"):filterEvent.isEmpty()?tr("No event"):filterEvent;
        navigationButton(content,tr("Event: ")+eventLabel,()->chooseEvent(
            ResultFilter.eventLabels(book,sportResults(-1),false,ui.locale),filterEvent,true,0,
            value->{filterEvent=value;resultsPage=0;showResultFilters();},this::showResultFilters));
        String[] orders={tr("Newest first"),tr("Event A–Z")};
        int sort=sortResultsByEvent?1:0;
        navigationButton(content,tr("Sort: ")+orders[sort],()->selectOption(
            tr("Sort results"),tr("Matches within an event are shown newest first."),orders,sort,
            value->{sortResultsByEvent=value==1;resultsPage=0;showResultFilters();},this::showResultFilters));
        section(content,"Date range");
        paragraph(content,tr("Dates: ")+(filterFrom==null?tr("any"):ui.filterDate(filterFrom))+tr(" to ")+(filterTo==null?tr("any"):ui.filterDate(filterTo)));
        secondaryButton(content,tr("Today"),()->{filterFrom=LocalDate.now();filterTo=filterFrom;showResults(0);});
        secondaryButton(content,tr("Last 7 days"),()->{filterTo=LocalDate.now();filterFrom=filterTo.minusDays(6);showResults(0);});
        secondaryButton(content,tr("This month"),()->{filterTo=LocalDate.now();filterFrom=filterTo.withDayOfMonth(1);showResults(0);});
        navigationButton(content,tr("Custom date range"),this::showDateRange);
        backButton(content,"Back to Results",()->showResults(resultsPage));
    }
    private boolean resultFiltersActive(){return filterOpponent!=null||filterEvent!=null||filterFrom!=null||filterTo!=null||filterMode>=0;}
    private void resetResultFilters(){
        filterOpponent=filterEvent=null;filterFrom=filterTo=null;filterMode=-1;showResultsFromTop(0);
    }
    private void showDateRange(){
        LinearLayout content=panel("Date range");paragraph(content,tr("Use YYYY-MM-DD. Leave either date empty for no limit."));
        int type=android.text.InputType.TYPE_CLASS_DATETIME|android.text.InputType.TYPE_DATETIME_VARIATION_DATE;
        EditText from=menuInput(content,tr("From: YYYY-MM-DD"),tr("From date"),type);
        EditText to=menuInput(content,tr("To: YYYY-MM-DD"),tr("To date"),type);
        if(filterFrom!=null)from.setText(filterFrom.toString());if(filterTo!=null)to.setText(filterTo.toString());
        primaryButton(content,tr("Apply dates"),()->{try{LocalDate a=from.getText().toString().trim().isEmpty()?null:LocalDate.parse(from.getText().toString().trim()),b=to.getText().toString().trim().isEmpty()?null:LocalDate.parse(to.getText().toString().trim());if(a!=null&&b!=null&&a.isAfter(b))throw new IllegalArgumentException(tr("From date must not follow To date"));filterFrom=a;filterTo=b;showResults(0);}catch(Exception invalid){from.setError(tr("Check both dates: YYYY-MM-DD, From before To"));}});backButton(content,tr("Cancel"),this::showResultFilters);
    }
    private String intensityProfileLink="";
    private PilotVitalProfile intensityProfile;
    private org.json.JSONObject lastSharedIntensity;
    private org.json.JSONObject sharedIntensity(LiveScoreClient.Session activeLink,MatchState m)throws Exception{
        if(!activeLink.id.equals(intensityProfileLink)){
            intensityProfileLink=activeLink.id;
            intensityProfile=pilotProfile(m.format(),null);
            lastSharedIntensity=null;
        }
        MatchSensorPilot.FreshPulse pulse=matchSensors==null?null:matchSensors.freshPulse(m.id());
        long now=System.currentTimeMillis();
        if(pulse==null){lastSharedIntensity=null;return null;}
        String level=VitalSharing.level(intensityProfile.rateBpm(pulse.bpm));
        if(level.isEmpty()){lastSharedIntensity=null;return null;}
        if(lastSharedIntensity==null||pulse.sampledAtMs-lastSharedIntensity.optLong("sampledAtMs")>=10_000L||
                now-lastSharedIntensity.optLong("sampledAtMs")>=VitalSharing.LIVE_MAX_AGE_MS){
            lastSharedIntensity=VitalSharing.freshLiveIntensity(new org.json.JSONObject()
                .put("level",level).put("sampledAtMs",pulse.sampledAtMs),now);
        }
        return lastSharedIntensity;
    }
    private void refreshSharedVitals(){
        LiveScoreClient.Session session=live==null?null:live.session();
        MatchState own=ownedSensorMatch();
        if(session==null||own==null||(!session.sharesIntensity&&!session.sharesCharts)||!session.matchId.equals(own.id()))return;
        try{live.offer(liveSnapshot());}catch(Exception ignored){}
    }
    private org.json.JSONObject liveSnapshot()throws Exception{
        boolean remote=rooms!=null && rooms.isHost() && rooms.displayed()!=null;
        MatchState m=remote?rooms.displayed():book.current();String phase=m.complete()?"finished":m.nextReady()?"interval":remote?"playing":needsResume()?"paused":sessionOngoing()?"playing":"ready";org.json.JSONArray scores=new org.json.JSONArray();for(int i=0;i<m.gameCount();i++)scores.put(new org.json.JSONObject().put("a",m.game(i).blue()).put("b",m.game(i).red()).put("matchTie",m.matchTie(i)).put("complete",m.game(i).winner()>=0));
        int server=m.complete()||m.game().winner()>=0?-1:m.server();org.json.JSONObject snapshot=new org.json.JSONObject().put("schema",1).put("matchId",m.id()).put("sport",m.format().sport).put("mode",m.format().doubles?"doubles":"singles").put("rules",m.format().description()).put("format",m.format().encode()).put("names",new org.json.JSONArray().put(m.format().doubles?teamName(m.id(),0,false):scoreName(null,0,false)).put(m.format().doubles?teamName(m.id(),1,false):singleOpponent(m.id(),false))).put("points",new org.json.JSONArray().put(m.game().displayPoint(0)).put(m.game().displayPoint(1))).put("sets",new org.json.JSONArray().put(m.gamesWon(0)).put(m.gamesWon(1))).put("setScores",scores).put("bestOf",m.bestOf()).put("server",server).put("serveName",slotName(server,m.id(),false)).put("scoreCall",m.format().pickleball()?m.game().pickleCall():"").put("phase",phase).put("winner",m.winner()).put("startedAt",remote?rooms.time("startedAt"):book.currentStartedAt()).put("finishedAt",remote?rooms.time("finishedAt"):book.currentFinishedAt()).put("retiredPlayer",m.retiredPlayer());
        snapshot.put("labels",new org.json.JSONArray().put(preferences.getString("my_name","")).put(opponents.roleName(m.id(),0)).put(opponents.roleName(m.id(),1)).put(opponents.roleName(m.id(),2)));
        if(remote)snapshot.put("names",new org.json.JSONArray().put(rooms.team(0)).put(rooms.team(1))).put("serveName",rooms.serveName(server));
        HeadToHead history=HeadToHead.from(m,book.newestFirst(),opponents);
        if(history!=null){MatchResult last=history.last;org.json.JSONArray previous=new org.json.JSONArray();for(int i=0;i<last.gameCount();i++)previous.put(new org.json.JSONObject().put("a",last.points(i,0)).put("b",last.points(i,1)).put("matchTie",last.isMatchTie(i)).put("complete",last.setComplete(i)));
            snapshot.put("headToHead",new org.json.JSONObject().put("won",history.won).put("lost",history.lost).put("last",new org.json.JSONObject().put("date",last.date).put("sets",new org.json.JSONArray().put(last.gamesWon(0)).put(last.gamesWon(1))).put("scores",previous).put("winner",last.winner()).put("retiredPlayer",last.retiredPlayer)));}
        LiveScoreClient.Session activeLink=live==null?null:live.session();
        MatchState own=ownedSensorMatch();
        boolean ownReadings=own!=null&&own.id().equals(m.id());
        if(activeLink!=null&&activeLink.sharesIntensity&&activeLink.matchId.equals(m.id())&&ownReadings&&"playing".equals(phase)){
            org.json.JSONObject intensity=sharedIntensity(activeLink,m);
            if(intensity!=null)snapshot.put("vitalIntensity",intensity);
        }else lastSharedIntensity=null;
        if(activeLink!=null&&activeLink.sharesCharts&&activeLink.matchId.equals(m.id())&&ownReadings&&
                matchSensors!=null&&!matchSensors.disabledFor(m.id())){
            MatchSensorSummary totals;java.util.SortedMap<Integer,Long> ends;
            long started;
            if(m.complete()){
                MatchSensorPilot.Report report=matchSensors.report(m.id());
                totals=report!=null&&report.finished?report.totals:null;
                ends=report!=null&&report.finished?report.setEnds:java.util.Collections.emptySortedMap();
                started=report!=null?report.startedAt:0;
            }else{
                totals=matchSensors.liveSummary(m.id());ends=matchSensors.liveSetEnds(m.id());
                started=matchSensors.liveStartedAt(m.id());
            }
            if(totals!=null&&started>0){
                java.util.SortedMap<Integer,Long> verifiedEnds=new java.util.TreeMap<>();
                for(java.util.Map.Entry<Integer,Long> end:ends.entrySet())if(end.getKey()<m.gameCount()&&m.game(end.getKey()).winner()>=0)verifiedEnds.put(end.getKey(),end.getValue());
                long observed=VitalChartSharing.latestCapture(totals);
                org.json.JSONObject timeline=VitalChartSharing.aggregate(totals,verifiedEnds,m.complete(),Math.max(0,activeLink.chartsConsentAt-started));
                if(observed>=0&&timeline!=null){
                    org.json.JSONArray sharedRows=timeline.getJSONArray("rows");
                    // A reading omitted from the aggregate must not refresh stale chart data.
                    observed=Math.min(observed,(sharedRows.getJSONArray(sharedRows.length()-1).getInt(0)+1L)*VitalChartSharing.MINUTE-1);
                    org.json.JSONObject shared=VitalChartSharing.sanitizePublic(new org.json.JSONObject()
                        .put("timeline",timeline).put("observedMinute",(started+observed)/VitalChartSharing.MINUTE),m.complete(),System.currentTimeMillis());
                    if(shared!=null)snapshot.put("vitalChart",shared);
                }
            }
        }
        return snapshot;
    }

    org.json.JSONObject roomSnapshot() throws Exception {
        MatchState m=book.current();
        org.json.JSONArray labels=new org.json.JSONArray().put(preferences.getString("my_name",""))
            .put(opponents.roleName(m.id(),0)).put(opponents.roleName(m.id(),1)).put(opponents.roleName(m.id(),2));
        String zone=book.currentZoneId().isEmpty()?java.time.ZoneId.systemDefault().getId():book.currentZoneId();
        return new org.json.JSONObject().put("schema",1).put("match",m.encode()).put("labels",labels)
            .put("startedAt",book.currentStartedAt()).put("finishedAt",book.currentFinishedAt())
            .put("zone",zone).put("final",m.complete());
    }
    String roomMatchId(){return book.current().id();}
    boolean hasAudienceLink(){return live.session()!=null&&live.session().matchId.equals(roomMatchId());}
    private void sharingButton(LinearLayout page,MatchRooms.Entry entry){
        navigationButton(page,rooms.title(),()->{scrollPositions.remove("room-hub");rooms.open(entry);});
    }
    void sharingBack(LinearLayout page,MatchRooms.Entry entry){
        switch(entry){
            case SPORTS:backButton(page,"Back to sports",this::showSports);break;
            case SPORT:backButton(page,"Back to Menu",this::showMenu);break;
            case MATCH:backButton(page,"Back to Current match",this::showMatchControls);break;
            case SHARED:backButton(page,"Back to Menu",rooms::menu);break;
        }
    }
    void chooseSharingMatch(MatchRooms.Entry entry,boolean audience,String createLabel,Runnable ready){
        if(rooms.readOnly()){rooms.hub();return;}
        MatchState current=book.current();
        boolean usable=!current.complete()&&(hasCurrentMatch()||entry==MatchRooms.Entry.MATCH);
        boolean audienceFinal=audience&&current.complete()&&(entry==MatchRooms.Entry.MATCH||hasAudienceLink());
        if(usable||audienceFinal){ready.run();return;}
        if(entry!=MatchRooms.Entry.SPORTS){
            showSharingSetup(rooms::hub,ready,createLabel,location);
            return;
        }
        LinearLayout page=roomPanel(tr("Choose sport"),"sharing-sport");
        for(String sport:ui.sortedSports()){
            Button choice=navigationButton(page,tr(MatchFormat.name(sport)),()->{
                if(!selectSport(sport))return;
                location.title=MatchFormat.name(sport);
                showSharingSetup(()->chooseSharingMatch(entry,audience,createLabel,ready),ready,createLabel,location.parent);
            });
            sportButton(choice,sport);
        }
        backButton(page,tr("Back"),rooms::hub);
    }
    private void showSharingSetup(Runnable back,Runnable ready,String createLabel,MenuLocation hub){
        sharedArea=false;
        showNewMatch(back,()->{
            // The setup is complete. Start the sharing screen from the hub.
            location=hub;
            ready.run();
        },createLabel);
    }
    boolean roomAlreadySaved(String id){return book.result(id)!=null;}
    boolean roomLocalFinished(){return book.current().complete();}
    boolean roomPageVisible(View page){return panel!=null && panel.isShowing() && page.getRootView()==panel.getWindow().getDecorView();}
    boolean roomPanelVisible(String key){return panel!=null && key.equals(panelScrollKey);}
    boolean roomMenuVisible(){return roomPanelVisible("room-menu");}
    boolean roomCancelVisible(){return roomPanelVisible("room-cancel");}
    boolean roomScoreVisible(){return panel==null;}
    void refreshRoomScore(){updateDisplay();}
    String roomSport(String sport){return tr(MatchFormat.name(sport));}
    void restoreLocalScore(){counter.match(book.current());counter.remote(null,false);updateDisplay();}
    LinearLayout roomPanel(String title,String key){
        if("room-menu".equals(key) && (panel==null || roomCancelVisible()))scrollPositions.remove(key);
        sharedArea=true;
        MenuSection section=("room-menu".equals(key)||"room-details".equals(key))?MenuSection.CURRENT_MATCH:
                "room-seat".equals(key)?MenuSection.RESULTS:"sharing-sport".equals(key)?MenuSection.SPORTS:MenuSection.SHARING;
        LinearLayout content=panel(title,key,section);panelShortcut=false;return content;
    }
    void roomMessage(String msg,Runnable back){
        LinearLayout p=roomPanel(rooms.title(),"room-message");paragraph(p,msg);
        backButton(p,rooms.text("Back","Zurück","Retour","Volver"),back);
    }
    void pauseForRoom(){
        if(preferences.contains(MatchDisplayPolicy.ACTIVE_MATCH))setSession(false,true);
    }
    void saveRoomResult(MatchState match,org.json.JSONObject data,int seat,boolean host)throws Exception{
        if(book.result(match.id())!=null)return;
        MatchBook next=MatchBook.decode(book.encode());OpponentDirectory names=OpponentDirectory.decode(opponents.encode());
        String[] labels=new String[4];for(int i=0;i<4;i++)labels[i]=data.getJSONArray("labels").getString(i);
        SharedResult.save(next,names,match,labels,data.getLong("startedAt"),data.getLong("finishedAt"),data.getString("zone"),seat,host);
        commitRoomBooks(next,names,host);
    }
    void discardRoomDraft(String id)throws Exception{
        if(!book.current().id().equals(id) || book.current().complete())return;
        MatchBook next=MatchBook.decode(book.encode());OpponentDirectory names=OpponentDirectory.decode(opponents.encode());
        next.discardCurrent(UUID.randomUUID().toString());names.forgetMatch(id);commitRoomBooks(next,names,true);
        if(live!=null)live.discard();
    }
    private void commitRoomBooks(MatchBook next,OpponentDirectory names,boolean resetCurrent)throws Exception{
        SharedPreferences.Editor edit=preferences.edit().putString("match_book",next.encode()).putString("opponent_book",names.encode());
        if(resetCurrent)edit.remove(MatchDisplayPolicy.ACTIVE_MATCH).remove("match_ready_id").putBoolean("match_paused",false);
        if(!edit.commit())throw new java.io.IOException("Could not save match history");
        book=next;opponents=names;counter.match(book.current());
    }
    void openSavedRoomResult(String id,String sport){
        restoreLocalScore();selectedSport=sport;sharedArea=false;
        if(!sportLocked()&&!unsavedFinish()){FinishedMatchReview.openShared(preferences,book,id,System.currentTimeMillis());checkFinishedReview();}
        showResult(id,this::showSports,rooms.text("Back to sports","Zur Sportauswahl","Retour aux sports","Volver a deportes"));
    }

    private String liveState(LiveScoreClient.Session s){return s==null?"none":s.id+(s.ready?":ready":":creating")+(s.chartsRemovalPending?":removing":"");}
    private void onLiveStatusChanged(String ignored){
        if(!resumed||ambient||isFinishing()||isDestroyed()||panel==null||!panel.isShowing()||!panelPage.equals("Live scoreboard"))return;
        LiveScoreClient.Session s=live.session();String state=liveState(s);
        if(!state.equals(livePanelState)){
            if(s!=null&&s.ready&&livePanelState.startsWith(s.id+":creating"))showAudienceQr(s);else showLive();
        }else if(liveText!=null)liveText.setText(tr(live.status()));
    }
    private void showAudienceQr(LiveScoreClient.Session s){if(s!=live.session()||!s.ready||!s.matchId.equals(book.current().id()))return;showQr(s.link(),tr("Scan to follow live"),this::showLive,"Back to Live scoreboard");}
    private boolean allowLiveIntensity(){
        MatchState own=ownedSensorMatch();
        return matchSensors!=null&&matchSensors.enabled()&&matchSensors.wantHeart()&&
            own!=null&&!own.complete()&&!matchSensors.disabledFor(own.id());
    }
    private boolean allowLiveCharts(){
        MatchState own=ownedSensorMatch();
        return matchSensors!=null&&matchSensors.enabled()&&
            own!=null&&!own.complete()&&!matchSensors.disabledFor(own.id());
    }
    private void confirmAudienceCharts(Runnable approved,Runnable cancelled){
        scrollPositions.remove("audience-chart-choice");
        LinearLayout c=panel(ui.pick("Share numeric match vitals?","Numerische Vitalwerte teilen?","Partager les mesures chiffrées ?","¿Compartir datos vitales numéricos?"),"audience-chart-choice",MenuSection.SHARING);
        compactShareText(c,ui.pick(
            "Anyone with the spectator link (even forwarded) sees your minute-level pulse, steps, estimated distance and calories from consent onward.",
            "Jeder mit dem Zuschauerlink (auch weitergeleitet) sieht ab Freigabe Puls, Schritte, gesch. Distanz und Kalorien pro Minute.",
            "Toute personne ayant le lien, même transféré, voit dès ton accord pouls, pas, distance est. et calories par minute.",
            "Cualquiera con el enlace, incluso reenviado, ve desde tu permiso pulso, pasos, distancia y calorías estimadas por minuto."));
        compactShareText(c,ui.pick(
            "This match only. Turn off anytime; offline removal waits for connection. Copies may remain. Expires with score.",
            "Nur diese Partie. Stopp jederzeit; offline erst bei Verbindung. Kopien können bleiben. Ablauf mit Endstand.",
            "Ce match uniquement. Arrêt possible ; hors ligne, attend la connexion. Copies possibles. Expire avec le score.",
            "Solo este partido. Desactiva cuando quieras; sin conexión espera. Pueden quedar copias. Caduca con el marcador."));
        compactShareButton(primaryButton(c,ui.pick("Do not share charts","Keine Charts teilen","Ne pas partager les courbes","No compartir gráficos"),cancelled));
        compactShareButton(secondaryButton(c,ui.pick("Share numeric charts","Numerische Charts teilen","Partager les courbes chiffrées","Compartir gráficos numéricos"),approved));
        compactShareButton(backButton(c,"Back",cancelled));
    }
    private void startAudience(boolean shareIntensity){startAudience(shareIntensity,false);}
    private void startAudience(boolean shareIntensity,boolean shareCharts){
        try{
            live.start(liveSnapshot(),shareIntensity&&allowLiveIntensity(),shareCharts&&allowLiveCharts());
            refreshSharedVitals();
            LiveScoreClient.Session started=live.session();
            if(started!=null&&started.ready)showAudienceQr(started);else showLive();
        }catch(Exception e){message(tr("Cannot share"),safe(e),this::showLive);}
    }
    private android.widget.Switch audienceSwitch(LinearLayout c,String label,String detail,boolean checked){
        android.widget.Switch control=shareSwitch(c,label,checked);
        android.text.SpannableString formatted=new android.text.SpannableString(label+"\n"+detail);
        formatted.setSpan(new android.text.style.RelativeSizeSpan(.86f),label.length()+1,formatted.length(),0);
        control.setText(formatted);
        return control;
    }
    private android.widget.Switch audienceIntensitySwitch(LinearLayout c,boolean checked){
        return audienceSwitch(c,ui.pick("Intensity","Intensität","Intensité","Intensidad"),
            ui.pick("Relative","Vergleich","Relatif","Relativa"),checked);
    }
    private android.widget.Switch audienceChartSwitch(LinearLayout c,boolean checked){
        return audienceSwitch(c,ui.pick("Charts","Charts","Courbes","Gráficos"),
            ui.pick("Readings","Messwerte","Mesures","Medidas"),checked);
    }
    void showLive(){showLive(false,false);}
    private void showLive(boolean draftIntensity,boolean draftCharts){
        if(rooms.readOnly()&&!rooms.isHost()){rooms.hub();return;}
        if(live.session()==null)scrollPositions.remove("live");
        LinearLayout c=panel("Live scoreboard","live",MenuSection.SHARING);liveText=compactShareText(c,tr(live.status()));LiveScoreClient.Session s=live.session();livePanelState=liveState(s);
        if(s!=null){
            if(s.ready){
                compactShareButton(primaryNavigationButton(c,tr("Show audience QR"),()->showAudienceQr(s)));
                if(nfc.canSend())compactShareButton(navigationButton(c,tr("Share page via NFC"),()->nfc.shareLink(s.link(),this::showLive,"Back to Live scoreboard")));
            }else compactShareText(c,ui.pick("Creating link… QR opens when ready.","Link wird erstellt… QR öffnet danach.","Création du lien… QR dès que prêt.","Creando enlace… QR al estar listo."));
            // The same independent switches show each live consent and allow immediate local revocation.
            if(s.sharesIntensity||allowLiveIntensity()){
                android.widget.Switch intensity=audienceIntensitySwitch(c,s.sharesIntensity);
                intensity.setOnCheckedChangeListener((control,checked)->{
                    if(s!=live.session())return;
                    if(!checked)live.stopSharingIntensity();
                    else if(allowLiveIntensity()){live.enableSharingIntensity();lastSharedIntensity=null;refreshSharedVitals();}
                    showLive();
                });
            }
            if(s.sharesCharts||allowLiveCharts()||s.chartsRemovalPending){
                android.widget.Switch charts=audienceChartSwitch(c,s.sharesCharts);
                charts.setEnabled(s.sharesCharts||allowLiveCharts()&&!s.chartsRemovalPending);
                charts.setOnCheckedChangeListener((control,checked)->{
                    if(s!=live.session())return;
                    if(!checked){live.stopSharingCharts();showLive();return;}
                    if(allowLiveCharts()&&!s.chartsRemovalPending)confirmAudienceCharts(()->{
                        if(s==live.session()&&allowLiveCharts()){live.enableSharingCharts();refreshSharedVitals();}showLive();
                    },this::showLive);
                    else showLive();
                });
            }
            if(s.chartsRemovalPending)compactShareText(c,ui.pick("Chart removal pending connection.","Chart-Entfernung wartet auf Verbindung.","Retrait des courbes en attente de connexion.","Retirada de gráficos pendiente de conexión."));
            compactShareButton(secondaryButton(c,tr("Stop sharing"),()->{live.stop(true);showLive();}));
            if(s.ready)compactShareText(c,ui.pick(
                "View only · anyone with link · up to 8 h; final score 10 min.","Nur Ansicht · jeder mit Link · max. 8 Std.; Endstand 10 Min.","Lecture seule · tout détenteur du lien · 8 h max ; score final 10 min.","Solo lectura · cualquiera con enlace · hasta 8 h; resultado final 10 min."));
        }else{
            compactShareText(c,ui.pick(
                "Anyone with the link sees scores, names and the head-to-head summary.",
                "Jeder mit Link sieht Spielstand, Namen und Duell-Bilanz.",
                "Toute personne ayant le lien voit scores, noms et bilan des duels.",
                "Cualquiera con el enlace ve marcador, nombres y resumen de duelos."));
            final android.widget.Switch intensity=allowLiveIntensity()?audienceIntensitySwitch(c,draftIntensity):null;
            final android.widget.Switch charts=allowLiveCharts()?audienceChartSwitch(c,draftCharts):null;
            // Do not store either public choice or use the remembered private journal preferences.
            compactShareButton(primaryButton(c,tr("Start live sharing"),()->{
                boolean shareIntensity=intensity!=null&&intensity.isChecked();
                boolean shareCharts=charts!=null&&charts.isChecked();
                if(shareCharts)confirmAudienceCharts(()->startAudience(shareIntensity,true),()->showLive(shareIntensity,false));
                else startAudience(shareIntensity,false);
            }));
            if(intensity!=null||charts!=null)compactShareText(c,ui.pick(
                "This match only. Copies may remain.",
                "Nur diese Partie. Kopien möglich.",
                "Ce match uniquement. Copies possibles.",
                "Solo este partido. Pueden quedar copias."));
            compactShareText(c,ui.pick(
                "View only · 8 h max; final score 10 min. Internet to start. Offline scores retry on reconnect.",
                "Nur Ansicht · max. 8 Std.; Endstand 10 Min. Internet zum Start. Offline-Spielstände werden nach Verbindung gesendet.",
                "Lecture seule · 8 h max ; score final 10 min. Internet au départ. Scores hors ligne envoyés à la reconnexion.",
                "Solo lectura · 8 h máx.; resultado final 10 min. Internet al iniciar. Marcadores sin conexión se reenvían al conectar."));
        }
        if(s!=null && s.ready && !book.current().complete())rooms.watchInvitesFromLive(c);
        compactShareButton(backButton(c,rooms.backToSharing(),rooms::hub));
    }
    private java.util.Map<String,String> backupSettings(){java.util.Map<String,String> out=new java.util.TreeMap<>();for(java.util.Map.Entry<String,?> e:preferences.getAll().entrySet())if(BackupArchive.settingKey(e.getKey()))out.put(e.getKey(),String.valueOf(e.getValue()));return out;}
    private String backupOverride="",transferBackupOverride="";
    private void showBackup(){LinearLayout c=panel("Backup & restore");paragraph(c,tr("A complete backup includes all sports, players, your name, favourite formats, settings and the current match with Undo. Keep downloaded backups private."));primaryNavigationButton(c,tr("Create or restore backup"),()->{backupOverride="";openPhone("backup",false,this::showBackup,"Back to Backup");});paragraph(c,tr("Scan the phone QR to download or choose a backup. Restoring replaces local data after review; unfinished matches return paused."));if(preferences.contains("backup_before_restore"))navigationButton(c,tr("Download previous data copy"),()->{backupOverride=preferences.getString("backup_before_restore","");openPhone("backup",false,this::showBackup,"Back to Backup");});backButton(c,"Back to Settings",this::showSettings);}
    private void previewBackupRestore(org.json.JSONObject payload,TransferClient.Session session)throws Exception{
        if(!transferSnapshotBackup)throw new IllegalArgumentException(tr("Start Backup & restore on the watch first"));
        if(!payload.getString("baseDirectory").equals(TransferClient.base(book,opponents))||!payload.getString("currentMatchId").equals(book.current().id()))throw new IllegalArgumentException(tr("Watch data changed. Start a fresh backup link."));
        final BackupArchive restored=BackupArchive.parse(payload.getString("restoreBackup"));final String before=book.encode(),namesBefore=opponents.encode();final java.util.Map<String,String> settingsSnapshot=backupSettings();final String settingsBefore=BackupArchive.create(book,opponents,settingsSnapshot);
        LinearLayout c=panel("Restore this backup?");paragraph(c,tr("Backup from ")+restored.createdAt+"\n"+restored.book.count()+tr(" saved matches\n")+restored.directory.list(true).size()+tr(" players\nYour name: ")+restored.settings.getOrDefault("my_name",tr("Me")));paragraph(c,tr("Replace all local match history, players, settings and the current match? Current local data will be kept as a recovery copy. An unfinished restored match will be paused."));
        primaryButton(c,tr("Replace data & restore"),()->{
            try{if(session.expired()||!before.equals(book.encode())||!namesBefore.equals(opponents.encode())||!settingsSnapshot.equals(backupSettings()))throw new IllegalArgumentException(tr("Watch data changed or the link expired. Receive a fresh preview."));
                SharedPreferences.Editor edit=preferences.edit();for(String k:preferences.getAll().keySet())if(BackupArchive.settingKey(k))edit.remove(k);
                for(java.util.Map.Entry<String,String> e:restored.settings.entrySet()){String k=e.getKey(),v=e.getValue();if(k.equals("last_best_of")||k.startsWith("last_best_"))edit.putInt(k,Integer.parseInt(v));else if(k.equals("match_keep_awake_v3")||k.equals("match_reminders")||k.equals(ScoreSpeech.PREFERENCE)||k.equals("match_paused"))edit.putBoolean(k,Boolean.parseBoolean(v));else edit.putString(k,v);}
                edit.putString("match_book",restored.book.encode()).putString("opponent_book",restored.directory.encode()).putString("backup_before_restore",settingsBefore).remove(MatchDisplayPolicy.ACTIVE_MATCH).putBoolean("match_paused",!restored.book.current().complete()&&(restored.book.current().hasPoints()||restored.settings.containsKey("match_ready_id")));
                if(!edit.commit())throw new IllegalStateException(tr("Restore was not saved. Your previous data is kept."));if(live!=null)live.stop(true);configureSpeech();book=restored.book;opponents=restored.directory;selectedSport=sportLocked()?book.current().format().sport:restored.settings.getOrDefault("selected_sport",book.current().format().sport);manualMatch=null;transfer=null;counter.match(book.current());updateDisplay();tasks.execute(()->{try{TransferClient.end(session);}catch(Exception ignored){}});message(tr("Backup restored"),book.count()+tr(" results and ")+opponents.list(true).size()+tr(" players restored. Resume your match when ready."),this::showBackup);
            }catch(Exception e){message(tr("Backup not restored"),safe(e),this::showBackup);}
        });backButton(c,tr("Cancel"),this::showTransfer);
    }
    private void openPhone(String view,boolean filtered,Runnable back,String backLabel){openPhone(view,filtered,back,backLabel,"");}
    private void openPhone(String view,boolean filtered,Runnable back,String backLabel,String resultId){
        if(transferBusy){message(tr("Transfer in progress"),tr("Wait for the current request, then open the phone link again."),back);return;}
        transferResultId=resultId;
        transferView=view;transferFiltered=filtered;transferReturn=back;transferReturnLabel=backLabel;beginTransfer(filtered);
    }
    private void beginTransfer(boolean filtered){
        if(transferBusy)return;
        final boolean includeNotes=transferView.equals("journal");
        if(transfer!=null&&!transfer.expired()){
            if(transfer.includesNotes!=includeNotes||transfer.includesVitals&&!transferResultId.isEmpty())message(tr("Transfer already open"),tr("End the current phone link to open this one."),this::showTransfer);
            else if(transferSnapshotBackup!=transferView.equals("backup")||transferView.equals("backup")&&!transferBackupOverride.equals(backupOverride)||filtered||transferSnapshotFiltered&&!transferView.equals("opponents"))message(tr("Transfer already open"),tr("End the current transfer first, then export your selected results. This keeps its existing phone changes available until you finish."),this::showTransfer);
            else showTransfer();return;
        }
        final boolean backupMode=transferView.equals("backup");
        final List<MatchResult> selected=backupMode?java.util.Collections.emptyList():filtered?new java.util.ArrayList<>(filteredResults()):ResultFilter.select(book,opponents,null,null,null);
        if(includeNotes&&transferResultId.isEmpty()){
            confirmJournalVitals(filtered,selected);return;
        }
        createPhoneTransfer(filtered,selected,null);
    }
    private boolean hasJournalVitals(List<MatchResult> selected){
        for(MatchResult result:selected){
            MatchSensorPilot.Report report=matchSensors.report(result.id);
            if(VitalSharing.hasCompleteJournalReport(report))return true;
        }
        return false;
    }
    // These are local preferences for private journal link creation only. Never read
    // them from public live sharing or from an existing, already-created link.
    private static final String JOURNAL_VITALS="journal_include_vitals", JOURNAL_CHARTS="journal_include_charts";
    private void confirmJournalVitals(boolean filtered,List<MatchResult> selected){
        // Each new link begins at its disclosure, even if a prior choice was scrolled.
        scrollPositions.remove("phone-vitals-choice");
        LinearLayout content=panel(phoneTitle(),"phone-vitals-choice",phoneSection());
        final boolean available=matchSensors!=null&&hasJournalVitals(selected);
        compactShareText(content,ui.pick(
            "1 h · Anyone with link sees selected data. Own devices only.",
            "1 Std. · Jeder mit Link sieht Daten. Nur eigene Geräte.",
            "1 h · Tout détenteur du lien voit les données. Tes appareils uniquement.",
            "1 h · Cualquiera con el enlace ve los datos. Solo tus dispositivos."));
        boolean savedVitals=preferences.getBoolean(JOURNAL_VITALS,false);
        boolean savedCharts=preferences.getBoolean(JOURNAL_CHARTS,false)&&savedVitals;
        android.widget.Switch vitals=shareSwitch(content,ui.pick("Include vitals","Vitalwerte","Mesures","Datos vitales"),savedVitals&&available);
        android.widget.Switch charts=shareSwitch(content,ui.pick("Include charts","Charts","Courbes","Gráficos"),savedCharts&&available);
        vitals.setEnabled(available);charts.setEnabled(available&&vitals.isChecked());
        // Display only relevant data-scope details, immediately above the explicit
        // creation action; no long explanations break the two toggle rows apart.
        TextView scope=compactShareText(content,"");
        Runnable describe=()->{
            String text=vitals.isChecked()?ui.pick(
                "Pulse · steps · est. kcal · effort","Puls · Schritte · gesch. kcal · Intensität","Pouls · pas · kcal est. · effort","Pulso · pasos · kcal est. · esfuerzo"):
                ui.pick("No vitals in this link","Keine Vitalwerte im Link","Aucune mesure dans le lien","Sin datos vitales en el enlace");
            if(charts.isChecked())text+="\n"+ui.pick("Minute values · incl. est. distance","Minutenwerte · inkl. gesch. Distanz","Valeurs par minute · distance est.","Valores por minuto · distancia est.");
            scope.setText(text);
        };
        describe.run();
        vitals.setOnCheckedChangeListener((control,checked)->{
            if(!available)return;
            if(!checked)charts.setChecked(false);
            charts.setEnabled(checked);
            preferences.edit().putBoolean(JOURNAL_VITALS,checked).putBoolean(JOURNAL_CHARTS,checked&&charts.isChecked()).apply();describe.run();
        });
        // Merely opening or changing a switch creates no link. The user reviews the
        // current scope on every new creation, then explicitly taps Create link.
        compactShareButton(primaryButton(content,tr("Create phone link"),()->{
            try{createPhoneTransfer(filtered,selected,available&&vitals.isChecked()?VitalSharing.journal(selected,matchSensors::report,result->pilotProfile(result.format,result),charts.isChecked()):null);}
            catch(Exception e){message(tr("Transfer unavailable"),safe(e),transferReturn);}
        }));
        TextView note=compactShareText(content,available?ui.pick(
            "Charts: up to 12 recent timed matches; others keep summaries. Gaps remain unmeasured.",
            "Charts: bis 12 letzte Partien mit Zeitstempeln. Sonst Zusammenfassungen. Lücken bleiben sichtbar.",
            "Courbes : 12 matchs récents horodatés au plus ; sinon résumés. Lacunes visibles.",
            "Gráficos: hasta 12 partidos con fechas; resto, resúmenes. Sin rellenar huecos."):
            ui.pick("No recorded vitals in this selection.","Keine Vitalwerte in dieser Auswahl.","Aucune mesure dans cette sélection.","Sin datos vitales en esta selección."));
        if(available){
            note.setVisibility(charts.isChecked()?View.VISIBLE:View.GONE);
            android.widget.CompoundButton.OnCheckedChangeListener updateCharts=(control,checked)->{
                preferences.edit().putBoolean(JOURNAL_CHARTS,vitals.isChecked()&&checked).apply();
                describe.run();note.setVisibility(checked?View.VISIBLE:View.GONE);
            };
            charts.setOnCheckedChangeListener(updateCharts);
        }
        compactShareButton(backButton(content,transferReturnLabel,transferReturn));
    }
    private android.widget.Switch shareSwitch(LinearLayout content,String label,boolean checked){
        android.widget.Switch control=new android.widget.Switch(this);
        control.setText(label);control.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);control.setTextSize(14);control.setTextColor(MENU_CONTROL_TEXT);control.setSingleLine(false);
        control.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        control.setMinHeight(dp(48));control.setMinimumHeight(dp(48));
        control.setPadding(dp(9),dp(4),dp(7),dp(4));
        control.setSwitchPadding(dp(4));control.setShowText(false);
        control.setTrackTintList(new ColorStateList(new int[][]{{-android.R.attr.state_enabled},{android.R.attr.state_checked},{}},new int[]{0xff303742,0xff287ac2,0xff495363}));
        control.setThumbTintList(new ColorStateList(new int[][]{{-android.R.attr.state_enabled},{android.R.attr.state_checked},{}},new int[]{0xff687589,0xffe6f4ff,0xffc7d2de}));
        GradientDrawable shape=new GradientDrawable();shape.setColor(SECONDARY_FILL);shape.setCornerRadius(dp(ROW_RADIUS_DP));
        control.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40ffffff),shape,null));
        control.setChecked(checked);control.setMinWidth(0);control.setMinimumWidth(0);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(roundMenu()?roundControlWidth():-1,-2);lp.gravity=Gravity.CENTER_HORIZONTAL;lp.bottomMargin=dp(3);content.addView(control,lp);
        return control;
    }
    private TextView compactShareText(LinearLayout content,String text){
        TextView view=paragraph(content,text);
        view.setTextSize(12);
        view.setPadding(dp(2),dp(2),dp(2),dp(4));
        return view;
    }
    private Button compactShareButton(Button button){
        // Keep 48dp touch targets; remove vertical space around them, not the targets.
        LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)button.getLayoutParams();
        lp.bottomMargin=dp(3);lp.topMargin=0;if(roundMenu()){lp.width=roundControlWidth();lp.gravity=Gravity.CENTER_HORIZONTAL;}button.setLayoutParams(lp);
        button.setPadding(dp(7),dp(4),dp(7),dp(4));
        if(roundMenu())reserveRoundEnd(roundControlWidth());
        return button;
    }
    private Button compactShareChoice(LinearLayout content,String label,String detail,boolean primary,Runnable action){
        Button button=compactShareButton(primary?primaryButton(content,label,action):secondaryButton(content,label,action));
        if(detail!=null){
            android.text.SpannableString formatted=new android.text.SpannableString(label+"\n"+detail);
            formatted.setSpan(new android.text.style.RelativeSizeSpan(.86f),label.length()+1,formatted.length(),0);
            button.setText(formatted);
        }
        return button;
    }
    private void createPhoneTransfer(boolean filtered,List<MatchResult> selected,org.json.JSONObject vitals){
        if(transferBusy)return;
        final boolean includeNotes=transferView.equals("journal"),backupMode=transferView.equals("backup");
        final String saved=book.encode(),names=opponents.encode(),myName=preferences.getString("my_name","");final String backupCopy=backupOverride;
        final String sport=selectedSport;final boolean includeVitals=includeNotes&&transferResultId.isEmpty();
        final java.util.Map<String,String> backupSettings=backupSettings();
        transferBusy=true;LinearLayout content=panel("Preparing phone link","phone-transfer:"+transferView+(transferResultId.isEmpty()?"":":card"),phoneSection());if(includeNotes&&transferResultId.isEmpty())compactShareText(content,ui.pick("Encrypted link · internet needed on both devices.","Verschlüsselter Link · beide Geräte brauchen Internet.","Lien chiffré · Internet sur les deux appareils.","Enlace cifrado · Internet en ambos dispositivos."));else paragraph(content,tr("Creating an encrypted phone link. Both devices need internet."));backButton(content,transferReturnLabel,transferReturn);
        final Dialog waiting=panel;
        tasks.execute(()->{try{TransferClient.Session created=TransferClient.create(MatchBook.decode(saved),OpponentDirectory.decode(names),selected,sport,myName,backupMode?(backupCopy.isEmpty()?BackupArchive.create(MatchBook.decode(saved),OpponentDirectory.decode(names),backupSettings):backupCopy):null,includeNotes,includeVitals?vitals:null);onUi(()->transferCreated(created,filtered,backupMode,backupCopy,waiting));}catch(Exception error){onUi(()->{transferBusy=false;if(panel==waiting)message(tr("Transfer unavailable"),safe(error),transferReturn);});}});
    }
    private void transferCreated(TransferClient.Session created,boolean filtered,boolean backupMode,String backupCopy,Dialog waiting){transferBusy=false;transfer=created;transferBackupOverride=backupCopy;transferSnapshotFiltered=filtered;transferSnapshotBackup=backupMode;if(panel==waiting)showTransfer();}
    private MenuSection phoneSection(){
        if(!transferResultId.isEmpty())return MenuSection.SHARING;
        if(transferView.equals("opponents"))return MenuSection.PLAYERS;
        if(transferView.equals("backup"))return MenuSection.SETTINGS;
        return MenuSection.RESULTS;
    }
    private String phoneTitle(){return transferView.equals("backup")?tr("Backup & restore"):transferView.equals("opponents")?tr("Edit names on phone"):transferView.equals("import")?tr("Import CSV"):transferView.equals("journal")&&transferResultId.isEmpty()?ui.pick("Phone link","Handylink","Lien téléphone","Enlace móvil"):tr("Results on phone");}
    private String phoneLink(){return transfer.link()+"&view="+(transferView.equals("journal")?"results":transferView)+(transferResultId.isEmpty()?"":"&match="+transferResultId);}
    private void showTransfer(){
        LinearLayout content=panel(phoneTitle(),"phone-transfer:"+transferView+(transferResultId.isEmpty()?"":":card"),phoneSection());
        final boolean journal=transferView.equals("journal")&&transferResultId.isEmpty();
        if(transfer==null||transfer.expired()){
            if(journal)compactShareText(content,ui.pick("No active link.","Kein aktiver Link.","Aucun lien actif.","Sin enlace activo."));
            else paragraph(content,tr("No active phone link. Create a new encrypted link."));
            Button create=primaryButton(content,tr("Create phone link"),()->{transfer=null;beginTransfer(transferFiltered);});if(journal)compactShareButton(create);
        }else{
            if(transfer.includesNotes==transferView.equals("journal")&&transferSnapshotBackup==transferView.equals("backup")&&(!transfer.includesVitals||transferResultId.isEmpty())){
                if(journal){
                    String scope=transfer.includesVitalCharts?ui.pick("Vitals + charts","Vitalwerte + Charts","Mesures + courbes","Datos + gráficos"):transfer.includesVitals?ui.pick("With vitals","Mit Vitalwerten","Avec mesures","Con datos vitales"):ui.pick("Without vitals","Ohne Vitalwerte","Sans mesures","Sin datos vitales");
                    String time=java.time.Instant.ofEpochMilli(transfer.expiresAt).atZone(java.time.ZoneId.systemDefault()).format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
                    compactShareText(content,scope+" · "+ui.pick("until ","bis ","jusqu’à ","hasta ")+time);
                    compactShareText(content,ui.pick("Only your own devices.","Nur eigene Geräte.","Tes appareils uniquement.","Solo tus dispositivos."));
                }
                Button qr=primaryNavigationButton(content,tr("Show phone QR"),()->showQr(phoneLink(),tr("Scan with phone"),this::showTransfer,"Back to phone link"));if(journal)compactShareButton(qr);
                if(nfc.canSend()){
                    Button nfcButton=navigationButton(content,tr("Share page via NFC"),
                        ()->{if(transfer!=null && !transfer.expired())nfc.shareLink(phoneLink(),this::showTransfer,"Back to phone link");else showTransfer();});
                    if(journal)compactShareButton(nfcButton);
                }
                if(!journal){
                String purpose=transferView.equals("backup")?tr("Download a complete backup, or select a backup file to restore. Restore requires a separate watch confirmation."):transferView.equals("opponents")?tr("Edit saved names in your phone browser."):transferView.equals("import")?tr("Select a Keep Score CSV in your phone browser."):transfer.includesNotes?tr("Use this link to edit results and personal match notes on your phone."):tr("Add or edit results, browse statistics or download CSV in your browser.");
                if(transfer.includesVitalCharts)paragraph(content,ui.pick("This link includes vitals and minute charts.","Dieser Link enthält Vitalwerte und Minuten-Charts.","Ce lien inclut les mesures et courbes.","Este enlace incluye datos vitales y gráficos."));
                else if(transfer.includesVitals)paragraph(content,ui.pick("This link includes vitals.","Dieser Link enthält Vitalwerte.","Ce lien inclut les mesures.","Este enlace incluye datos vitales."));
                paragraph(content,purpose+tr("\n\nExpires ")+java.time.Instant.ofEpochMilli(transfer.expiresAt).atZone(java.time.ZoneId.systemDefault()).format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))+tr(". Send edits on the phone, then receive them here."));
                }
            }else{
                paragraph(content,tr("End the current phone link to open this one."));
            }
            if(!journal)section(content,"On this watch");
            Button receive=navigationButton(content,transferBusy?tr("Receiving…"):tr("Receive changes"),this::receiveTransfer);receive.setEnabled(!transferBusy);
            Button end=secondaryButton(content,tr("End transfer"),()->{if(transferBusy)return;final TransferClient.Session ending=transfer;transfer=null;tasks.execute(()->{try{TransferClient.end(ending);}catch(Exception ignored){}});showTransfer();});
            if(journal){compactShareButton(receive);compactShareButton(end);compactShareText(content,ui.pick("Send edits on the phone, then receive them here.","Änderungen am Handy senden, dann hier empfangen.","Envoie les modifications sur le téléphone, puis reçois-les ici.","Envía los cambios en el teléfono y recíbelos aquí."));}
        }
        Button back=backButton(content,transferReturnLabel,transferReturn);if(journal)compactShareButton(back);
    }
    private void receiveTransfer(){
        if(transferBusy||transfer==null)return;final TransferClient.Session session=transfer;transferBusy=true;showTransfer();final Dialog waiting=panel;
        tasks.execute(()->{try{org.json.JSONObject payload=TransferClient.receive(session);onUi(()->{transferBusy=false;if(panel!=waiting)return;try{previewTransfer(payload,session);}catch(Exception error){message(tr("Cannot apply changes"),safe(error),this::showTransfer);}});}catch(Exception error){onUi(()->{transferBusy=false;if(panel==waiting)message(tr("Nothing received"),safe(error),this::showTransfer);});}});
    }
    private void previewTransfer(org.json.JSONObject payload,TransferClient.Session session)throws Exception{
        if(payload.has("restoreBackup")){previewBackupRestore(payload,session);return;}
        final String oldMyName=preferences.getString("my_name","");final boolean changeMyName=payload.optBoolean("changeMyName",false);final String nextMyName=changeMyName?payload.getString("myName").trim():oldMyName;
        if(changeMyName){if(!oldMyName.equals(payload.getString("baseMyName")))throw new IllegalArgumentException(tr("Your name changed. Start a fresh phone link."));if(!nextMyName.isEmpty())OpponentDirectory.validName(nextMyName);}
        final String before=book.encode(),names=opponents.encode();final MatchCsv.Plan plan=TransferClient.preview(payload,book,opponents,session);
        Map<String,String> previousResults=new HashMap<>();
        for(String id:plan.editedIds)previousResults.put(id,resultReview(book.result(id),opponents));
        Map<String,MatchNotes> previousNotes=new HashMap<>();
        for(String id:plan.noteEditedIds)previousNotes.put(id,book.notes(id));
        List<String> players=phonePlayerChanges(plan.directory,oldMyName,nextMyName);
        List<String> notices=phoneImportNotices(plan);
        showPhoneReview(plan,previousResults,previousNotes,players,notices,()->{
            if(!before.equals(book.encode())||!names.equals(opponents.encode())||!oldMyName.equals(preferences.getString("my_name",""))){message(tr("Data changed"),tr("Receive again to build a fresh preview."),this::showTransfer);return;}
            if(session.expired()){message(tr("Transfer expired"),tr("Start a new transfer. Nothing was changed."),this::showTransfer);return;}
            if(!preferences.edit().putString("match_book",plan.book.encode()).putString("opponent_book",plan.directory.encode()).putString("my_name",nextMyName).commit()){message(tr("Save failed"),tr("Nothing was confirmed. Keep the app open and retry."),this::showTransfer);return;}
            book=plan.book;opponents=plan.directory;counter.match(book.current());updateDisplay();transfer=null;
            tasks.execute(()->{try{TransferClient.end(session);}catch(Exception ignored){}});
            List<String> summary=new ArrayList<>();
            if(plan.added>0)summary.add(reviewCount("New results",plan.added));
            if(!plan.editedIds.isEmpty())summary.add(reviewCount("Edited results",plan.editedIds.size()));
            if(!plan.noteEditedIds.isEmpty())summary.add(reviewCount("Edited match notes",plan.noteEditedIds.size()));
            if(!players.isEmpty())summary.add(reviewCount("Player changes",players.size()));
            summary.addAll(notices);
            message(tr("Changes saved"),summary.isEmpty()?tr("No changes to apply."):String.join("\n",summary),transferReturn);
        });
    }

    private List<String> phonePlayerChanges(OpponentDirectory next,String oldName,String newName) {
        List<String> changes=new ArrayList<>();
        if(!oldName.equals(newName))
            changes.add(tr("Your name")+"\n"+(oldName.isEmpty()?tr("Me"):oldName)+" → "+(newName.isEmpty()?tr("Me"):newName));
        String match=book.current().id();
        if(!opponents.opponentId(match).equals(next.opponentId(match))) {
            String nextOpponent=next.nameFor(match);
            changes.add(tr(book.current().complete()?"Last completed match opponent change":"Current match opponent change")
                +"\n"+opponentName(match)+" → "+(nextOpponent.isEmpty()?tr("No name"):nextOpponent));
        }
        for(OpponentDirectory.Entry e:next.list(true)) {
            OpponentDirectory.Entry old=opponents.get(e.id);
            if(old==null)changes.add(tr("Add ")+e.name+(e.archived?tr(" (removed)"):""));
            else if(!old.name.equals(e.name)||old.archived!=e.archived)
                changes.add((old.name.equals(e.name)?e.name:old.name+" → "+e.name)
                    +(e.archived?tr(" (removed)"):old.archived?tr(" (restored)"):""));
        }
        return changes;
    }

    private List<String> phoneImportNotices(MatchCsv.Plan plan) {
        List<String> notices=new ArrayList<>();
        if(plan.duplicates>0)notices.add(plan.duplicates+tr(" duplicates skipped"));
        if(plan.conflicts>0)notices.add(plan.conflicts+tr(" conflicts skipped"));
        if(plan.renumbered>0)notices.add(plan.renumbered+tr(" local references adjusted"));
        return notices;
    }

    private void showPhoneReview(MatchCsv.Plan plan,Map<String,String> previousResults,Map<String,MatchNotes> previousNotes,
                                 List<String> players,List<String> notices,Runnable apply) {
        LinearLayout content=panel("Review phone changes",null,phoneSection());
        Runnable overview=()->showPhoneReview(plan,previousResults,previousNotes,players,notices,apply);
        reviewMatchGroup(content,"New results","Match result",plan.addedIds,plan,
            (page,id)->reviewText(page,resultReview(plan.book.result(id),plan.directory)),overview);
        reviewMatchGroup(content,"Edited results","Match result",plan.editedIds,plan,
            (page,id)->reviewValues(page,previousResults.get(id),resultReview(plan.book.result(id),plan.directory)),overview);
        reviewMatchGroup(content,"Edited match notes","Match notes",plan.noteEditedIds,plan,
            (page,id)->reviewNotes(page,previousNotes.get(id),plan.book.notes(id)),overview);
        if(!players.isEmpty())navigationButton(content,reviewCount("Player changes",players.size()),
            ()->reviewPage("Player changes",players.size(),0,(page,i,back)->reviewText(page,players.get(i)),overview));
        if(!notices.isEmpty()) {
            section(content,"Import details");
            for(String notice:notices)reviewText(content,notice);
            if(!plan.conflictIds.isEmpty())navigationButton(content,reviewCount("Conflicting results",plan.conflictIds.size()),
                ()->reviewPage("Conflicting results",plan.conflictIds.size(),0,
                    (page,i,back)->reviewText(page,plan.conflictIds.get(i)),overview));
        }
        if(plan.addedIds.isEmpty()&&plan.editedIds.isEmpty()&&plan.noteEditedIds.isEmpty()&&players.isEmpty())
            reviewText(content,tr("No changes to apply."));
        primaryButton(content,tr("Apply changes"),apply);
        backButton(content,"Cancel",this::showTransfer);
    }

    private String reviewCount(String label,int count) {return tr(label)+" · "+count;}

    private void reviewMatchGroup(LinearLayout content,String title,String detailTitle,List<String> ids,MatchCsv.Plan plan,
                                  BiConsumer<LinearLayout,String> fields,Runnable overview) {
        if(ids.isEmpty())return;
        navigationButton(content,reviewCount(title,ids.size()),()->reviewPage(title,ids.size(),0,(page,i,back)->{
            String id=ids.get(i);
            MatchResult match=plan.book.result(id);
            String opponent=plan.directory.nameFor(id);
            String label=tr("Match")+" "+match.number+" · "+LocalDate.parse(match.date).format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"))
                +"\n"+tr(match.format.name())+(opponent.isEmpty()?"":" · "+opponent);
            navigationButton(page,label,()->{
                LinearLayout detail=panel(detailTitle,null,phoneSection());
                reviewText(detail,label);
                fields.accept(detail,id);
                backButton(detail,"Back",back);
            });
        },overview));
    }

    private interface ReviewRow {void show(LinearLayout content,int index,Runnable back);}

    private void reviewPage(String title,int count,int page,ReviewRow row,Runnable overview) {
        LinearLayout content=panel(title,null,phoneSection());
        int pageSize=5, first=page*pageSize, end=Math.min(first+pageSize,count);
        int pages=(count+pageSize-1)/pageSize;
        if(pages>1)reviewText(content,ui.fill(tr("Page {0} of {1}"),page+1,pages));
        Runnable back=()->reviewPage(title,count,page,row,overview);
        for(int i=first;i<end;i++)row.show(content,i,back);
        if(page+1<pages)secondaryButton(content,tr("Next page"),()->reviewPage(title,count,page+1,row,overview));
        if(page>0)secondaryButton(content,tr("Previous page"),()->reviewPage(title,count,page-1,row,overview));
        backButton(content,"Back to review",overview);
    }

    private void reviewNotes(LinearLayout content,MatchNotes previous,MatchNotes next) {
        if(!previous.event.equals(next.event)) {
            section(content,"Event");
            reviewValues(content,previous.event,next.event);
        }
        if(!previous.text.equals(next.text)) {
            section(content,"Note");
            reviewValues(content,previous.text,next.text);
        }
    }

    private void reviewValues(LinearLayout content,String before,String after) {
        section(content,"Before import");
        reviewText(content,before.isEmpty()?tr("Empty"):before);
        section(content,"After import");
        reviewText(content,after.isEmpty()?tr("Empty"):after);
    }

    private void reviewText(LinearLayout content,String value) {
        TextView text=paragraph(content,value);
        text.setGravity(Gravity.START);
        text.setPadding(dp(10),dp(3),dp(10),dp(8));
    }
    private String resultReview(MatchResult result, OpponentDirectory names) {
        java.util.ArrayList<String> scores = new java.util.ArrayList<>();
        for (int i = 0; i < result.gameCount(); i++) scores.add(result.points(i, 0) + "–" + result.points(i, 1));
        String partner = names.roleName(result.id, 1), rival = names.roleName(result.id, 0), other = names.roleName(result.id, 2);
        String teams = tr("Me") + (partner.isEmpty() ? "" : " + " + partner) + " / " +
                (rival.isEmpty() ? tr("Opponent") : rival) + (other.isEmpty() ? "" : " + " + other);
        return result.date + " · " + teams + "\n" + android.text.TextUtils.join(", ", scores) +
                (result.retired() ? " · " + tr(result.retiredPlayer == 0 ? "Me retired" : "Opponent retired") : "");
    }
    private void showUpdates(){
        if(BuildConfig.PLAY_DISTRIBUTION){showPlayUpdates();return;}
        LinearLayout content = panel("App updates", null, downloading ? PanelTitle.CUSTOM : PanelTitle.STANDARD);
        updatePanel = true;
        if (downloading) {
            panelScroll.setVerticalScrollBarEnabled(false);
            TextView title=panelHeading(content,tr("App updates"),true);
            bindMenuPath(content,title,tr("App updates"));
        }
        updateBar = (ProgressBar) getLayoutInflater().inflate(R.layout.update_progress, content, false);
        content.addView(updateBar);
        updateSpinner = new ProgressBar(this, null, android.R.attr.progressBarStyleSmall);
        updateSpinner.setIndeterminateTintList(updateBar.getIndeterminateTintList());
        updateSpinner.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        content.addView(updateSpinner, new LinearLayout.LayoutParams(dp(24), dp(24)));
        updateText = paragraph(content, "");
        renderUpdateStatus();
        if (downloading) {
            backButton(content, "Back to Settings", this::showSettings);
            return;
        }
        paragraph(content, updateDetails());
        String checkLabel=tr(checking?"Checking…":"Check for updates");
        boolean allowed=getPackageManager().canRequestPackageInstalls();
        boolean offered=latest!=null&&latest.newerThan(BuildConfig.VERSION_CODE)&&latest.supports(Build.VERSION.SDK_INT);
        if(offered){
            secondaryButton(content,checkLabel,this::checkUpdates);
            if(allowed)primaryButton(content,tr("Download & update"),this::downloadUpdate);
            else primaryNavigationButton(content,tr("Allow app updates"),this::allowUpdates);
        }else{
            primaryButton(content,checkLabel,this::checkUpdates);
            if(!allowed)navigationButton(content,tr("Set up direct updates"),this::allowUpdates);
        }
        navigationButton(content,tr("Phone install help"),this::phoneHelp);backButton(content,"Back to Settings",this::showSettings);
    }
    private void checkUpdates(){
        if(BuildConfig.PLAY_DISTRIBUTION){showPlayUpdates();return;}
        if(checking||downloading)return;checking=true;setUpdateStatus("Checking release website…");
        preferences.edit().putLong("last_check",System.currentTimeMillis()).apply();
        tasks.execute(()->{
            try{
                UpdatePolicy release=updater.check();
                onUi(()->{
                    checking=false;latest=release;
                    counter.available(release.newerThan(BuildConfig.VERSION_CODE)&&release.supports(Build.VERSION.SDK_INT));
                    if (downloading) return;
                    setUpdateStatus(!release.supports(Build.VERSION.SDK_INT)?"New release needs a newer watch OS."
                        :release.newerThan(BuildConfig.VERSION_CODE)?"A new version is ready.":"You have the latest version.");
                    if(updatePanel)showUpdates();
                });
            }catch(Exception error){onUi(()->{checking=false;if(downloading)return;setUpdateStatus("Check failed: "+error.getMessage());if(updatePanel)showUpdates();});}
        });
    }
    private void downloadUpdate(){
        if(BuildConfig.PLAY_DISTRIBUTION){showPlayUpdates();return;}
        if(downloading||latest==null)return;
        if(!getPackageManager().canRequestPackageInstalls()){allowUpdates();return;}
        downloading=true;persistScore();setUpdateStatus("Downloading verified update…", 0);
        if (updatePanel) showUpdates();
        final UpdatePolicy release=latest;
        tasks.execute(()->{
            try{
                File apk = updater.download(release, new UpdateClient.Progress() {
                    @Override public void update(int percent) {
                        onUi(() -> setUpdateStatus("Downloading: " + percent + "%", percent));
                    }
                    @Override public void verifying() {
                        onUi(() -> setUpdateStatus("Verifying update…"));
                    }
                });
                onUi(()->setUpdateStatus("Verified. Requesting installation…"));
                preferences.edit().putString("install_status","Installation requested. Confirm on the watch if asked; then reopen the app.").commit();
                updater.install(apk);
                onUi(()->{downloading=false;setUpdateStatus("Installation requested. Reopen Keep Score after it finishes.");if(updatePanel)showUpdates();});
            }catch(Exception error){onUi(()->{downloading=false;setUpdateStatus("Update stopped: "+error.getMessage());if(updatePanel)showUpdates();});}
        });
    }
    private String safe(Exception error){String message=error.getMessage();return message==null?error.getClass().getSimpleName():ui.status(message);}
    private void onUi(Runnable work){runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())work.run();});}
    private void setUpdateStatus(String value) { setUpdateStatus(value, -1); }
    private void setUpdateStatus(String value, int percent) {
        updateStatus = value;
        updatePercent = percent;
        preferences.edit().putString("update_status", value).apply();
        renderUpdateStatus();
    }
    private void renderUpdateStatus() {
        if (!updatePanel || updateBar == null) return;
        updateText.setText(ui.status(updateStatus));
        boolean showBar = downloading && updatePercent >= 0;
        updateBar.setVisibility(showBar ? View.VISIBLE : View.GONE);
        updateSpinner.setVisibility(checking || downloading && !showBar ? View.VISIBLE : View.GONE);
        if (showBar) updateBar.setProgress(updatePercent);
    }
    private void allowUpdates(){
        if(BuildConfig.PLAY_DISTRIBUTION){showPlayUpdates();return;}
        try{
            Intent settings=new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName()));
            startActivity(settings);
        }catch(Exception absent){showPermissionHelp();}
    }
    private void showPermissionHelp(){
        if(BuildConfig.PLAY_DISTRIBUTION){showPlayUpdates();return;}
        LinearLayout help=panel("Direct updates");
        paragraph(help,tr("This watch hides the install permission screen. A paired phone's ADB tool may enable it once. No PC is needed.\n\nCommand:\nappops set at.andrew.squashtap REQUEST_INSTALL_PACKAGES allow\n\nIf this firmware cannot enable it, use the phone installer fallback."));
        primaryButton(help,tr("Copy command"),()->{
            ((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Update setup","appops set at.andrew.squashtap REQUEST_INSTALL_PACKAGES allow"));
        });navigationButton(help,tr("Phone install help"),this::phoneHelp);backButton(help,"Back to App updates",this::showUpdates);
    }
    private void phoneHelp(){
        if(BuildConfig.PLAY_DISTRIBUTION){showPlayUpdates();return;}
        LinearLayout help=panel("Update by phone");
        paragraph(help,tr("Open the Keep Score release page on your Android phone. Download the latest watch APK.\n\nIn Wear Installer 2, connect to this watch, choose Custom APK and install the download.\n\nUse the same Wi-Fi network or your phone's hotspot. Your score is kept when installing an update over the existing app.\n\nRelease address:\n")+BuildConfig.SITE_URL);
        backButton(help,"Back to App updates",this::showUpdates);
    }
    private void showPlayUpdates(){
        LinearLayout content=panel("App updates");updatePanel=true;
        updateText=paragraph(content,tr("Installed: v")+BuildConfig.VERSION_NAME+tr("\n\nUpdates are managed by Google Play. Open Keep Score in the Play Store on your watch to check for an update."));
        primaryButton(content,tr("Open Google Play"),this::openPlayStore);
        backButton(content,"Back to Settings",this::showSettings);
    }
    private void openPlayStore(){
        Intent store=new Intent(Intent.ACTION_VIEW,Uri.parse("market://details?id="+getPackageName())).setPackage("com.android.vending");
        try{startActivity(store);}catch(android.content.ActivityNotFoundException missing){
            message(tr("Google Play unavailable"),tr("Open the Play Store on your watch and search for Keep Score. Your match and saved results are kept."),this::showPlayUpdates);
        }
    }
    private void showDiagnostics(){
        LinearLayout details=panel("Diagnostics");
        String text=diagnosticText();
        paragraph(details,text);primaryNavigationButton(details,tr("Send to phone"),this::showDiagnosticTransfer);
        secondaryButton(details,tr("Copy details"),()->((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Keep Score diagnostics",text)));
        backButton(details,"Back to Settings",this::showSettings);
    }
    private String diagnosticText(){
        String trace=AppDiagnostics.recentTrace(preferences.getString("lifecycle_trace",""));
        String crash=preferences.getString("last_crash",tr("No recorded Java crash"));
        android.os.PowerManager power=getSystemService(android.os.PowerManager.class);
        String text="Keep Score v"+BuildConfig.VERSION_NAME+" ("+BuildConfig.VERSION_CODE+")\n"+java.time.LocalDateTime.now()+"\nAndroid API "+Build.VERSION.SDK_INT
            +tr("\nDevice: ")+Build.MANUFACTURER+" "+Build.MODEL+tr("\nDirect install allowed: ")+getPackageManager().canRequestPackageInstalls()
            +tr("\nNotifications enabled: ")+getSystemService(android.app.NotificationManager.class).areNotificationsEnabled()
            +tr("\nAmbient support: ")+(ambientObserver!=null)+tr("; resumed: ")+resumed+tr("; panel open: ")+(panel!=null)
            +tr("\nPage: ")+panelPage+tr("; scoreboard flag: ")+((getWindow().getAttributes().flags&WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)!=0)+tr("; screen interactive: ")+power.isInteractive()
            +tr("\nPower saver: ")+power.isPowerSaveMode()+tr("; device idle: ")+power.isDeviceIdleMode()+tr("; battery exempt: ")+power.isIgnoringBatteryOptimizations(getPackageName())
            +tr("\nBattery (whole watch): ")+BatterySnapshot.describe(this)+tr("; session active: ")+sessionOngoing()
            +tr("\nScore: ")+book.current().game().blue()+"–"+book.current().game().red()+tr("; sets ")+book.current().gamesWon(0)+"–"+book.current().gamesWon(1)
            +tr("\nBest of ")+book.current().bestOf()+tr("; saved results ")+book.count()
            +tr("\nPaused / waiting to resume: ")+needsResume()+tr("; ambient: ")+ambient+tr("; keep awake setting: ")+preferences.getBoolean("match_keep_awake_v3",true)
            +"\n\n"+ui.status(updateStatus)+"\n\n"+updateDetails()+"\n\n"+tr(preferences.getString("diagnostic",""))
            +tr("\n\nLast crash:\n")+crash+tr("\n\nProcess exit reasons:\n")+AppDiagnostics.recentExits(this,false)+tr("\n\nLifecycle trace:\n")+trace;
        return text;
    }
    private String diagnosticQrState() {
        android.os.PowerManager power = getSystemService(android.os.PowerManager.class);
        android.os.BatteryManager battery = getSystemService(android.os.BatteryManager.class);
        int level = battery == null ? -1 : battery.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY);
        if (level < 0 || level > 100) level = -1;
        // Fragment schema 1. The phone expands these flags into the watch language.
        String bits = DiagnosticTransfer.flags(getPackageManager().canRequestPackageInstalls(),
            getSystemService(android.app.NotificationManager.class).areNotificationsEnabled(),
            ambientObserver != null, resumed, panel != null,
            (getWindow().getAttributes().flags & WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0,
            power.isInteractive(), power.isPowerSaveMode(), power.isDeviceIdleMode(),
            power.isIgnoringBatteryOptimizations(getPackageName()), sessionOngoing(), needsResume(),
            ambient, preferences.getBoolean("match_keep_awake_v3", true), battery != null && battery.isCharging());
        MatchState match = book.current();
        return "1." + ui.code + "." + bits + "." + level + "." + match.game().blue() + "." + match.game().red()
            + "." + match.gamesWon(0) + "." + match.gamesWon(1) + "." + match.bestOf() + "." + book.count();
    }

    private void showDiagnosticTransfer(){
        try {
            String device = DiagnosticTransfer.excerpt(Build.MANUFACTURER + " " + Build.MODEL, 32);
            String header = "Keep Score v" + BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")\n"
                + java.time.LocalDateTime.now().withNano(0) + "\n" + device + " · API " + Build.VERSION.SDK_INT;
            String trace = AppDiagnostics.recentTrace(preferences.getString("lifecycle_trace", ""));
            String crash = preferences.getString("last_crash", "");
            if (!crash.isEmpty()) {
                // The saved first two lines identify the time, thread and exception.
                String[] lines = crash.split("\n", 3);
                crash = tr("Last crash:") + " " + DiagnosticTransfer.excerpt(lines[0], 48);
                if (lines.length > 1) crash += " " + DiagnosticTransfer.excerpt(lines[1], 64);
            }
            String exit = AppDiagnostics.recentExits(this, true);
            if (!exit.isEmpty()) exit = tr("Process exit reasons:") + " " + exit;
            String note = DiagnosticTransfer.excerpt(tr(preferences.getString("diagnostic", "")), 100);
            String link = DiagnosticTransfer.watchLink(BuildConfig.SITE_URL, header, diagnosticQrState(), trace, crash, note, exit);
            showQr(link, tr("Scan with phone"), this::showDiagnostics);
        }
        catch(Exception error){message(tr("Diagnostic transfer"),safe(error),this::showDiagnostics);}
    }
    private void showQr(String link,String title,Runnable back){
        showQr(link,title,back,"Back to Diagnostics");
    }
    void showQr(String link,String title,Runnable back,String backLabel){
        showQr(link,title,back,backLabel,true);
    }
    void showQr(String link,String title,Runnable back,String backLabel,boolean phoneNfc){
        try{
            java.util.Map<com.google.zxing.EncodeHintType,Object> hints=new java.util.EnumMap<>(com.google.zxing.EncodeHintType.class);
            hints.put(com.google.zxing.EncodeHintType.ERROR_CORRECTION,com.google.zxing.qrcode.decoder.ErrorCorrectionLevel.L);
            hints.put(com.google.zxing.EncodeHintType.MARGIN,4);hints.put(com.google.zxing.EncodeHintType.CHARACTER_SET,"UTF-8");
            boolean diagnostic = "Back to Diagnostics".equals(backLabel);
            android.util.DisplayMetrics screen=getResources().getDisplayMetrics();
            boolean round=getResources().getConfiguration().isScreenRound();
            float fraction = diagnostic ? (round ? .69f : .78f) : .64f;
            int size = Math.round(Math.min(screen.widthPixels, screen.heightPixels) * fraction);
            // Grow the diagnostic symbol to its frame with a sharp four-module quiet zone.
            int requested = diagnostic ? 0 : size;
            com.google.zxing.common.BitMatrix matrix=new com.google.zxing.qrcode.QRCodeWriter().encode(link,com.google.zxing.BarcodeFormat.QR_CODE,requested,requested,hints);
            int width=matrix.getWidth(),height=matrix.getHeight();
            android.graphics.Bitmap bitmap=android.graphics.Bitmap.createBitmap(width,height,android.graphics.Bitmap.Config.RGB_565);
            int[] row=new int[width];
            for(int y=0;y<height;y++){
                for(int x=0;x<width;x++)row[x]=matrix.get(x,y)?Color.BLACK:Color.WHITE;
                bitmap.setPixels(row,0,width,0,y,width,1);
            }
            if (diagnostic) bitmap = android.graphics.Bitmap.createScaledBitmap(bitmap, size, size, false);
            bitmap.setDensity(android.graphics.Bitmap.DENSITY_NONE);
            LinearLayout page=panel(title,null,PanelTitle.CUSTOM);
            panelPage=backLabel.equals("Back to Diagnostics")?"Diagnostic QR":backLabel.equals("Back to Live scoreboard")?"Audience QR":"Phone QR";
            ImageView qr=new ImageView(this);
            BitmapDrawable code=new BitmapDrawable(getResources(),bitmap);
            code.setFilterBitmap(false);
            qr.setImageDrawable(code);
            qr.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            qr.setContentDescription(tr(title));
            int titleWidth=screen.widthPixels-panelScroll.getPaddingLeft()-panelScroll.getPaddingRight();
            if(round)titleWidth=Math.min(titleWidth,Math.round(screen.widthPixels*.62f));
            TextView heading=panelHeading(page,tr(title),true);
            heading.setLayoutParams(new LinearLayout.LayoutParams(titleWidth,ViewGroup.LayoutParams.WRAP_CONTENT));
            heading.measure(View.MeasureSpec.makeMeasureSpec(titleWidth,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
            int centerY=screen.heightPixels/2;
            int bottomLimit=screen.heightPixels;
            if(round){
                double radius=Math.min(screen.widthPixels,screen.heightPixels)/2.0;
                double halfCode=size/2.0;
                bottomLimit=centerY+(int)Math.sqrt(radius*radius-halfCode*halfCode)-dp(2);
            }
            int top=panelScroll.getPaddingTop();
            boolean titleFits=top+heading.getMeasuredHeight()+size<=bottomLimit;
            // Keep all four corners scannable when a large title needs a second line.
            int used=top+(titleFits?heading.getMeasuredHeight():0);
            LinearLayout.LayoutParams frame=new LinearLayout.LayoutParams(size,size);
            frame.topMargin=Math.max(0,centerY-size/2-used);
            frame.bottomMargin=dp(4);
            page.addView(qr,titleFits?1:0,frame);
            if(phoneNfc&&nfc.canSend())navigationButton(page,tr("Share page via NFC"),
                ()->nfc.shareLink(link,()->showQr(link,title,back,backLabel,phoneNfc),"Back to QR"));
            backButton(page,backLabel,back);
            final Window qrWindow=panel.getWindow();
            if(resumed)qrWindow.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            qr.postDelayed(()->qrWindow.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON),60000L);
        }catch(Exception error){message("QR unavailable",safe(error),back);}
    }
    void keepNfcScreenAwake(boolean awake) {
        if (panel == null) return;
        if (awake && resumed) panel.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else panel.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }
    private LinearLayout panel(String title){
        return panel(title,null);
    }
    private LinearLayout panel(String title,String scrollKey){return panel(title,scrollKey,PanelTitle.STANDARD);}
    private LinearLayout panel(String title,String scrollKey,PanelTitle titleKind){return panel(title,scrollKey,titleKind,null);}
    private LinearLayout panel(String title,String scrollKey,MenuSection section){return panel(title,scrollKey,PanelTitle.STANDARD,section);}
    private LinearLayout panel(String title,String scrollKey,PanelTitle titleKind,MenuSection section){
        String route=scrollKey==null?"title:"+title:scrollKey;
        if(route.startsWith("results:"))route="results";
        if(route.startsWith("player-results:"))route="player-results";
        if(route.startsWith("current-match:"))route="current-match";
        String pathTitle=title.equals("Menu")?MatchFormat.name(selectedSport):route.startsWith("result:")?"Match result":title;
        if(route.startsWith("set-points:"))pathTitle="Losing score";
        if(route.startsWith("phone-transfer:"))pathTitle=phoneTitle();
        boolean homeRoute=false;
        for(MenuLocation step=location;step!=null;step=step.parent)if(step.key.equals("home")){homeRoute=true;break;}
        MenuLocation next=MenuLocation.open(panel==null||route.equals("home")||route.equals("sports")&&!homeRoute?null:location,route,pathTitle,section);
        closePanel();
        location=next;
        panel=new Dialog(this,R.style.WatchPanel){
            @Override public boolean dispatchTouchEvent(android.view.MotionEvent event){
                if(event.getActionMasked()==android.view.MotionEvent.ACTION_DOWN)reviewInteraction();
                return super.dispatchTouchEvent(event);
            }
            @Override public boolean dispatchGenericMotionEvent(android.view.MotionEvent event){
                if(event.getActionMasked()==android.view.MotionEvent.ACTION_SCROLL)reviewInteraction();
                return super.dispatchGenericMotionEvent(event);
            }
            @Override public boolean dispatchKeyEvent(KeyEvent event){
                if(event.getAction()==KeyEvent.ACTION_DOWN)reviewInteraction();
                return super.dispatchKeyEvent(event);
            }
        };panel.requestWindowFeature(Window.FEATURE_NO_TITLE);
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(MENU_SURFACE);scroll.setClipToPadding(false);
        android.util.DisplayMetrics metrics=getResources().getDisplayMetrics();boolean round=getResources().getConfiguration().isScreenRound();
        int horizontal=round?Math.round(metrics.widthPixels*.095f):dp(12),top=round?Math.round(metrics.heightPixels*.105f):dp(14);
        if(round&&route.equals("home"))top=0;
        scroll.setPadding(horizontal,top,horizontal,round?Math.round(metrics.heightPixels*.14f):dp(18));
        LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);content.setGravity(Gravity.CENTER_HORIZONTAL);
        scroll.addView(content,new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT));
        boolean customTitle=titleKind==PanelTitle.CUSTOM;
        if(!customTitle){
            boolean compactPhone=route.equals("phone-vitals-choice")||route.equals("phone-transfer:journal")||route.equals("live")||route.equals("audience-chart-choice");
            String heading=titleKind==PanelTitle.PLAYER_NAME?title:tr(title);
            if(compactPhone){
                LinearLayout header=new LinearLayout(this);header.setOrientation(LinearLayout.VERTICAL);header.setGravity(Gravity.CENTER_HORIZONTAL);
                content.addView(header,new LinearLayout.LayoutParams(-1,-2));
                TextView titleView=panelHeading(header,heading,true);
                if(round)titleView.setLayoutParams(new LinearLayout.LayoutParams(Math.round(metrics.widthPixels*.66f),-2));
                bindMenuPath(header,header,heading);
            }else locationHeader(content,sharedArea?null:selectedSport,heading,route.equals("results")&&round);
        }
        content.setAccessibilityPaneTitle(titleKind==PanelTitle.PLAYER_NAME?title:tr(title));
        panelShortcut=!customTitle&&(titleKind==PanelTitle.PLAYER_NAME||!title.equals("Menu")&&!title.equals("Choose sport")&&!title.endsWith("?"))&&book.current().format().sport.equals(selectedSport)&&(sessionOngoing()||needsResume());
        // When a match finishes, start the idle menu at its primary action.
        final String positionKey = scrollKey != null && (route.equals("sports") || route.startsWith("sport-menu:"))
                ? scrollKey + (sportLocked() ? ":playing" : unsavedFinish() ? ":pending-save" : ":idle") : scrollKey;
        panelScroll=scroll;panelScrollKey=positionKey;
        panelPage=title;panel.setContentView(swipeContainer(scroll,panel));panel.show();
        panel.getWindow().setBackgroundDrawable(new ColorDrawable(MENU_SURFACE));
        panel.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT);
        trackPanelDismiss();
        bindBack(this::closePanel);
        if(positionKey!=null){final int position=scrollPositions.containsKey(positionKey)?scrollPositions.get(positionKey):0;scroll.post(()->scroll.scrollTo(0,position));}
        updateDisplay();
        return content;
    }
    private TextView panelHeading(LinearLayout content,String title,boolean compact){
        TextView heading=paragraph(content,title);
        heading.setTextSize(compact?14:18);
        heading.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        heading.setTextColor(location.section.accent);
        heading.setPadding(0,dp(compact?0:3),0,dp(6));
        heading.setAccessibilityHeading(true);
        return heading;
    }
    private LinearLayout homeHeader(LinearLayout content,String greeting){
        LinearLayout header=new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setGravity(Gravity.CENTER_HORIZONTAL);
        content.addView(header,new LinearLayout.LayoutParams(-1,-2));

        LinearLayout brand=new LinearLayout(this);
        brand.setGravity(Gravity.CENTER);
        header.addView(brand,new LinearLayout.LayoutParams(-1,-2));

        int logoSize=dp(16);
        ImageView logo=new ImageView(this);
        logo.setImageResource(R.drawable.ic_launcher);
        logo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        brand.addView(logo,new LinearLayout.LayoutParams(logoSize,logoSize));

        TextView name=new TextView(this);
        name.setText(R.string.app_name);
        name.setTextSize(12);
        name.setTextColor(Color.WHITE);
        name.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        name.setPadding(dp(3),0,0,0);
        brand.addView(name,new LinearLayout.LayoutParams(-2,-2));

        TextView hello=panelHeading(header,greeting,true);
        hello.setTextSize(16);
        hello.setPadding(0,0,0,0);
        hello.setIncludeFontPadding(false);
        hello.setMaxLines(1);
        hello.setEllipsize(android.text.TextUtils.TruncateAt.END);
        if(roundMenu()){
            float labelWidth=name.getPaint().measureText(name.getText().toString());
            float width=logoSize+name.getPaddingLeft()+labelWidth;
            if(width>menuWidth()){
                brand.setOrientation(LinearLayout.VERTICAL);
                name.setPadding(0,0,0,0);
                width=Math.min(labelWidth,menuWidth());
            }
            brand.setPadding(0,roundInsetForWidth(width)+dp(1),0,0);
            brand.measure(View.MeasureSpec.makeMeasureSpec(menuWidth(),View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
            hello.setLayoutParams(new LinearLayout.LayoutParams(
                Math.min(menuWidth(),roundWidthAt(brand.getMeasuredHeight())),ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        return header;
    }
    private void locationHeader(LinearLayout content,String sport,String title,boolean compact){
        LinearLayout header=new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);header.setGravity(Gravity.CENTER);
        header.setMinimumHeight(dp(48));
        content.addView(header,new LinearLayout.LayoutParams(-1,-2));
        sportBadge(header,sport);
        panelHeading(header,title,compact);
        bindMenuPath(header,header,title);
    }
    private void bindMenuPath(LinearLayout content,View heading,String title){
        String path=location.path(this::tr);
        TextView trail=paragraph(content,path);
        trail.setTextSize(12);trail.setVisibility(View.GONE);
        heading.setFocusable(true);
        heading.setContentDescription(title+". "+tr("Show menu path"));
        heading.setOnClickListener(v->{
            boolean reveal=trail.getVisibility()!=View.VISIBLE;
            trail.setVisibility(reveal?View.VISIBLE:View.GONE);
            heading.setContentDescription(title+". "+(reveal?path+". "+tr("Hide menu path"):tr("Show menu path")));
            if(reveal)heading.announceForAccessibility(path);
        });
    }
    private void trackPanelDismiss(){
        final Dialog shown=panel;
        Runnable releaseBack=registerPanelBack(shown);
        panel.setOnDismissListener(d->{releaseBack.run();if(panel==shown){if(nfc!=null)nfc.clear();rememberPanelScroll();resetUpdatePanel();panel=null;panelScroll=null;panelScrollKey=null;panelPage="Scoreboard";updateDisplay();}});
    }
    private Runnable registerPanelBack(Dialog shown){
        if(Build.VERSION.SDK_INT<33)return ()->{};
        android.window.OnBackInvokedCallback back=()->{if(panel==shown && shown.isShowing())shown.cancel();};
        android.window.OnBackInvokedDispatcher dialogBack=shown.getOnBackInvokedDispatcher();
        android.window.OnBackInvokedDispatcher activityBack=getOnBackInvokedDispatcher();
        dialogBack.registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,back);
        activityBack.registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,back);
        return ()->{dialogBack.unregisterOnBackInvokedCallback(back);activityBack.unregisterOnBackInvokedCallback(back);};
    }
    private View swipeContainer(View child,Dialog shown){
        SwipeDismissFrameLayout frame=new SwipeDismissFrameLayout(this);frame.setSwipeable(true);frame.addView(child,new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT));
        frame.addCallback(new SwipeDismissFrameLayout.Callback(){@Override public void onDismissed(SwipeDismissFrameLayout layout){if(panel==shown)shown.cancel();}});return frame;
    }
    private void bindBack(Runnable action){
        final Dialog shown=panel;
        shown.setOnCancelListener(d->{if(!isFinishing()&&!isDestroyed()&&panel==shown)action.run();});
        shown.setOnKeyListener((d,key,event)->{if(key!=KeyEvent.KEYCODE_BACK)return false;if(event.getAction()==KeyEvent.ACTION_UP&&!event.isCanceled())shown.cancel();return true;});
    }
    @Override public void onBackPressed(){if(panel!=null)panel.cancel();else super.onBackPressed();}
    private void rememberPanelScroll(){
        if(panelScrollKey==null||panelScroll==null)return;
        scrollPositions.put(panelScrollKey,panelScroll.getScrollY());
        if(scrollPositions.size()>64)scrollPositions.remove(scrollPositions.keySet().iterator().next());
    }
    TextView paragraph(LinearLayout content,String text){
        TextView view=new TextView(this);view.setText(text);view.setTextColor(0xffd7e2f0);view.setTextSize(13);
        view.setGravity(Gravity.CENTER);view.setPadding(0,dp(5),0,dp(9));
        content.addView(view,new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT));return view;
    }
    void section(LinearLayout content,String key){
        String title=tr(key);
        TextView label=paragraph(content,title);
        label.setTextSize(12);
        label.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        label.setTextColor(location.section.accent);
        label.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        label.setPadding(dp(10),dp(9),dp(10),dp(4));
        label.setContentDescription(title);
        label.setAccessibilityHeading(true);
    }
    EditText menuInput(LinearLayout content,String hint,String label,int type){
        EditText field=new EditText(this);
        field.setSingleLine(true);
        field.setInputType(type);
        field.setTextSize(15);
        field.setTextColor(Color.WHITE);
        field.setHintTextColor(0xffa7b6c9);
        field.setHint(hint);
        field.setContentDescription(label);
        field.setMinHeight(dp(48));
        field.setPadding(dp(10),dp(6),dp(10),dp(6));
        GradientDrawable shape=new GradientDrawable();
        shape.setColor(MENU_CARD_SURFACE);
        shape.setCornerRadius(dp(ROW_RADIUS_DP));
        shape.setStroke(dp(1),new ColorStateList(new int[][]{{android.R.attr.state_focused},{}},new int[]{0xffcccccc,MENU_CONTROL_BORDER}));
        field.setBackground(shape);
        LinearLayout.LayoutParams position=new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        position.bottomMargin=dp(ROW_GAP_DP);
        content.addView(field,position);
        return field;
    }
    private void sportBadge(LinearLayout content,String sport){
        TextView badge=paragraph(content,sport==null?getString(R.string.app_name):tr(MatchFormat.name(sport)));badge.setTextSize(12);badge.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);badge.setTextColor(sport==null?0xffd3d3d3:SportIcons.accent(sport));badge.setPadding(dp(10),dp(4),dp(10),dp(4));
        GradientDrawable shape=new GradientDrawable();shape.setCornerRadius(dp(12));shape.setColor(sport==null?MENU_CARD_SURFACE:(SportIcons.accent(sport)&0x00ffffff)|0x18000000);badge.setBackground(shape);
        if(sport!=null){SportIcons icon=new SportIcons(sport,dp(18));icon.setBounds(0,0,dp(18),dp(18));badge.setCompoundDrawables(icon,null,null,null);badge.setCompoundDrawablePadding(dp(5));}
        badge.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,ViewGroup.LayoutParams.WRAP_CONTENT));badge.setContentDescription(sport==null?tr("Keep Score, shared across all sports"):tr("Current sport: ")+tr(MatchFormat.name(sport)));
    }
    private void sportButton(Button button,String sport){
        int accent=SportIcons.accent(sport);GradientDrawable shape=new GradientDrawable();shape.setCornerRadius(dp(ROW_RADIUS_DP));shape.setColor((accent&0x00ffffff)|0x18000000);shape.setStroke(dp(1),(accent&0x00ffffff)|0x66000000);
        ColorStateList ink=MenuSection.text(accent,0xff687589);
        Drawable arrow=button.getCompoundDrawablesRelative()[2];
        arrow.setTintList(ink);
        Drawable icon=new SportIcons(sport,dp(22));
        icon.setBounds(0,0,dp(22),dp(22));
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40ffffff),shape,null));
        button.setTextColor(ink);
        button.setCompoundDrawablesRelative(icon,null,arrow,null);
        button.setCompoundDrawablePadding(dp(8));
    }
    Button choiceButton(LinearLayout content,String text,boolean selected,Runnable action){
        return markChoice(styledButton(content,text,action,ButtonKind.CHOICE),selected);
    }
    private Button markChoice(Button option,boolean selected){
        CharSequence label=option.getContentDescription()==null?option.getText():option.getContentDescription();
        option.setSelected(selected);
        option.setContentDescription(label+(selected?tr(", selected"):tr(", select")));
        if(selected)option.setText(new android.text.SpannableStringBuilder("✓ ").append(option.getText()));
        return option;
    }
    private Button playerChoice(LinearLayout page,String name,boolean selected,Runnable action){
        return withPersonIcon(choiceButton(page,name,selected,action),MENU_CONTROL_TEXT);
    }
    private Button savedPlayerChoice(LinearLayout page,String name,boolean selected,Runnable action){
        return markChoice(styledButton(page,name,action,ButtonKind.PLAYER_CHOICE),selected);
    }
    Button primaryButton(LinearLayout content,String text,Runnable action){return styledButton(content,text,action,ButtonKind.PRIMARY);}
    Button primaryNavigationButton(LinearLayout content,String text,Runnable action){return styledButton(content,text,action,ButtonKind.PRIMARY_LINK);}
    Button secondaryButton(LinearLayout content,String text,Runnable action){return styledButton(content,text,action,ButtonKind.SECONDARY);}
    private Button homeTile(LinearLayout content,MenuSection section,String text,Runnable action){
        return styledButton(content,text,action,ButtonKind.TILE,section);
    }
    Button navigationButton(LinearLayout content,String text,Runnable action){return styledButton(content,text,action,ButtonKind.NAVIGATION);}
    private Button personButton(LinearLayout content,String text,Runnable action){return withPersonIcon(navigationButton(content,text,action),MENU_CONTROL_TEXT);}
    private Button withPersonIcon(Button button,ColorStateList ink){
        Drawable icon=getDrawable(R.drawable.ic_person).mutate();
        icon.setTintList(ink);
        icon.setBounds(0,0,dp(18),dp(18));
        button.setCompoundDrawablesRelative(icon,null,button.getCompoundDrawablesRelative()[2],null);
        return button;
    }
    Button deleteButton(LinearLayout content,String text,Runnable action){return styledButton(content,text,action,ButtonKind.DELETE);}
    Button backButton(LinearLayout content,String text,Runnable action){
        if(panelShortcut){panelShortcut=false;styledButton(content,tr("Scoreboard"),this::closePanel,ButtonKind.BACK);}
        MenuLocation here=location;
        Runnable back=()->{location=here==null?null:here.parent;action.run();};
        bindBack(back);return styledButton(content,tr(text),back,ButtonKind.BACK);
    }
    private Button styledButton(LinearLayout content,String text,Runnable action,ButtonKind kind){
        return styledButton(content,text,action,kind,null);
    }
    private Button styledButton(LinearLayout content,String text,Runnable action,ButtonKind kind,MenuSection tileSection){
        boolean back=kind==ButtonKind.BACK;
        boolean primary=kind==ButtonKind.PRIMARY||kind==ButtonKind.PRIMARY_LINK;
        boolean danger=kind==ButtonKind.DELETE;
        boolean tool=kind==ButtonKind.RESULT_TOOL;
        boolean player=kind==ButtonKind.PLAYER_LINK||kind==ButtonKind.PLAYER_CHOICE;
        boolean choice=kind==ButtonKind.CHOICE||kind==ButtonKind.PLAYER_CHOICE;
        boolean submenu=kind==ButtonKind.NAVIGATION||kind==ButtonKind.PRIMARY_LINK||kind==ButtonKind.PLAYER_LINK||tool;
        boolean prominent=primary||danger||kind==ButtonKind.TILE;
        ColorStateList fill=back?BACK_FILL:SECONDARY_FILL;
        if(tileSection!=null)fill=tileSection.fill;
        else if(primary)fill=PRIMARY_FILL;
        else if(danger)fill=DANGER_FILL;
        ColorStateList ink=primary?PRIMARY_TEXT:prominent?FILLED_TEXT:MENU_CONTROL_TEXT;
        Button button=new Button(this);
        button.setText(text);
        button.setTextSize(player?15:14);
        button.setAllCaps(false);
        button.setSingleLine(false);
        button.setMinHeight(dp(48));
        button.setMinimumHeight(dp(48));
        button.setPadding(dp(10),dp(6),dp(10),dp(6));
        button.setBackgroundTintList(null);
        GradientDrawable shape=new GradientDrawable();
        shape.setCornerRadius(dp(ROW_RADIUS_DP));
        shape.setColor(fill);
        if(back)shape.setStroke(dp(1),MENU_CONTROL_BORDER);
        if(player){
            int[][] states={{android.R.attr.state_selected},{}};
            MenuSection section=location.section;
            shape.setColor(new ColorStateList(states,new int[]{section.selectedPlayerRow,section.playerRow}));
            shape.setStroke(dp(1),new ColorStateList(states,new int[]{section.accent,Color.TRANSPARENT}));
            button.setTypeface(android.graphics.Typeface.create("sans-serif-medium",android.graphics.Typeface.NORMAL));
        }else if(tool||choice){
            int[][] states={{android.R.attr.state_selected},{}};
            shape.setColor(new ColorStateList(states,new int[]{0xff393939,tool?MENU_CARD_SURFACE:fill.getDefaultColor()}));
            shape.setStroke(dp(1),new ColorStateList(states,new int[]{0xffbdbdbd,tool?MENU_CONTROL_BORDER:Color.TRANSPARENT}));
            if(tool)button.setPadding(dp(6),dp(4),dp(6),dp(4));
        }
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40ffffff),shape,null));
        if(prominent){
            button.setBackgroundTintList(fill);
            button.setBackgroundTintMode(android.graphics.PorterDuff.Mode.SRC_IN);
        }
        button.setTextColor(ink);
        if(submenu||choice){
            button.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            if(submenu){
                Drawable arrow=getDrawable(R.drawable.ic_navigation_arrow).mutate();
                arrow.setTintList(ink);
                int size=dp(tool?12:16);
                arrow.setBounds(0,0,size,size);
                button.setCompoundDrawablesRelative(null,null,arrow,null);
            }
            button.setCompoundDrawablePadding(dp(tool?3:6));
        }
        if(player)withPersonIcon(button,MenuSection.text(location.section.accent,0xff898989));
        button.setOnClickListener(v->{reviewInteraction();action.run();});
        LinearLayout.LayoutParams position=new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        position.topMargin=back?dp(3):0;
        position.bottomMargin=dp(ROW_GAP_DP);
        content.addView(button,position);
        return button;
    }
    private String resultOutcome(MatchResult result){
        return result.winner()==0?ui.pick("Won","Gewonnen","Victoire","Victoria"):ui.pick("Lost","Verloren","Défaite","Derrota");
    }
    private LinearLayout resultSurface(LinearLayout content,MatchResult result,boolean interactive){
        boolean won=result.winner()==0;
        LinearLayout card=new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        int inset=dp(interactive?8:10);
        card.setPadding(inset,inset,inset,inset);
        GradientDrawable shape=new GradientDrawable();
        shape.setCornerRadius(dp(16));
        shape.setColor(won?0xff103b68:0xff551c30);
        shape.setStroke(dp(2),won?0xff2489f5:0xfff34b65);
        card.setBackground(interactive?new RippleDrawable(ColorStateList.valueOf(0x40ffffff),shape,null):shape);
        LinearLayout.LayoutParams position=new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        position.bottomMargin=dp(interactive?6:12);
        content.addView(card,position);
        return card;
    }
    private void historyCard(LinearLayout content,MatchResult result,int page){
        historyCard(content,result,false,()->showResult(result.id,page));
    }
    private void historyCard(LinearLayout content,MatchResult result,boolean showSport,Runnable open){
        LinearLayout card=resultSurface(content,result,true);
        String tally=result.gamesWon(0)+"–"+result.gamesWon(1);
        String outcome=resultOutcome(result);
        SpannableString standing=new SpannableString(tally+"  "+outcome);
        standing.setSpan(new StyleSpan(android.graphics.Typeface.BOLD),0,tally.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        standing.setSpan(new RelativeSizeSpan(.75f),tally.length()+2,standing.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        String players=result.format.doubles?teamName(result.id,0)+tr(" vs ")+teamName(result.id,1):tr("vs ")+opponentName(result.id);
        String reference=ui.date(ResultFilter.date(result));
        if(showSport)reference=tr(result.format.name())+" · "+reference;
        if(result.startedAt>0)reference+=" · "+result.heading();
        if(result.retired())reference+=" · "+tr("Retirement");
        TextView score=paragraph(card,"");
        score.setText(standing);
        score.setPadding(0,0,0,dp(1));score.setTextSize(16);score.setTextColor(Color.WHITE);
        TextView names=paragraph(card,players);
        names.setPadding(0,0,0,dp(2));
        TextView date=paragraph(card,reference);
        date.setPadding(0,0,0,0);date.setTextSize(12);
        String event=book.notes(result.id).event;
        if(!event.isEmpty()){
            TextView tag=paragraph(card,event);
            tag.setPadding(0,dp(3),0,0);tag.setTextSize(12);
            tag.setMaxLines(2);
            tag.setEllipsize(android.text.TextUtils.TruncateAt.END);
        }
        for(int i=0;i<card.getChildCount();i++)card.getChildAt(i).setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        String decision=result.retired()?ui.scoreTerms(result.outcomeText()):outcome;
        card.setContentDescription((showSport?tr(result.format.name())+". ":"")+ui.scoreTerms(result.title())+". "+tally+". "+decision+". "+players+(event.isEmpty()?"":". "+event)+tr(". Open match result."));
        card.setFocusable(true);
        card.setOnClickListener(v->{reviewInteraction();open.run();});
    }
    private void resultDetailCard(LinearLayout content,MatchResult result){
        LinearLayout card=resultSurface(content,result,false);
        paragraph(card,tr(result.format.name())+" · "+tr(result.format.mode())+"\n"+(result.format.doubles?teamName(result.id,0)+tr(" vs ")+teamName(result.id,1):tr("vs ")+opponentName(result.id)));
        TextView score=paragraph(card,result.format.doubles?tr("Our team ")+result.gamesWon(0)+"–"+result.gamesWon(1)+tr(" Opponents"):ownName()+" "+result.gamesWon(0)+"–"+result.gamesWon(1)+" "+opponentName(result.id));
        score.setTextSize(17);score.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);score.setTextColor(Color.WHITE);
        TextView details=paragraph(card,tr("Best of ")+result.bestOf+" · "+ui.scoreTerms(result.outcomeText())+"\n"+ui.scoreTerms(result.timingText())+tr("\nDuration: ")+ui.scoreTerms(result.durationText())+tr("\nMatch ")+result.number+"\n\n"+ui.scoreTerms(result.gamesText()));
        details.setTextSize(12);details.setTextColor(0xffedf4ff);
    }
    private void resetUpdatePanel(){
        updatePanel=false;
        updateText=null;
        updateBar=null;
        updateSpinner=null;
    }
    void closePanel(){if(nfc!=null)nfc.clear();rememberPanelScroll();if(panel!=null){panel.dismiss();panel=null;}location=null;panelScroll=null;panelScrollKey=null;panelPage="Scoreboard";resetUpdatePanel();updateDisplay();checkPilotWorkout();}
}
