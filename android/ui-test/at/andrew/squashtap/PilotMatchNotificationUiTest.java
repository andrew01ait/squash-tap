package at.andrew.squashtap;

import android.app.Application;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;
import org.robolectric.shadows.ShadowActivity.PermissionsRequest;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.util.ReflectionHelpers;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34,application=Application.class,qualifiers="w192dp-h192dp-round")
@LooperMode(LooperMode.Mode.PAUSED)
public class PilotMatchNotificationUiTest {
    private static final String PERMISSION="android.permission.POST_NOTIFICATIONS";
    private SharedPreferences prefs;
    private MainActivity app;
    private ActivityController<MainActivity> controller;
    @Before public void setup(){
        Application context=RuntimeEnvironment.getApplication();
        prefs=context.getSharedPreferences("squash",0);
        prefs.edit().clear().commit();
        shadowOf(context).denyPermissions(PERMISSION);
        controller=Robolectric.buildActivity(MainActivity.class,new Intent(Intent.ACTION_MAIN)).setup();
        app=controller.get();
    }
    @After public void close(){
        if(ShadowDialog.getLatestDialog()!=null)ShadowDialog.getLatestDialog().dismiss();
        controller.pause().stop().destroy();
    }
    private List<View> views(View root){
        List<View> result=new ArrayList<>();result.add(root);
        if(root instanceof ViewGroup){ViewGroup group=(ViewGroup)root;for(int i=0;i<group.getChildCount();i++)result.addAll(views(group.getChildAt(i)));}
        return result;
    }
    private void click(String text){
        assertTrue(isPanelOpen());
        for(View v:views(ShadowDialog.getLatestDialog().getWindow().getDecorView()))
            if(v instanceof Button&&((Button)v).getText().toString().split("\n")[0].equals(text)){assertTrue(v.performClick());return;}
        throw new AssertionError("Missing "+text);
    }
    private boolean isPanelOpen(){return ShadowDialog.getLatestDialog()!=null&&ShadowDialog.getLatestDialog().isShowing();}
    private PermissionsRequest requested(){return shadowOf(app).getLastRequestedPermission();}
    private MatchState match(){return MatchBook.decode(prefs.getString("match_book","")).current();}
    private void homeSetup(){click("New match");click("Squash");}
    private void continueWith(int result){
        PermissionsRequest ask=requested();
        assertNotNull(ask);assertArrayEquals(new String[]{PERMISSION},ask.requestedPermissions);
        if(result==PackageManager.PERMISSION_GRANTED)shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(PERMISSION);
        app.onRequestPermissionsResult(ask.requestCode,new String[]{PERMISSION},new int[]{result});
    }
    private void assertNoRepromptAfterPointAndNextMatch(){
        PermissionsRequest ask=requested();
        assertFalse(isPanelOpen());
        app.action(TouchTargets.BLUE);
        assertEquals(1,match().game().blue());
        assertSame(ask,requested());
        String original=match().id();
        app.action(TouchTargets.NEW);click("Create match");click("Replace & create match");
        assertFalse(isPanelOpen());assertNotEquals(original,match().id());
        assertSame(ask,requested());
        app.action(TouchTargets.BLUE);
        assertEquals(1,match().game().blue());assertSame(ask,requested());
    }
    @Test public void allowBeforeOpeningScoreboardAndNeverInterruptFirstPoint(){
        homeSetup();assertNull(requested());click("Create match");
        assertTrue(prefs.getBoolean("asked_match_notification",false));assertTrue(isPanelOpen());
        app.action(TouchTargets.BLUE);assertFalse(match().hasPoints());
        continueWith(PackageManager.PERMISSION_GRANTED);
        assertNoRepromptAfterPointAndNextMatch();
    }
    @Test public void denyBeforeOpeningScoreboardThenScoreAndStartNextMatchWithoutPrompt(){
        homeSetup();click("Create match");assertTrue(isPanelOpen());
        continueWith(PackageManager.PERMISSION_DENIED);
        assertEquals(PackageManager.PERMISSION_DENIED,app.checkSelfPermission(PERMISSION));
        assertNoRepromptAfterPointAndNextMatch();
    }
    @Test public void emptyPermissionResultIsADismissalAndDoesNotReask(){
        homeSetup();click("Create match");PermissionsRequest ask=requested();assertNotNull(ask);
        app.onRequestPermissionsResult(ask.requestCode,new String[0],new int[0]);
        assertNoRepromptAfterPointAndNextMatch();
    }
    @Test public void legacyAskedFlagSilentlySkipsSetupPrompt(){
        prefs.edit().putBoolean("asked_match_notification",true).commit();
        homeSetup();click("Create match");assertFalse(isPanelOpen());assertNull(requested());
        app.action(TouchTargets.BLUE);assertEquals(1,match().game().blue());assertNull(requested());
    }
    @Test public void alreadyGrantedSilentlySkipsSetupPrompt(){
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(PERMISSION);
        homeSetup();click("Create match");assertFalse(isPanelOpen());assertNull(requested());
        app.action(TouchTargets.BLUE);assertEquals(1,match().game().blue());assertNull(requested());
    }
    @Test public void resumeOrScoreWithoutNewSetupNeverTriggersPrompt(){
        app.action(TouchTargets.BLUE);assertTrue(match().hasPoints());assertNull(requested());
        controller.pause().resume();assertNull(requested());
    }
    @Test public void newRefereeSetupWaitsBeforeInvokingSharingContinuation(){
        AtomicInteger launchCount=new AtomicInteger();
        ReflectionHelpers.callInstanceMethod(app,"showNewMatch",
            ReflectionHelpers.ClassParameter.from(Runnable.class,()->{}),
            ReflectionHelpers.ClassParameter.from(Runnable.class,launchCount::incrementAndGet),
            ReflectionHelpers.ClassParameter.from(String.class,"Create for referee"));
        click("Create for referee");assertNotNull(requested());assertEquals(0,launchCount.get());
        continueWith(PackageManager.PERMISSION_DENIED);assertEquals(1,launchCount.get());
        app.onRequestPermissionsResult(requested().requestCode,new String[0],new int[0]);
        assertEquals(1,launchCount.get());
    }
}
