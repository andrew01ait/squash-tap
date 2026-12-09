package at.andrew.squashtap;

import android.app.Application;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.annotation.LooperMode;
import org.robolectric.shadows.ShadowDialog;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34,application=Application.class,qualifiers="w233dp-h233dp-round")
@LooperMode(LooperMode.Mode.PAUSED)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
public class StatisticsAndTimingUiTest {
    private ActivityController<MainActivity> controller;private MainActivity activity;private SharedPreferences preferences;
    @Before public void prepare(){
        preferences=RuntimeEnvironment.getApplication().getSharedPreferences("squash",0);save(history(false));launch();
    }
    private MatchBook history(boolean overnight){
        MatchBook b=new MatchBook(new MatchState("current",3));b.add(0);b.add(1);
        long start=Instant.parse(overnight?"2026-11-07T22:50:00Z":"2026-11-07T18:30:00Z").toEpochMilli();
        long end=Instant.parse(overnight?"2026-11-07T23:20:00Z":"2026-11-07T19:15:00Z").toEpochMilli();
        b.importResult(new MatchResult("won","2026-11-07",1,3,new int[][]{{11,4},{11,6}},start,end,"Europe/Vienna"));b.importResult(new MatchResult("lost","2026-11-06",1,5,new int[][]{{0,11},{2,11},{3,11}}));return b;
    }
    private void save(MatchBook b){OpponentDirectory names=new OpponentDirectory();String name=names.add("Martin");names.assign("won",name);names.assign("lost",name);preferences.edit().clear().putString("match_book",b.encode()).putString("opponent_book",names.encode()).putBoolean("asked_match_notification",true).commit();}
    private void launch(){controller=Robolectric.buildActivity(MainActivity.class).setup();activity=controller.get();}
    private void close(){Dialog d=ShadowDialog.getLatestDialog();if(d!=null)d.dismiss();if(controller!=null){controller.pause().stop().destroy();controller=null;}}
    @After public void finish(){close();}
    private List<View> views(View v){List<View> all=new ArrayList<>();all.add(v);if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++)all.addAll(views(((ViewGroup)v).getChildAt(i)));return all;}
    private List<View> views(){Dialog d=ShadowDialog.getLatestDialog();assertNotNull(d);assertTrue(d.isShowing());return views(d.getWindow().getDecorView());}
    private Button button(String text){for(View v:views())if(v instanceof Button&&((Button)v).getText().toString().split("\n",2)[0].equals(text))return (Button)v;throw new AssertionError("Missing button: "+text);}
    private void click(String text){button(text).performClick();}
    private String text(){StringBuilder out=new StringBuilder();for(View v:views())if(v instanceof TextView)out.append(((TextView)v).getText()).append('\n');return out.toString();}
    private void stats(){activity.action(TouchTargets.MENU);click("Statistics");}
    private void openWon(String prefix){activity.action(TouchTargets.MENU);click("Results (2)");for(View v:views())if(v.isClickable()&&v.getContentDescription()!=null&&v.getContentDescription().toString().startsWith(prefix)){v.performClick();return;}throw new AssertionError("Missing saved result");}
    @Test public void statisticsShowOverallMatchesSetsAndPointsWithoutChangingTheMatch(){
        String saved=preferences.getString("match_book",""),names=preferences.getString("opponent_book","");shadowOf(RuntimeEnvironment.getApplication()).clearStartedServices();stats();String text=text();
        assertTrue(text.contains("Won: 1 · Lost: 1"));assertTrue(text.contains("Win rate: 50%"));assertTrue(text.contains("Games"));assertTrue(text.contains("Won: 2 · Lost: 3"));assertTrue(text.contains("For: 27 · Against: 43"));assertTrue(text.contains("Balance: -16"));assertTrue(text.contains("Played: 70"));
        assertEquals(saved,preferences.getString("match_book",""));assertEquals(names,preferences.getString("opponent_book",""));assertFalse(preferences.contains(MatchDisplayPolicy.ACTIVE_MATCH));assertNull(shadowOf(RuntimeEnvironment.getApplication()).getNextStartedService());assertNull(button("Back to Menu").getBackgroundTintList());click("Scoreboard");assertFalse(ShadowDialog.getLatestDialog().isShowing());
    }
    @Test public void emptyStatisticsHaveHelpfulTextAndNoMisleadingWinRate(){
        close();save(new MatchBook(new MatchState("empty",3)));launch();stats();assertTrue(text().contains("No saved matches yet"));assertTrue(text().contains("Played: 0"));assertTrue(text().contains("Win rate: —"));assertFalse(text().contains("NaN"));
    }
    private List<QuickStatBar> bars(){
        List<QuickStatBar> result=new ArrayList<>();
        for(View view:views())if(view instanceof QuickStatBar)result.add((QuickStatBar)view);
        return result;
    }
    private void assertQuickStatBars(){
        List<QuickStatBar> result=bars();assertEquals(3,result.size());
        assertEquals(.5,result.get(0).share,0.0);
        assertEquals(.4,result.get(1).share,0.0);
        assertEquals(27.0/70,result.get(2).share,0.0);
        for(QuickStatBar bar:result){
            assertFalse(bar.isClickable());
            assertEquals(View.IMPORTANT_FOR_ACCESSIBILITY_NO,bar.getImportantForAccessibility());
        }
        assertTrue(views().stream().anyMatch(v->"Points: Won 27 · Lost 43 · 39%".contentEquals(
            v.getContentDescription()==null?"":v.getContentDescription())));
    }
    @Test public void visualSharesDistinguishTheEndpointsFromUnknownData(){
        assertEquals(0.0,new QuickStatBar(activity,0,12).share,0.0);
        assertEquals(1.0,new QuickStatBar(activity,12,0).share,0.0);
        assertTrue(Double.isNaN(new QuickStatBar(activity,0,0).share));
    }
    @Test public void resultsSummaryFollowsFiltersAndDoesNotShowAnEmptyWinRate(){
        activity.action(TouchTargets.MENU);click("Results (2)");
        assertTrue(text().contains("Match summary\nWin rate\n1–1 · 50%"));
        assertTrue(text().contains("Games\n↓ 2–3 · 40%"));
        assertTrue(text().contains("Points\n↓ 27–43 · 39%"));
        assertQuickStatBars();
        assertTrue(text().contains("Avg. duration\n45 min 0 sec\n(1/2 timed)"));
        assertTrue(button("More stats on phone").isEnabled());
        click("Filters");click("Opponent: All");click("Martin");click("Back to Results");
        assertTrue(text().contains("Filtered matches\nWin rate\n1–1 · 50%"));
        click("Reset all filters");click("Filters");click("Opponent: All");click("Unnamed");click("Back to Results");
        assertTrue(text().contains("No matches fit"));
        assertFalse(text().contains("Win rate\n"));
        assertTrue(bars().isEmpty());
    }
    @Test public void playerProfileShowsCompactHeadToHeadAndRetainsRecentResults(){
        String saved=preferences.getString("match_book","");
        activity.action(TouchTargets.MENU);click("Players");
        for(View v:views())if(v instanceof Button&&v.getContentDescription()!=null&&v.getContentDescription().toString().startsWith("Martin.")){v.performClick();break;}
        assertTrue(text().contains("Against this player\nWin rate\n1–1 · 50%"));
        assertTrue(text().contains("Recent results"));
        assertTrue(button("View all results").isEnabled());
        assertTrue(text().contains("Games\n↓ 2–3 · 40%"));
        assertTrue(text().contains("Points\n↓ 27–43 · 39%"));
        assertQuickStatBars();
        assertTrue(text().contains("Avg. duration\n45 min 0 sec\n(1/2 timed)"));
        assertTrue(button("More stats on phone").isEnabled());
        assertEquals(saved,preferences.getString("match_book",""));
    }
    @Test public void playerStatsExcludeDoublesMatchesWithThePlayerAsPartner(){
        close();
        MatchBook book=history(false);
        MatchFormat doubles=new MatchFormat("badminton",true,21,"advantage",false);
        book.importResult(new MatchResult("partners","2026-11-08",1,3,new int[][]{{21,4},{21,7}},0,0,"",-1,doubles,null));
        OpponentDirectory names=new OpponentDirectory();
        String martin=names.add("Martin");
        names.assign("won",martin);
        names.assign("lost",martin);
        names.assignTeam("partners",names.add("Robin"),martin,"");
        preferences.edit().putString("match_book",book.encode()).putString("opponent_book",names.encode()).commit();
        launch();activity.action(TouchTargets.MENU);click("Players");
        for(View v:views())if(v instanceof Button&&v.getContentDescription()!=null&&v.getContentDescription().toString().startsWith("Martin.")){v.performClick();break;}
        assertTrue(text().contains("Against this player\nWin rate\n1–1 · 50%"));
        assertTrue(text().contains("Points\n↓ 27–43 · 39%"));
        assertQuickStatBars();
    }
    @Test public void existingResultFiltersDoNotNarrowOverallStatisticsOrGetReset(){
        activity.action(TouchTargets.MENU);click("Results (2)");click("Filters");click("Opponent: All");click("Unnamed");click("Back to Results");assertTrue(text().contains("No matches fit"));click("Back to Menu");click("Statistics");assertTrue(text().contains("Played: 2"));assertTrue(text().contains("Date/player filters do not apply"));click("Results (2)");assertTrue(text().contains("No matches fit"));
    }
    @Test public void deletingAResultUpdatesTheNextStatisticsView(){
        openWon("07.11.2026 · 19:30");click("Delete this result");click("Delete result");click("Back to Menu");click("Statistics");assertTrue(text().contains("Won: 0 · Lost: 1"));assertTrue(text().contains("Win rate: 0%"));assertTrue(text().contains("For: 5 · Against: 33"));
    }
    @Test public void completedDetailDisplaysTheDateOnceAndKeepsTimesDurationAndScores(){
        openWon("07.11.2026 · 19:30");String text=text();assertEquals(1,text.split("07\\.11\\.2026",-1).length-1);assertTrue(text.contains("Start: 19:30\nEnd: 20:15"));assertTrue(text.contains("Duration: 45 min 0 sec"));assertTrue(text.contains("Game 1: 11–4\nGame 2: 11–6"));assertTrue(text.contains("Match 1"));assertFalse(text.contains("CET"));
    }
    @Test public void overnightDetailDisplaysBothDatesWithoutRepeatingTheStartDate(){
        close();save(history(true));launch();openWon("07.11.2026 · 23:50");String text=text();assertEquals(1,text.split("07\\.11\\.2026",-1).length-1);assertTrue(text.contains("Start: 23:50\nEnd: 08.11.2026 · 00:20"));
    }
    @Test public void legacyDetailDoesNotInventTimes(){
        activity.action(TouchTargets.MENU);click("Results (2)");for(View v:views())if(v.isClickable()&&v.getContentDescription()!=null&&v.getContentDescription().toString().startsWith("06.11.2026")){v.performClick();break;}assertTrue(text().contains("Date: 06.11.2026\nStart: Not recorded\nEnd: Not recorded"));assertTrue(text().contains("Duration: Not recorded"));
    }
}
