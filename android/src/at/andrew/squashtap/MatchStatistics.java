package at.andrew.squashtap;

import java.util.Objects;

/** Derived, read-only Me totals from saved completed results; never persists a second counter. */
public final class MatchStatistics {
    public final long matchesWon,matchesLost,setsWon,setsLost,pointsFor,pointsAgainst;
    public long gamesFor,gamesAgainst,unknownPointMatches;
    public long nestedSetsWon,nestedSetsLost,flatGamesWon,flatGamesLost,nestedMatches,knownPointSegments,timedMatches;
    private long timedMillis;
    private MatchStatistics(long wins,long losses,long setsFor,long setsAgainst,long pointsFor,long pointsAgainst){
        this.matchesWon=wins;this.matchesLost=losses;this.setsWon=setsFor;this.setsLost=setsAgainst;
        this.pointsFor=pointsFor;this.pointsAgainst=pointsAgainst;
    }
    public static MatchStatistics from(Iterable<MatchResult> results){
        long wins=0,losses=0,setsFor=0,setsAgainst=0,pointsFor=0,pointsAgainst=0,gamesFor=0,gamesAgainst=0,unknown=0;
        long nestedWon=0,nestedLost=0,nestedCount=0,flatWon=0,flatLost=0,known=0,timed=0,millis=0;
        for(MatchResult result:Objects.requireNonNull(results)){
            if(result.winner()==0)wins++;else losses++;
            setsFor+=result.gamesWon(0);setsAgainst+=result.gamesWon(1);
            if(result.format.nested()){nestedCount++;nestedWon+=result.gamesWon(0);nestedLost+=result.gamesWon(1);}
            else{flatWon+=result.gamesWon(0);flatLost+=result.gamesWon(1);}
            long duration=result.durationMillis(),maxDuration=("tennis".equals(result.format.sport)?8:4)*3_600_000L;
            if(duration>=0&&duration<=maxDuration){timed++;millis+=duration;}
            boolean missing=false;for(int game=0;game<result.gameCount();game++){
                if(result.rallyPoints(game,0)>=0&&result.rallyPoints(game,1)>=0){known++;pointsFor+=result.rallyPoints(game,0);pointsAgainst+=result.rallyPoints(game,1);}else missing=true;
                if(result.format.nested()&&!result.isMatchTie(game)){gamesFor+=result.points(game,0);gamesAgainst+=result.points(game,1);}
            }if(missing)unknown++;
        }
        MatchStatistics totals=new MatchStatistics(wins,losses,setsFor,setsAgainst,pointsFor,pointsAgainst);totals.gamesFor=gamesFor;totals.gamesAgainst=gamesAgainst;totals.unknownPointMatches=unknown;
        totals.nestedMatches=nestedCount;totals.nestedSetsWon=nestedWon;totals.nestedSetsLost=nestedLost;totals.flatGamesWon=flatWon;totals.flatGamesLost=flatLost;
        totals.knownPointSegments=known;totals.timedMatches=timed;totals.timedMillis=millis;
        return totals;
    }
    public long averageDurationSeconds(){return timedMatches==0?-1:Math.round(timedMillis/1000.0/timedMatches);}
    public long matchesPlayed(){return matchesWon+matchesLost;}
    public long setsPlayed(){return setsWon+setsLost;}
    public long pointsPlayed(){return pointsFor+pointsAgainst;}
    public long matchBalance(){return matchesWon-matchesLost;}
    public long setBalance(){return setsWon-setsLost;}
    public long pointBalance(){return pointsFor-pointsAgainst;}
    public double matchWinRate(){return matchesPlayed()==0?0:100.0*matchesWon/matchesPlayed();}
}
