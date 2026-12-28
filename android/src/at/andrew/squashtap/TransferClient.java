package at.andrew.squashtap;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Foreground, explicit HTTPS actions only. No scheduler, retry loop or persistent credentials. */
final class TransferClient {
    static final class Session {
        final String id,key,owner,guest;long expiresAt;
        final Set<String> sharedResults = new HashSet<>();
        boolean includesNotes, includesVitals, includesVitalCharts;
        Session(){id=UUID.randomUUID().toString().replace("-","");key=TransferCrypto.random(32);owner=TransferCrypto.random(32);guest=TransferCrypto.random(32);}
        String link(){return BuildConfig.SITE_URL+"/transfer.html#id="+id+"&p="+guest+"&k="+key;}
        boolean expired(){return System.currentTimeMillis()>=expiresAt;}
    }
    static String base(MatchBook book,OpponentDirectory opponents){return TransferCrypto.fingerprint(opponents.encode()+"|"+book.current().id());}
    static JSONArray catalog(OpponentDirectory directory)throws Exception{
        JSONArray out=new JSONArray();for(OpponentDirectory.Entry e:directory.list(true))out.put(new JSONObject().put("id",e.id).put("name",e.name).put("archived",e.archived));return out;
    }
    static JSONObject snapshot(Session session,MatchBook book,OpponentDirectory directory,List<MatchResult> selected)throws Exception{
        return snapshot(session,book,directory,selected,false);
    }
    static JSONObject snapshot(Session session,MatchBook book,OpponentDirectory directory,List<MatchResult> selected,boolean includeNotes)throws Exception{
        return snapshot(session,book,directory,selected,includeNotes,null);
    }
    static JSONObject snapshot(Session session,MatchBook book,OpponentDirectory directory,List<MatchResult> selected,boolean includeNotes,JSONObject matchVitals)throws Exception{
        session.sharedResults.clear();
        session.includesVitals=false;session.includesVitalCharts=false;
        for (MatchResult result : selected) session.sharedResults.add(result.id);
        session.includesNotes=includeNotes;
        JSONObject snapshot=new JSONObject().put("schema",1).put("sessionId",session.id).put("baseDirectory",base(book,directory))
            .put("currentMatchId",book.current().id()).put("currentMatchComplete",book.current().complete()).put("supportsResultEdits",true).put("supportsMultisport",true).put("supportsPickleball",true).put("supportsYourName",true).put("supportsFullBackup",true).put("supportsRetirement",true).put("totalResults",book.count()).put("currentOpponentId",directory.opponentId(book.current().id())).put("opponents",catalogSports(directory,book)).put("csv",MatchCsv.export(selected,directory));
        if(includeNotes){
            JSONObject notes=new JSONObject();
            for(MatchResult result:selected){
                MatchNotes value=book.notes(result.id);
                if(!value.isEmpty())notes.put(result.id,new JSONObject().put("text",value.text).put("team","").put("event",value.event));
            }
            snapshot.put("matchNotes",notes);
            JSONObject replay=pointReplay(selected);
            if(replay!=null)snapshot.put("pointReplay",replay);
            if(matchVitals!=null){
                JSONObject scoped=new JSONObject();boolean chartOffer=false;int chartCount=0,chartBudget=VitalChartSharing.MAX_JOURNAL_CHART_BYTES;
                for(MatchResult result:selected){
                    if(scoped.length()>=VitalSharing.MAX_REPORTS)break;
                    JSONObject summary=VitalSharing.journalFields(matchVitals.optJSONObject(result.id));
                    JSONObject timeline=summary.optJSONObject("timeline");
                    chartOffer|=timeline!=null||summary.has("timelineOmitted")||summary.has("timelineUnavailable");
                    if(timeline!=null){
                        int bytes=timeline.toString().length()+20;
                        if(chartCount>=VitalChartSharing.MAX_JOURNAL_CHARTS||bytes>chartBudget){
                            summary.remove("timeline");summary.put("timelineOmitted",true);
                        }else {chartCount++;chartBudget-=bytes;session.includesVitalCharts=true;}
                    }
                    if(summary.length()>0)scoped.put(result.id,summary);
                }
                if(scoped.length()>0){snapshot.put("matchVitals",scoped);session.includesVitals=true;if(chartOffer)snapshot.put("vitalChartConsent",true);}
            }
        }
        return snapshot;
    }
    // Optional private-journal metadata only. Cap encoded size and keep whole recorded games.
    private static JSONObject pointReplay(List<MatchResult> selected)throws JSONException{
        int budget=64*1024-32;
        JSONObject matches=new JSONObject();
        for(MatchResult match:selected){
            if(matches.length()>=128||budget<64)break;
            if(!match.hasRecordedRallies())continue;
            JSONArray games=new JSONArray();boolean any=false;
            int available=budget-match.id.length()-8-match.gameCount()*6;
            for(int i=0;i<match.gameCount();i++){
                ScoreState state=match.recordedReplayGame(i);
                if(state==null||state.rallyHistory().length()>available){games.put(JSONObject.NULL);continue;}
                JSONObject game=new JSONObject().put("rallies",state.rallyHistory());
                if(match.format.pickleball())game.put("first",state.pickleFirst()).put("other",state.pickleOther());
                int size=game.toString().length();
                if(size>available){games.put(JSONObject.NULL);continue;}
                games.put(game);available-=size;any=true;
            }
            if(any){matches.put(match.id,games);budget=available;}
        }
        return matches.length()==0?null:new JSONObject().put("schema",1).put("matches",matches);
    }
    static JSONArray catalogSports(OpponentDirectory directory,MatchBook book)throws Exception{JSONArray out=catalog(directory);for(int i=0;i<out.length();i++){JSONObject e=out.getJSONObject(i);e.put("sports",new JSONArray(directory.sportsFor(e.getString("id"),book.newestFirst())));}return out;}
    static Session create(MatchBook book,OpponentDirectory directory,List<MatchResult> selected)throws Exception{return create(book,directory,selected,book.current().format().sport);}
    static Session create(MatchBook book,OpponentDirectory directory,List<MatchResult> selected,String sport)throws Exception{
        return create(book,directory,selected,sport,"",null);
    }
    static Session create(MatchBook book,OpponentDirectory directory,List<MatchResult> selected,String sport,String myName,String backup)throws Exception{
        return create(book,directory,selected,sport,myName,backup,false);
    }
    static Session create(MatchBook book,OpponentDirectory directory,List<MatchResult> selected,String sport,String myName,String backup,boolean includeNotes)throws Exception{
        return create(book,directory,selected,sport,myName,backup,includeNotes,null);
    }
    static Session create(MatchBook book,OpponentDirectory directory,List<MatchResult> selected,String sport,String myName,String backup,boolean includeNotes,JSONObject matchVitals)throws Exception{
        Session session=new Session();JSONObject payload=snapshot(session,book,directory,selected,includeNotes,backup==null?matchVitals:null).put("selectedSport",sport).put("myName",myName);
        if(backup!=null)payload.put("fullBackup",backup);
        String cipher;
        try{cipher=sealSnapshot(session,payload,backup!=null);}
        catch(IllegalArgumentException ex){
            if(!payload.has("pointReplay")||!"Transfer is too large. Nothing was omitted.".equals(ex.getMessage()))throw ex;
            payload.remove("pointReplay");cipher=sealSnapshot(session,payload,backup!=null);
        }
        JSONObject body=new JSONObject().put("id",session.id).put("ownerToken",session.owner).put("guestToken",session.guest).put("cipher",cipher);
        if(includeNotes)body.put("journal",true);
        JSONObject reply=request("POST","",null,body);
        session.expiresAt=reply.getLong("expiresAt");return session;
    }
    private static String sealSnapshot(Session session,JSONObject payload,boolean backup)throws Exception{
        return backup?TransferCrypto.sealBackup(session.id,"out",session.key,payload.toString()):TransferCrypto.seal(session.id,"out",session.key,payload.toString());
    }
    static JSONObject receive(Session session)throws Exception{
        if(session.expired())throw new IllegalArgumentException("This transfer expired. Start a new one.");
        JSONObject reply=request("GET","/"+session.id+"/incoming",session.owner,null);
        JSONObject payload=new JSONObject(TransferCrypto.open(session.id,"in",session.key,reply.getString("cipher")));
        if(payload.getInt("schema")!=1||!payload.getString("sessionId").equals(session.id))throw new IllegalArgumentException("Invalid transfer context");return payload;
    }
    static MatchCsv.Plan preview(JSONObject payload,MatchBook book,OpponentDirectory directory,Set<String> sharedResults)throws Exception{
        return preview(payload,book,directory,sharedResults,false);
    }
    static MatchCsv.Plan preview(JSONObject payload,MatchBook book,OpponentDirectory directory,Session session)throws Exception{
        return preview(payload,book,directory,session.sharedResults,session.includesNotes);
    }
    private static MatchCsv.Plan preview(JSONObject payload,MatchBook book,OpponentDirectory directory,Set<String> sharedResults,boolean includeNotes)throws Exception{
        if(!payload.getString("baseDirectory").equals(base(book,directory))||!payload.getString("currentMatchId").equals(book.current().id()))throw new IllegalArgumentException("Opponents or the current match changed. Start a fresh phone transfer.");
        JSONArray catalog=payload.getJSONArray("opponents");if(catalog.length()>OpponentDirectory.MAX_OPPONENTS)throw new IllegalArgumentException("Too many opponents");
        List<OpponentDirectory.Entry> entries=new ArrayList<>();for(int i=0;i<catalog.length();i++){JSONObject e=catalog.getJSONObject(i);entries.add(new OpponentDirectory.Entry(e.getString("id"),e.getString("name"),e.getBoolean("archived")));}
        OpponentDirectory modified=OpponentDirectory.decode(directory.encode());modified.replaceCatalog(entries);
        String id=Boolean.TRUE.equals(payload.opt("changeCurrentOpponent"))?payload.getString("currentOpponentId"):directory.opponentId(book.current().id());OpponentDirectory.Entry entry=modified.get(id);
        if(!id.isEmpty()&&(entry==null||entry.archived&&!directory.opponentId(book.current().id()).equals(id)))throw new IllegalArgumentException("Choose a saved opponent or No name");
        modified.assignTeam(book.current().id(),id,modified.roleId(book.current().id(),1),modified.roleId(book.current().id(),2));
        String csv = payload.getString("csv");
        MatchCsv.Plan plan = MatchCsv.plan(book, modified, csv.isEmpty() ? Collections.emptyList() : MatchCsv.parse(csv));
        if (payload.has("resultEdits")) {
            JSONObject edits = payload.getJSONObject("resultEdits");
            List<MatchCsv.Row> before = MatchCsv.parse(edits.getString("before"));
            for (MatchCsv.Row row : before) if (!sharedResults.contains(row.result.id))
                throw new IllegalArgumentException("This match was not included in the phone link.");
            MatchCsv.correct(plan, book, directory, before, MatchCsv.parse(edits.getString("after")));
            if (Boolean.TRUE.equals(payload.opt("changeCurrentOpponent")) && !id.equals(plan.directory.opponentId(book.current().id())))
                throw new IllegalArgumentException("Two different opponents were chosen for the same match");
        }
        if(payload.has("matchNoteEdits")){
            if(!includeNotes)throw new IllegalArgumentException("Open the phone journal from Results to edit match notes.");
            applyNoteEdits(plan,book,payload.getJSONArray("matchNoteEdits"),sharedResults);
        }
        return plan;
    }
    private static void applyNoteEdits(MatchCsv.Plan plan,MatchBook book,JSONArray edits,Set<String> sharedResults)throws Exception{
        if(edits.length()>sharedResults.size())throw new IllegalArgumentException("Too many match note edits.");
        Set<String> ids=new HashSet<>();
        Map<String,MatchNotes> updates=new LinkedHashMap<>();
        for(int i=0;i<edits.length();i++){
            JSONObject edit=edits.getJSONObject(i);
            String id=edit.getString("id");
            if(!sharedResults.contains(id)||!ids.add(id)||book.result(id)==null)
                throw new IllegalArgumentException("This match was not included in the phone link.");
            MatchNotes previous=readNotes(edit.getJSONObject("before"));
            if(!book.notes(id).equals(previous))
                throw new IllegalArgumentException("Match notes changed. Open a new phone link.");
            MatchNotes updated=readNotes(edit.getJSONObject("after"));
            if(!previous.equals(updated))updates.put(id,updated);
        }
        for(String id:updates.keySet())plan.book.setNotes(id,MatchNotes.EMPTY);
        for(Map.Entry<String,MatchNotes> update:updates.entrySet()){
            plan.book.setNotes(update.getKey(),update.getValue());
            plan.noteEditedIds.add(update.getKey());
        }
    }
    private static MatchNotes readNotes(JSONObject value)throws JSONException{
        Object text=value.get("text"),event=value.get("event");
        if(!(text instanceof String)||!(event instanceof String))
            throw new IllegalArgumentException("Use plain text for match notes.");
        return new MatchNotes((String)text,(String)event);
    }
    static void end(Session session)throws Exception{request("DELETE","/"+session.id,session.owner,null);}
    private static JSONObject request(String method,String path,String token,JSONObject body)throws Exception{
        if(!path.matches("(?:/[a-f0-9]{32}(?:/incoming)?)?"))throw new IllegalArgumentException("Invalid transfer path");
        HttpURLConnection connection=(HttpURLConnection)new URL(BuildConfig.SITE_URL+"/api/transfer"+path).openConnection();
        connection.setInstanceFollowRedirects(false);connection.setConnectTimeout(12000);connection.setReadTimeout(20000);connection.setRequestMethod(method);connection.setRequestProperty("Accept","application/json");connection.setRequestProperty("Cache-Control","no-store");if(token!=null)connection.setRequestProperty("Authorization","Bearer "+token);
        try{
            if(body!=null){byte[] bytes=body.toString().getBytes(StandardCharsets.UTF_8);if(bytes.length>6000600)throw new IllegalArgumentException("Transfer is too large. Nothing was omitted.");connection.setRequestProperty("Content-Type","application/json");connection.setDoOutput(true);connection.setFixedLengthStreamingMode(bytes.length);try(OutputStream out=connection.getOutputStream()){out.write(bytes);}}
            int code=connection.getResponseCode();if(code>=300&&code<400)throw new IOException("The transfer website redirected unexpectedly");InputStream stream=code>=200&&code<300?connection.getInputStream():connection.getErrorStream();if(stream==null)throw new IOException("Transfer service returned "+code);
            ByteArrayOutputStream out=new ByteArrayOutputStream();try(InputStream in=stream){byte[] buffer=new byte[8192];int n;while((n=in.read(buffer))!=-1){if(out.size()+n>6000600)throw new IOException("Transfer response is too large");out.write(buffer,0,n);}}
            JSONObject reply=new JSONObject(new String(out.toByteArray(),StandardCharsets.UTF_8));if(code<200||code>=300)throw new IOException(reply.optString("error","Transfer failed ("+code+")"));return reply;
        }finally{connection.disconnect();}
    }
}
