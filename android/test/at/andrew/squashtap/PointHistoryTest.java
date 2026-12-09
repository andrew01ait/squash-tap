package at.andrew.squashtap;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.*;

public class PointHistoryTest {
    private MatchBook book(){
        return new MatchBook(new MatchState("live",3),Clock.fixed(Instant.parse("2026-12-09T17:00:00Z"),ZoneOffset.UTC));
    }
    private void score(MatchBook book,int side,int n){
        for(int i=0;i<n;i++)assertTrue(book.add(side));
    }
    @Test public void resumeUndoAndRematchKeepOnlyActualOrder(){
        MatchBook b=book();
        score(b,0,4);score(b,1,1);
        b=MatchBook.decode(b.encode());
        assertTrue(b.undo());score(b,0,7);assertTrue(b.nextGame());
        score(b,1,2);score(b,0,11);
        assertEquals(1,b.count());
        assertTrue(b.undo());assertNull(b.result("live"));
        assertTrue(b.add(0));assertEquals(1,b.count());
        b.newMatch("next",3);
        MatchResult r=MatchBook.decode(b.encode()).result("live");
        assertEquals("BBBBBBBBBBB",r.rallyHistory(0));
        assertEquals("RRBBBBBBBBBBB",r.rallyHistory(1));
        assertEquals(1,r.number);
    }
    @Test public void manualAndCsvResultsDoNotInventPointSequences(){
        MatchBook b=book();
        score(b,0,11);assertTrue(b.nextGame());assertTrue(b.enterCompletedSet(11,7));
        MatchResult r=MatchBook.decode(b.encode()).result("live");
        assertEquals("BBBBBBBBBBB",r.rallyHistory(0));
        assertNull(r.rallyHistory(1));
        MatchBook manual=book();
        manual.importResult(new MatchResult("manual","2026-12-07",1,3,new int[][]{{11,9},{12,10}}));
        assertTrue(manual.encode().startsWith("B4:"));
        assertNull(MatchBook.decode(manual.encode()).result("manual").rallyHistory(0));
    }
    @Test public void correctionInvalidatesOnlyChangedGameAndBackupKeepsRest(){
        MatchBook b=book();score(b,0,11);assertTrue(b.nextGame());score(b,1,2);score(b,0,11);
        MatchResult r=b.result("live");
        b.newMatch("next",3);
        b.correctResult(new MatchResult(r.id,r.date,r.number,r.bestOf,new int[][]{{11,1},{11,2}},
            r.startedAt,r.finishedAt,r.zoneId,r.retiredPlayer,r.format,null));
        String backup=BackupArchive.create(b,new OpponentDirectory(),Collections.emptyMap());
        b=BackupArchive.parse(backup).book;
        MatchResult corrected=b.result("live");
        assertEquals(1,corrected.points(0,1));
        assertNull(corrected.rallyHistory(0));
        assertEquals("RRBBBBBBBBBBB",corrected.rallyHistory(1));
    }
    @Test public void confirmedRemoteResultUsesTheSelectedPlayersSides(){
        MatchState shared=new MatchState("joined",3);
        for(int i=0;i<11;i++)assertTrue(shared.add(0));
        assertTrue(shared.nextGame());assertTrue(shared.add(1));
        for(int i=0;i<11;i++)assertTrue(shared.add(0));
        MatchBook b=book();
        MatchResult r=SharedResult.save(b,new OpponentDirectory(),shared,
            new String[]{"A","B","",""},0,0,"",1,false);
        assertEquals("RRRRRRRRRRR",r.rallyHistory(0));
        assertEquals("BRRRRRRRRRRR",MatchBook.decode(b.encode()).result("joined").rallyHistory(1));
        assertEquals(1,r.winner());
    }
    @Test public void pickleballRetainsNonScoringRalliesWithoutChangingScore(){
        MatchFormat f=MatchFormat.defaults("pickleball");
        MatchState game=new MatchState("pick",1,f);
        game.serving(0,1);
        assertTrue(game.add(1)); // A returner wins this rally and takes service, no point.
        assertEquals(0,game.game().red());
        for(int i=0;i<f.target;i++)assertTrue(game.add(1));
        MatchBook b=book();b.importResult(MatchResult.from(game,"2026-12-09",1));
        MatchResult r=MatchBook.decode(b.encode()).result("pick");
        assertEquals(f.target,r.points(0,1));
        assertEquals(f.target+1,r.rallyHistory(0).length());
    }
    @Test public void rejectsTruncatedPointHistory(){
        MatchBook b=book();score(b,0,11);assertTrue(b.nextGame());score(b,0,11);
        byte[] raw=Base64.getDecoder().decode(b.encode().substring(3));
        String broken="B7:"+Base64.getEncoder().encodeToString(java.util.Arrays.copyOf(raw,raw.length-1));
        assertThrows(IllegalArgumentException.class,()->MatchBook.decode(broken));
    }
}
