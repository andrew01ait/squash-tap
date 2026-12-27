package at.andrew.squashtap;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import androidx.core.app.NotificationCompat;
import androidx.wear.ongoing.OngoingActivity;
import androidx.wear.ongoing.Status;

/** Launched by visible match start after opt-in; non-restarting and independent of Activity visibility. */
public final class PilotSensorService extends Service {
    private static final String CHANNEL="pilot_match_capture", START="sensor.start", STOP="sensor.stop";
    static final int NOTIFICATION=183;
    private static final String MATCH="match";
    private MatchSensorPilot pilot;
    private RoomClient roomClient;
    private String currentId;
    private final Runnable changed=this::captureChanged;
    static Intent begin(Context c,String match){return new Intent(c,PilotSensorService.class).setAction(START).putExtra(MATCH,match);}
    static Intent end(Context c,String match){return new Intent(c,PilotSensorService.class).setAction(STOP).putExtra(MATCH,match);}
    @Override public IBinder onBind(Intent intent){return null;}
    @Override public void onCreate(){super.onCreate();pilot=MatchSensorPilot.get(this);roomClient=new RoomClient(this);}
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        if(intent==null){stopSelf();return START_NOT_STICKY;}
        String id=intent.getStringExtra(MATCH);
        if(STOP.equals(intent.getAction())){
            if(id!=null&&id.equals(currentId))pilot.stop(true);
            if(currentId==null)stopSelf();
            return START_NOT_STICKY;
        }
        Boolean firstPoint=START.equals(intent.getAction())?pilot.takeStart(id):null;
        if(firstPoint==null){
            if(currentId==null)stopSelf();
            return START_NOT_STICKY;
        }
        try{
            SharedPreferences p=getSharedPreferences("squash",MODE_PRIVATE);
            MatchState local=MatchBook.decode(p.getString("match_book","")).current();
            RoomClient.Session room=roomClient.current();
            MatchState match=room==null?local:room.ownedSensorMatch(local);
            boolean host=room!=null&&"host".equals(room.role);
            if(match==null||!match.id().equals(id)||match.complete()||match.hasEnteredSets()||(host&&match.nextReady())||
                    (!host&&p.getBoolean("match_paused",false))){
                pilot.serviceFailed("The match is not available for measurement.");stopSelf();return START_NOT_STICKY;
            }
            if(!pilot.mayStart(match)){stopSelf();return START_NOT_STICKY;}
            // Eligible only after a visible match or manual sensor start, with measurement opt-in.
            Notification notification=notification(id);
            if(Build.VERSION.SDK_INT>=34)startForeground(NOTIFICATION,notification,ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH);
            else startForeground(NOTIFICATION,notification);
            currentId=id;
            pilot.addObserver(changed);
            pilot.start(match,firstPoint,()->{});
            captureChanged();
        }catch(Exception|LinkageError failure){
            pilot.serviceFailed("The watch could not start the health service. Start it with Keep Score visible.");
            finishService();
        }
        return START_NOT_STICKY;
    }
    private Notification notification(String id){
        WatchLanguage lang=WatchLanguage.get(this);
        NotificationManager manager=getSystemService(NotificationManager.class);
        NotificationChannel channel=new NotificationChannel(CHANNEL,lang.text("Match sensor measurement"),NotificationManager.IMPORTANCE_LOW);
        channel.setSound(null,null);channel.enableVibration(false);manager.createNotificationChannel(channel);
        PendingIntent open=PendingIntent.getActivity(this,183,new Intent(this,MainActivity.class)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop=PendingIntent.getService(this,184,end(this,id),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder notification=new NotificationCompat.Builder(this,CHANNEL)
            .setSmallIcon(R.drawable.ic_match).setContentTitle(lang.text("Match sensor measurement"))
            .setContentText(lang.text("Keep Score · tap to return")).setContentIntent(open)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE).setCategory("workout").setOnlyAlertOnce(true).setSilent(true).setOngoing(true)
            .addAction(R.drawable.ic_match,lang.text("End sensor measurement"),stop);
        new OngoingActivity.Builder(this,NOTIFICATION,notification).setStaticIcon(R.drawable.ic_match).setTouchIntent(open)
            .setStatus(Status.forPart(new Status.TextPart(lang.text("Match sensor measurement")))).build().apply(this);
        return notification.build();
    }
    private void captureChanged(){if(currentId!=null&&!pilot.isBusy())finishService();}
    private void finishService(){
        currentId=null;pilot.removeObserver(changed);stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();
    }
    @Override public void onTaskRemoved(Intent rootIntent){if(currentId!=null)pilot.stop(true);super.onTaskRemoved(rootIntent);}
    @Override public void onDestroy(){
        pilot.removeObserver(changed);
        if(currentId!=null)pilot.stop(true);
        currentId=null;
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }
}
