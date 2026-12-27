package at.andrew.squashtap;
import android.app.Application;import android.net.*;import java.util.*;import java.util.concurrent.*;import org.json.JSONObject;
import org.junit.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;import org.robolectric.util.ReflectionHelpers;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=34,application=Application.class) @LooperMode(LooperMode.Mode.PAUSED)
public class LiveScoreClientUiTest {
 static final class Queue extends AbstractExecutorService {final java.util.Queue<Runnable> jobs=new ArrayDeque<>();boolean stopped;public void execute(Runnable r){jobs.add(r);}void runAll(){int n=0;while(!jobs.isEmpty()){assertTrue(n++<100);jobs.remove().run();}}public void shutdown(){stopped=true;}public List<Runnable> shutdownNow(){stopped=true;jobs.clear();return Collections.emptyList();}public boolean isShutdown(){return stopped;}public boolean isTerminated(){return stopped;}public boolean awaitTermination(long n,TimeUnit u){return true;}}
 static final class Call {final String method,path,token;final JSONObject body;Call(String m,String p,String t,JSONObject b){method=m;path=p;token=t;body=b;}}
 private Queue q;private List<Call> calls;private LiveScoreClient client;private boolean offline;
 @Before public void setup(){q=new Queue();calls=new ArrayList<>();client=new LiveScoreClient(RuntimeEnvironment.getApplication(),(method,path,token,body)->{calls.add(new Call(method,path,token,body));if(offline&&method.equals("PUT"))throw new java.io.IOException("Offline");return new JSONObject().put("expiresAt",System.currentTimeMillis()+3600000).put("revision",1);},q);}
 @After public void finish(){client.stop(true);q.runAll();q.shutdownNow();}
 private JSONObject score(String id,int point,String phase)throws Exception{return new JSONObject().put("matchId",id).put("points",point).put("phase",phase);}
 @Test public void constructingClientAndScoringBeforeOptInNeverContactsWebsite()throws Exception{client.offer(score("match",3,"playing"));q.runAll();assertTrue(calls.isEmpty());assertNull(client.session());}
 @Test public void audienceLinkCannotWriteAndDoesNotContainOwnerCapability()throws Exception{client.start(score("match",0,"playing"));q.runAll();LiveScoreClient.Session s=client.session();assertTrue(s.ready);assertFalse(s.link().contains(s.owner));assertTrue(s.link().contains(s.viewer));assertTrue(s.link().contains(s.key));assertFalse(calls.get(0).body.has("key"));}
 @Test public void lostConnectionKeepsOnlyLatestPendingScoreAndNeverChangesMatch()throws Exception{client.start(score("match",0,"playing"));q.runAll();LiveScoreClient.Session s=client.session();offline=true;client.offer(score("match",1,"playing"));q.runAll();assertTrue(client.status().startsWith("Offline"));offline=false;client.offer(score("match",2,"playing"));client.offer(score("match",3,"playing"));q.runAll();Call last=calls.get(calls.size()-1);assertEquals("PUT",last.method);assertEquals(3,new JSONObject(TransferCrypto.open(s.id,"out",s.key,last.body.getString("cipher"))).getInt("points"));assertTrue(client.status().startsWith("Live"));}
 @Test public void reconnectRetriesWithoutRequiringAnotherScoredPoint()throws Exception{client.start(score("match",0,"playing"));q.runAll();offline=true;client.offer(score("match",1,"playing"));q.runAll();int before=calls.size();offline=false;ConnectivityManager.NetworkCallback callback=ReflectionHelpers.getField(client,"reconnect");assertNotNull(callback);callback.onAvailable(new Network(17));q.runAll();assertTrue(calls.size()>before);assertTrue(client.status().startsWith("Live"));}
 @Test public void stoppingWhileCreationIsPendingRevokesTheCreatedSession()throws Exception{client.start(score("match",0,"playing"));client.stop(true);q.runAll();assertNull(client.session());assertTrue(calls.stream().anyMatch(c->c.method.equals("DELETE")));assertFalse(calls.stream().anyMatch(c->c.method.equals("PUT")));}
 @Test public void startingAnotherMatchLeavesTheFinishedScoreAvailable()throws Exception{client.start(score("old",0,"playing"));q.runAll();LiveScoreClient.Session s=client.session();client.offer(score("old",11,"finished"));client.offer(score("new",0,"ready"));q.runAll();assertNull(client.session());Call last=calls.get(calls.size()-1);assertEquals("PUT",last.method);assertEquals("finished",new JSONObject(TransferCrypto.open(s.id,"out",s.key,last.body.getString("cipher"))).getString("phase"));}
 @Test public void replacingAnUnfinishedMatchRevokesItsLink()throws Exception{client.start(score("old",2,"playing"));q.runAll();client.offer(score("new",0,"ready"));q.runAll();assertNull(client.session());assertEquals("DELETE",calls.get(calls.size()-1).method);}
 @Test public void staleCreationFailureDoesNotClearANewerSession()throws Exception{final int[] n={0};LiveScoreClient c=new LiveScoreClient(RuntimeEnvironment.getApplication(),(method,path,token,body)->{if(method.equals("POST")&&n[0]++==0)throw new java.io.IOException("late failure");return new JSONObject().put("expiresAt",System.currentTimeMillis()+3600000);},q);c.start(score("old",0,"playing"));c.stop(true);c.start(score("new",0,"playing"));q.runAll();assertNotNull(c.session());assertEquals("new",c.session().matchId);assertTrue(c.session().ready);c.stop(true);q.runAll();}
 @Test public void discardReplacesTheScoreWithAnAnonymousNotice()throws Exception{client.start(score("old",7,"playing"));q.runAll();LiveScoreClient.Session s=client.session();client.discard();q.runAll();assertNull(client.session());Call last=calls.get(calls.size()-1);assertEquals("PUT",last.method);JSONObject d=new JSONObject(TransferCrypto.open(s.id,"out",s.key,last.body.getString("cipher")));assertEquals("discarded",d.getString("phase"));assertEquals(2,d.length());assertEquals("",s.last);assertNull(s.pending);assertNull(ReflectionHelpers.getField(client,"reconnect"));}
 @Test public void offlineDiscardRetriesOnReconnectWithoutAnotherMatchAction()throws Exception{client.start(score("old",7,"playing"));q.runAll();LiveScoreClient.Session s=client.session();offline=true;client.discard();q.runAll();assertTrue(client.status().contains("queued"));ConnectivityManager.NetworkCallback callback=ReflectionHelpers.getField(client,"reconnect");assertNotNull(callback);offline=false;callback.onAvailable(new Network(18));q.runAll();Call last=calls.get(calls.size()-1);assertEquals("discarded",new JSONObject(TransferCrypto.open(s.id,"out",s.key,last.body.getString("cipher"))).getString("phase"));assertNull(ReflectionHelpers.getField(client,"reconnect"));}
 @Test public void discardDuringCreationPublishesItsNoticeWithoutADeletedRoomRace()throws Exception{client.start(score("old",0,"playing"));LiveScoreClient.Session s=client.session();client.discard();q.runAll();assertNull(client.session());assertFalse(calls.stream().anyMatch(c->c.method.equals("DELETE")));Call last=calls.get(calls.size()-1);assertEquals("discarded",new JSONObject(TransferCrypto.open(s.id,"out",s.key,last.body.getString("cipher"))).getString("phase"));}
 @Test public void anOldDiscardNoticeCanFinishWhileANewMatchIsSharing()throws Exception{client.start(score("old",2,"playing"));q.runAll();client.discard();client.start(score("new",0,"playing"));q.runAll();assertNotNull(client.session());assertEquals("new",client.session().matchId);assertTrue(client.status().startsWith("Live"));assertNotNull(ReflectionHelpers.getField(client,"reconnect"));}
 @Test public void aFailedCreationAfterDiscardLeavesNoPendingCallback()throws Exception{LiveScoreClient c=new LiveScoreClient(RuntimeEnvironment.getApplication(),(method,path,token,body)->{throw new java.io.IOException("Offline");},q);c.start(score("old",0,"playing"));c.discard();q.runAll();assertNull(c.session());assertEquals("Match discarded",c.status());assertNull(ReflectionHelpers.getField(c,"reconnect"));assertTrue(((java.util.Map<?,?>)ReflectionHelpers.getField(c,"discarded")).isEmpty());}
 @Test public void completionMetadataIsStableAndUndoStartsANewCompletion()throws Exception{client.start(score("match",0,"playing"));q.runAll();assertEquals(0,calls.get(0).body.getLong("completedAt"));long end=System.currentTimeMillis()-1000;client.offer(score("match",11,"finished").put("finishedAt",end));q.runAll();assertEquals(end,calls.get(calls.size()-1).body.getLong("completedAt"));client.offer(score("match",12,"finished"));q.runAll();assertEquals(end,calls.get(calls.size()-1).body.getLong("completedAt"));client.offer(score("match",10,"playing"));q.runAll();assertEquals(0,calls.get(calls.size()-1).body.getLong("completedAt"));client.offer(score("match",11,"finished").put("finishedAt",end+1));q.runAll();assertEquals(end+1,calls.get(calls.size()-1).body.getLong("completedAt"));}
 @Test public void anOfflineFinalResultRetriesAfterStartingANewMatch()throws Exception{client.start(score("old",0,"playing"));q.runAll();LiveScoreClient.Session old=client.session();offline=true;client.offer(score("old",11,"finished"));client.offer(score("new",0,"ready"));q.runAll();assertNull(client.session());ConnectivityManager.NetworkCallback callback=ReflectionHelpers.getField(client,"reconnect");assertNotNull(callback);offline=false;callback.onAvailable(new Network(21));q.runAll();Call last=calls.get(calls.size()-1);assertEquals("finished",new JSONObject(TransferCrypto.open(old.id,"out",old.key,last.body.getString("cipher"))).getString("phase"));assertTrue(last.body.getLong("completedAt")>0);assertNull(ReflectionHelpers.getField(client,"reconnect"));}
 @Test public void taskRemovalKeepsTheFinishedAudienceResult()throws Exception{client.start(score("match",0,"playing"));q.runAll();client.offer(score("match",11,"finished"));q.runAll();ReflectionHelpers.setStaticField(LiveScoreClient.class,"instance",client);try{LiveScoreClient.stopIfPresent();q.runAll();assertNull(client.session());assertFalse(calls.stream().anyMatch(c->c.method.equals("DELETE")));assertTrue(calls.get(calls.size()-1).body.getLong("completedAt")>0);}finally{ReflectionHelpers.setStaticField(LiveScoreClient.class,"instance",null);}}

 private JSONObject intensity(long time)throws Exception{return new JSONObject().put("level","above").put("sampledAtMs",time).put("bpm",210);}
 private JSONObject lastScore(LiveScoreClient.Session s)throws Exception{return new JSONObject(TransferCrypto.open(s.id,"out",s.key,calls.get(calls.size()-1).body.getString("cipher")));}
 @Test public void onlyFreshAllowlistedIntensityDuringAnOptedInMatchReachesWire()throws Exception{
    long now=System.currentTimeMillis();
    client.start(score("ordinary",0,"playing").put("vitalIntensity",intensity(now)));
    q.runAll();assertFalse(lastScore(client.session()).has("vitalIntensity"));
    client.stop(true);q.runAll();
    client.start(score("optin",0,"playing").put("vitalIntensity",intensity(now)),true);
    q.runAll();LiveScoreClient.Session session=client.session();
    JSONObject shared=lastScore(session).getJSONObject("vitalIntensity");
    assertEquals("above",shared.getString("level"));assertEquals(now,shared.getLong("sampledAtMs"));assertEquals(2,shared.length());
    for(String phase:Arrays.asList("paused","interval","ready")){
        client.offer(score("optin",1,phase).put("vitalIntensity",intensity(now)));
        q.runAll();assertFalse(lastScore(session).has("vitalIntensity"));
    }
    client.offer(score("optin",2,"playing").put("vitalIntensity",intensity(now-16_000)));
    q.runAll();assertFalse(lastScore(session).has("vitalIntensity"));
    client.offer(score("optin",3,"playing").put("vitalIntensity",intensity(now+20_000)));
    q.runAll();assertFalse(lastScore(session).has("vitalIntensity"));
    client.offer(score("optin",4,"playing").put("vitalIntensity",intensity(now)));
    q.runAll();assertTrue(lastScore(session).has("vitalIntensity"));
    client.stopSharingIntensity();q.runAll();assertFalse(lastScore(session).has("vitalIntensity"));
    client.offer(score("optin",5,"playing").put("vitalIntensity",intensity(now)));
    q.runAll();assertFalse(lastScore(session).has("vitalIntensity"));
 }
 @Test public void activeIntensitySwitchDoesNotSendUntilFreshOfferAndRevokesWhileOffline()throws Exception{
    long now=System.currentTimeMillis();
    client.start(score("m",0,"playing"));
    q.runAll();LiveScoreClient.Session s=client.session();int before=calls.size();
    client.enableSharingIntensity();q.runAll();
    assertTrue(s.sharesIntensity);assertEquals(before,calls.size());assertFalse(lastScore(s).has("vitalIntensity"));
    client.offer(score("m",0,"playing").put("vitalIntensity",intensity(now)));q.runAll();
    assertTrue(lastScore(s).has("vitalIntensity"));assertFalse(s.sharesCharts);
    offline=true;client.stopSharingIntensity();q.runAll();
    assertFalse(s.sharesIntensity);
    offline=false;ConnectivityManager.NetworkCallback callback=ReflectionHelpers.getField(client,"reconnect");
    assertNotNull(callback);callback.onAvailable(new Network(23));q.runAll();
    assertFalse(lastScore(s).has("vitalIntensity"));
    client.offer(score("m",11,"finished"));q.runAll();client.enableSharingIntensity();
    assertFalse(s.sharesIntensity);
 }
 @Test public void finalFrameEndsVitalsConsentEvenIfScoreIsReopened()throws Exception{
    long now=System.currentTimeMillis();
    client.start(score("optin",0,"playing").put("vitalIntensity",intensity(now)),true);
    q.runAll();LiveScoreClient.Session s=client.session();
    assertTrue(lastScore(s).has("vitalIntensity"));
    client.offer(score("optin",11,"finished").put("vitalIntensity",intensity(now)));
    q.runAll();assertFalse(lastScore(s).has("vitalIntensity"));assertFalse(s.sharesIntensity);
    client.offer(score("optin",10,"playing").put("vitalIntensity",intensity(now)));
    q.runAll();assertFalse(lastScore(s).has("vitalIntensity"));
 }
 @Test public void pauseBeforeQueuedCreationDoesNotPublishOldIntensity()throws Exception{
    long now=System.currentTimeMillis();
    client.start(score("optin",0,"playing").put("vitalIntensity",intensity(now)),true);
    LiveScoreClient.Session s=client.session();
    client.offer(score("optin",1,"paused"));
    q.runAll();
    for(Call call:calls)if(call.body!=null)assertFalse(new JSONObject(TransferCrypto.open(s.id,"out",s.key,call.body.getString("cipher"))).has("vitalIntensity"));
 }

 @Test public void numericChartOptInIsIndependentAndIdleRevocationRemovesEncryptedFrame()throws Exception{
    JSONObject timeline=new JSONObject("{\"schema\":1,\"minutes\":1,\"rows\":[[0,130,30,4.2]],\"ends\":[]}");
    JSONObject shared=new JSONObject().put("observedMinute",System.currentTimeMillis()/60000).put("timeline",timeline).put("rawSamples",new org.json.JSONArray().put(200));
    client.start(score("m",4,"playing").put("vitalChart",shared),true);
    q.runAll(); LiveScoreClient.Session s=client.session();assertFalse(lastScore(s).has("vitalChart"));
    client.enableSharingCharts();long consent=s.chartsConsentAt;assertTrue(consent>0);
    client.offer(score("m",4,"playing").put("vitalChart",shared).put("rawSensor",new org.json.JSONArray().put(42)));
    q.runAll();JSONObject allowed=lastScore(s);assertFalse(allowed.has("vitalChart"));assertFalse(allowed.has("rawSensor"));
    JSONObject envelope=calls.get(calls.size()-1).body;assertTrue(envelope.has("chartCipher"));assertTrue(envelope.getLong("chartExpiresAt")<=System.currentTimeMillis()+180000);
    JSONObject opened=new JSONObject(TransferCrypto.open(s.id,"chart",s.key,envelope.getString("chartCipher")));assertFalse(opened.has("rawSamples"));
    try{TransferCrypto.open(s.id,"out",s.key,envelope.getString("chartCipher"));fail("chart envelope cannot substitute score");}catch(java.security.GeneralSecurityException expected){}
    offline=true;client.stopSharingCharts();q.runAll();
    assertTrue(s.chartsRemovalPending);assertFalse(s.sharesCharts);client.enableSharingCharts();assertFalse(s.sharesCharts);
    offline=false;ConnectivityManager.NetworkCallback callback=ReflectionHelpers.getField(client,"reconnect");callback.onAvailable(new Network(47));q.runAll();
    assertFalse(calls.get(calls.size()-1).body.has("chartCipher"));assertFalse(lastScore(s).has("vitalChart"));assertEquals(4,lastScore(s).getInt("points"));assertFalse(s.chartsRemovalPending);
    client.enableSharingCharts();assertTrue(s.chartsConsentAt>=consent);
    client.offer(score("m",11,"finished").put("vitalChart",shared));q.runAll();
    assertTrue(calls.get(calls.size()-1).body.has("chartCipher"));assertFalse(lastScore(s).has("vitalChart"));
    client.offer(score("m",10,"playing").put("vitalChart",shared));q.runAll();
    assertFalse(lastScore(s).has("vitalChart"));assertFalse(calls.get(calls.size()-1).body.has("chartCipher"));assertFalse(s.sharesCharts);
 }
}
