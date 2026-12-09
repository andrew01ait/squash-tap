package at.andrew.squashtap;
import android.app.*;import android.content.*;import android.graphics.Color;import android.view.*;import android.widget.*;import java.util.*;import java.util.concurrent.*;import org.json.*;
import org.junit.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.android.controller.ActivityController;import org.robolectric.annotation.*;import org.robolectric.shadows.ShadowDialog;import org.robolectric.util.ReflectionHelpers;
import static org.junit.Assert.*;import static org.robolectric.Shadows.shadowOf;
@RunWith(RobolectricTestRunner.class) @Config(sdk=34,application=Application.class,qualifiers="w233dp-h233dp-round") @LooperMode(LooperMode.Mode.PAUSED) @GraphicsMode(GraphicsMode.Mode.LEGACY)
public class OpponentTransferUiTest {
 private ActivityController<MainActivity> controller;private MainActivity activity;private SharedPreferences preferences;private String martin;
 private static class PausedTasks extends AbstractExecutorService {final List<Runnable> queued=new ArrayList<>();boolean closed;public void execute(Runnable r){queued.add(r);}public void shutdown(){closed=true;}public List<Runnable> shutdownNow(){closed=true;return queued;}public boolean isShutdown(){return closed;}public boolean isTerminated(){return closed;}public boolean awaitTermination(long t,TimeUnit u){return closed;}}
 @Before public void launch(){MatchBook book=new MatchBook(new MatchState("active",3));book.add(0);book.add(1);book.importResult(new MatchResult("saved","2026-11-04",1,3,new int[][]{{11,4},{11,5}}));book.importResult(new MatchResult("older","2026-11-03",1,3,new int[][]{{11,4},{11,5}}));OpponentDirectory directory=new OpponentDirectory();martin=directory.add("Martin");directory.assign("saved",martin);
 preferences=RuntimeEnvironment.getApplication().getSharedPreferences("squash",0);preferences.edit().clear().putString("match_book",book.encode()).putString("opponent_book",directory.encode()).putString(MatchDisplayPolicy.ACTIVE_MATCH,"active").putBoolean("asked_match_notification",true).commit();controller=Robolectric.buildActivity(MainActivity.class).setup();activity=controller.get();activity.action(TouchTargets.MENU);}
 @After public void finish(){Dialog d=ShadowDialog.getLatestDialog();if(d!=null)d.dismiss();if(controller!=null)controller.pause().stop().destroy();}
 private View root(){return ShadowDialog.getLatestDialog().getWindow().getDecorView();}
 private List<View> all(View v){List<View> out=new ArrayList<>();out.add(v);if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++)out.addAll(all(((ViewGroup)v).getChildAt(i)));return out;}
 private Button button(String text){for(View v:all(root()))if(v instanceof Button&&((Button)v).getText().toString().split("\n",2)[0].equals(text))return (Button)v;throw new AssertionError("Missing button "+text);}
 private void click(String text){button(text).performClick();}
 private EditText input(){for(View v:all(root()))if(v instanceof EditText)return (EditText)v;throw new AssertionError("Missing input");}
 private boolean contains(String text){for(View v:all(root()))if(v instanceof TextView&&((TextView)v).getText().toString().contains(text))return true;return false;}
 private MatchBook book(){return MatchBook.decode(preferences.getString("match_book",""));}
 private OpponentDirectory directory(){return OpponentDirectory.decode(preferences.getString("opponent_book",""));}
 private void red(Button b){int c=b.getBackgroundTintList().getDefaultColor();assertTrue(Color.red(c)>Color.blue(c));}
 private JSONObject payload(String csv)throws Exception{OpponentDirectory d=directory();JSONArray catalog=TransferClient.catalog(d);catalog.put(new JSONObject().put("id","new-person").put("name","Susi").put("archived",false));return new JSONObject().put("schema",1).put("sessionId","00112233445566778899aabbccddeeff").put("baseDirectory",TransferClient.base(book(),d)).put("currentMatchId","active").put("currentOpponentId","new-person").put("changeCurrentOpponent",true).put("opponents",catalog).put("csv",csv);}
 private TransferClient.Session preview(JSONObject payload)throws Exception{TransferClient.Session session=new TransferClient.Session();TransferClient.snapshot(session,book(),directory(),book().newestFirst());session.expiresAt=System.currentTimeMillis()+600000;ReflectionHelpers.setField(activity,"tasks",new PausedTasks());ReflectionHelpers.setField(activity,"transfer",session);ReflectionHelpers.callInstanceMethod(activity,"previewTransfer",ReflectionHelpers.ClassParameter.from(JSONObject.class,payload),ReflectionHelpers.ClassParameter.from(TransferClient.Session.class,session));return session;}
 @Test public void replayIsScopedToSelectedResultsInPrivateJournals()throws Exception{
    MatchBook book=new MatchBook(new MatchState("recorded",3));
    OpponentDirectory directory=new OpponentDirectory();
    for(int i=0;i<11;i++)assertTrue(book.add(0));
    assertTrue(book.nextGame());assertTrue(book.enterCompletedSet(11,7));
    MatchResult recorded=book.result("recorded");
    assertNotNull(recorded);
    book.importResult(new MatchResult("manual","2026-12-07",1,3,new int[][]{{11,9},{12,10}}));
    TransferClient.Session session=new TransferClient.Session();
    JSONObject snapshot=TransferClient.snapshot(session,book,directory,book.newestFirst(),true);
    JSONObject replay=snapshot.getJSONObject("pointReplay");
    assertEquals(1,replay.getInt("schema"));
    JSONObject matches=replay.getJSONObject("matches");
    assertEquals(1,matches.length());
    assertEquals("BBBBBBBBBBB",matches.getJSONArray("recorded").getJSONObject(0).getString("rallies"));
    assertTrue(matches.getJSONArray("recorded").isNull(1));
    assertFalse(snapshot.getString("csv").contains("BBBBBBBBBBB"));
    assertFalse(TransferClient.snapshot(session,book,directory,book.newestFirst()).has("pointReplay"));
    assertFalse(TransferClient.snapshot(session,book,directory,Collections.singletonList(book.result("manual")),true).has("pointReplay"));
 }
 @Test public void notesRequireAPrivateJournalAndFreshConfirmation()throws Exception{
    MatchBook book=book();
    OpponentDirectory names=directory();
    MatchNotes annotated=new MatchNotes("Serve low","Landesliga");
    book.setNotes("saved",annotated);
    preferences.edit().putString("match_book",book.encode()).commit();
    ReflectionHelpers.setField(activity,"book",book);
    TransferClient.Session privateLink=new TransferClient.Session(), share=new TransferClient.Session();
    JSONObject snapshot=TransferClient.snapshot(privateLink,book,names,Collections.singletonList(book.result("saved")),true);
    assertEquals("Landesliga",snapshot.getJSONObject("matchNotes").getJSONObject("saved").getString("event"));
    assertFalse(TransferClient.snapshot(share,book,names,book.newestFirst()).has("matchNotes"));
    assertFalse(MatchCsv.export(book.newestFirst(),names).contains("Landesliga"));
    JSONObject edit=payload("").put("changeCurrentOpponent",false);
    JSONObject before=snapshot.getJSONObject("matchNotes").getJSONObject("saved");
    JSONObject after=new JSONObject().put("text","Practice serve").put("team","Legacy club").put("event","Landesliga");
    JSONObject noteEdit=new JSONObject().put("id","saved").put("before",before).put("after",after);
    edit.put("matchNoteEdits",new JSONArray().put(noteEdit));
    assertThrows(Exception.class,()->TransferClient.preview(edit,book,names,share));
    noteEdit.put("id","older");
    assertThrows(Exception.class,()->TransferClient.preview(edit,book,names,privateLink));
    noteEdit.put("id","saved");
    privateLink.expiresAt=System.currentTimeMillis()+600000;
    ReflectionHelpers.setField(activity,"tasks",new PausedTasks());
    ReflectionHelpers.setField(activity,"transfer",privateLink);
    ReflectionHelpers.callInstanceMethod(activity,"previewTransfer",ReflectionHelpers.ClassParameter.from(JSONObject.class,edit),ReflectionHelpers.ClassParameter.from(TransferClient.Session.class,privateLink));
    assertFalse(contains("Practice serve"));
    click("Edited match notes · 1");
    click("Match 1 · 04.11.2026");
    assertTrue(contains("Before import"));assertTrue(contains("Serve low"));
    assertTrue(contains("After import"));assertTrue(contains("Practice serve"));
    assertEquals(annotated,book().notes("saved"));
    click("Back");click("Back to review");
    click("Apply changes");
    MatchBook updated=book();
    assertEquals(new MatchNotes("Practice serve","Landesliga"),updated.notes("saved"));
    assertFalse(TransferClient.snapshot(privateLink,updated,names,updated.newestFirst(),true).toString().contains("Legacy club"));
    assertEquals(book.current().encode(),updated.current().encode());
    assertThrows(Exception.class,()->TransferClient.preview(edit,updated,names,privateLink));
 }
 @Test @Config(qualifiers="w192dp-h192dp-round-xhdpi")
 public void largePhoneNoteBatchRemainsReviewableOnSmallGermanWatch() throws Exception {
    RuntimeEnvironment.setFontScale(1.3f);
    MatchBook source=book();
    OpponentDirectory names=directory();
    MatchNotes oldNotes=new MatchNotes("Frühere Notiz","Landesliga");
    JSONArray edits=new JSONArray();
    for(int day=1;day<=12;day++) {
        String date=java.time.LocalDate.of(2026,10,day).toString();
        String id="batch-"+day;
        source.importResult(new MatchResult(id,date,1,3,new int[][]{{11,5},{11,8}}));
        source.setNotes(id,oldNotes);
        edits.put(new JSONObject().put("id",id)
            .put("before",new JSONObject().put("text",oldNotes.text).put("event",oldNotes.event))
            .put("after",new JSONObject().put("text","Neue Notiz "+day).put("event","")));
    }
    String original=source.encode();
    preferences.edit().putString("match_book",original).putString(WatchLanguage.PREFERENCE,"de").commit();
    ReflectionHelpers.setField(activity,"book",source);
    ReflectionHelpers.setField(activity,"ui",WatchLanguage.get(activity));
    TransferClient.Session session=new TransferClient.Session();
    TransferClient.snapshot(session,source,names,source.newestFirst(),true);
    session.expiresAt=System.currentTimeMillis()+600000;
    ReflectionHelpers.setField(activity,"transfer",session);
    JSONObject edit=payload("").put("changeCurrentOpponent",false).put("matchNoteEdits",edits);
    ReflectionHelpers.callInstanceMethod(activity,"previewTransfer",ReflectionHelpers.ClassParameter.from(JSONObject.class,edit),
        ReflectionHelpers.ClassParameter.from(TransferClient.Session.class,session));
    assertFalse(contains("Neue Notiz"));
    click("Bearbeitete Partienotizen · 12");
    assertTrue(contains("Seite 1 von 3"));
    click("Nächste Seite");click("Nächste Seite");
    assertTrue(contains("Seite 3 von 3"));
    assertFalse(contains("Neue Notiz"));
    click("Partie 1 · 12.10.2026");
    assertTrue(contains("Vor dem Import"));assertTrue(contains("Landesliga"));
    assertTrue(contains("Nach dem Import"));assertTrue(contains("Leer"));
    assertTrue(contains("Neue Notiz 12"));
    click("Zurück");
    assertTrue(contains("Seite 3 von 3"));
    click("Zur Übersicht");click("Abbrechen");
    assertEquals(original,book().encode());
 }
 @Test public void opponentManagerIsSeparateFromGreySettingsAndSupportsPhoneEntry(){click("Players");assertTrue(contains("Players"));assertNotNull(button("Edit names on phone"));assertNotNull(button("Add player"));assertNull(button("Back to Menu").getBackgroundTintList());}
 @Test public void addingAndChoosingNameKeepsScoreAndUndo(){String before=book().encode();click("Current match");click("Match options");click("Opponent: Opponent");click("Add player");input().setText("Susi");click("Save name");assertEquals("Susi",directory().nameFor("active"));assertEquals(before,book().encode());MatchBook restored=book();assertTrue(restored.undo());assertEquals(0,restored.current().game().red());}
 @Test public void savedNamePickerAssignsAndScoreboardAccessibilityUsesName(){click("Current match");click("Match options");click("Opponent: Opponent");click("Martin");assertEquals(martin,directory().opponentId("active"));click("Scoreboard");ScoreView view=ReflectionHelpers.getField(activity,"counter");assertTrue(view.getContentDescription().toString().contains("Martin"));}
 @Test public void renameUpdatesHistoricalResultsWithoutTouchingScore(){String before=book().encode();click("Players");click("Martin");click("Rename");input().setText("Mártin");click("Save name");assertEquals("Mártin",directory().nameFor("saved"));assertEquals(before,book().encode());}
 @Test public void deletingNameHasRedConfirmationAndKeepsHistory(){click("Players");click("Martin");assertNull(button("Remove from player list").getBackgroundTintList());assertNotNull(button("Remove from player list").getCompoundDrawablesRelative()[2]);click("Remove from player list");red(button("Remove name"));assertNull(button("Cancel").getBackgroundTintList());click("Remove name");assertTrue(directory().get(martin).archived);assertEquals("Martin",directory().nameFor("saved"));assertEquals(2,book().count());}
 @Test public void opponentAndCustomDateFiltersComposeThroughViews(){click("Results (2)");click("Filters");click("Opponent: All");click("Martin");click("Custom date range");List<EditText> inputs=new ArrayList<>();for(View v:all(root()))if(v instanceof EditText)inputs.add((EditText)v);inputs.get(0).setText("2026-11-04");inputs.get(1).setText("2026-11-04");click("Apply dates");assertTrue(contains("1 of 2 saved"));assertEquals(2,book().count());}
 @Test public void invalidDateRangeDoesNotMutateSavedData(){String before=book().encode();click("Results (2)");click("Filters");click("Custom date range");List<EditText> inputs=new ArrayList<>();for(View v:all(root()))if(v instanceof EditText)inputs.add((EditText)v);inputs.get(0).setText("2026-11-10");inputs.get(1).setText("2026-11-01");click("Apply dates");assertNotNull(inputs.get(0).getError());assertEquals(before,book().encode());}
 @Test public void speechActionOffersConfirmationBeforeSaving(){click("Players");click("Add player");click("Speak name");Intent started=shadowOf(activity).getNextStartedActivityForResult().intent;assertEquals(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH,started.getAction());activity.onActivityResult(81,Activity.RESULT_OK,new Intent().putStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS,new ArrayList<>(Collections.singletonList("Susi"))));assertEquals("Susi",input().getText().toString());assertEquals(1,directory().list(false).size());click("Save name");assertEquals(2,directory().list(false).size());}
 @Test public void applyingPhonePreviewMergesResultsAndNamesAtomicallyAndPreservesActiveSession()throws Exception{String active=book().current().encode();MatchResult r=new MatchResult("foreign","2026-11-04",1,3,new int[][]{{11,5},{11,8}});JSONObject payload=payload(MatchCsv.export(Collections.singletonList(r),directory()));TransferClient.Session s=preview(payload);click("New results · 1");click("Match 2 · 04.11.2026");assertTrue(contains("11–5"));assertTrue(contains("11–8"));click("Back");click("Back to review");click("Apply changes");assertEquals(3,book().count());assertEquals(active,book().current().encode());assertEquals("Susi",directory().nameFor("active"));assertEquals("active",preferences.getString(MatchDisplayPolicy.ACTIVE_MATCH,""));String stored=preferences.getAll().toString();assertFalse(stored.contains(s.key));assertFalse(stored.contains(s.owner));assertFalse(stored.contains(s.guest));}
 @Test public void cancellingPreviewAppliesNothing()throws Exception{String before=book().encode(),names=directory().encode();preview(payload(""));click("Cancel");assertEquals(before,book().encode());assertEquals(names,directory().encode());}
 @Test public void stalePhoneCatalogIsRejectedWithoutMutation()throws Exception{JSONObject p=payload("");p.put("baseDirectory","stale");String before=directory().encode();assertThrows(Exception.class,()->TransferClient.preview(p,book(),directory(),Collections.emptySet()));assertEquals(before,directory().encode());}
 @Test public void filteredExportCannotSilentlyReuseAnOlderOpenTransfer(){TransferClient.Session session=new TransferClient.Session();session.expiresAt=System.currentTimeMillis()+600000;ReflectionHelpers.setField(activity,"transfer",session);click("Results (2)");click("Options");click("Export CSV");click("Filtered results (2)");assertTrue(contains("Transfer already open"));assertTrue(contains("End the current transfer first"));assertEquals(session,ReflectionHelpers.getField(activity,"transfer"));}

 @Test public void journalEditIsReviewedAndAppliedOnceAlongsideNewResult() throws Exception {
    MatchBook original=book(); OpponentDirectory names=directory();
    String previous=preferences.getString("match_book",""), live=original.current().encode();
    MatchResult correction=new MatchResult("saved","2026-11-04",1,3,new int[][]{{11,8},{11,6}});
    MatchResult added=new MatchResult("new-entry","2026-11-04",1,3,new int[][]{{8,11},{6,11}});
    JSONObject payload=payload(MatchCsv.export(Collections.singletonList(added),names)).put("changeCurrentOpponent",false);
    String before=MatchCsv.export(Collections.singletonList(original.result("saved")),names);
    String after=MatchCsv.export(Collections.singletonList(correction),names);
    payload.put("resultEdits",new JSONObject().put("before",before).put("after",after));
    assertThrows(Exception.class,()->TransferClient.preview(payload,book(),directory(),Collections.emptySet()));
    preview(payload);
    assertFalse(contains("11–8"));click("Edited results · 1");click("Match 1 · 04.11.2026");
    assertTrue(contains("Before import"));assertTrue(contains("11–4"));
    assertTrue(contains("After import"));assertTrue(contains("11–8"));
    click("Back");click("Back to review");
    assertEquals(previous,preferences.getString("match_book",""));
    click("Cancel");assertEquals(previous,preferences.getString("match_book",""));
    preview(payload);click("Apply changes");
    assertEquals(3,book().count());assertEquals(8,book().result("saved").points(0,1));
    assertEquals(1,book().result("saved").number);assertEquals("Martin",directory().nameFor("saved"));
    assertEquals(live,book().current().encode());assertEquals("active",preferences.getString(MatchDisplayPolicy.ACTIVE_MATCH,""));
    assertThrows(Exception.class,()->TransferClient.preview(payload,book(),directory(),Collections.singleton("saved")));
 }
}
