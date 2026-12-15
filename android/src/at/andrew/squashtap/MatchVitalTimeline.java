package at.andrew.squashtap;

import java.util.Collections;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

/** Local display rules for recorded match vitals. Never invent a period end or missing reading. */
final class MatchVitalTimeline {
    static boolean comparable(MatchSensorSummary part) {
        return part != null && part.reliable();
    }

    /** Highest reliable average only when at least two periods can be compared and there is no tie. */
    static int highestAverage(Map<Integer, MatchSensorSummary> periods, int count) {
        int compared=0, highest=-1, winner=-1;
        for(int i=0;i<count;i++){
            MatchSensorSummary part=periods.get(i);
            if(!comparable(part))continue;
            compared++;
            if(part.average>highest){highest=part.average;winner=i;}
            else if(part.average==highest)winner=-1;
        }
        return compared>=2?winner:-1;
    }

    static String encodeEnds(SortedMap<Integer,Long> ends) {
        StringBuilder text=new StringBuilder("ends=");
        for(Map.Entry<Integer,Long> end:ends.entrySet()){
            if(text.length()>5)text.append(',');
            text.append(end.getKey()).append(':').append(end.getValue());
        }
        return text.length()==5?"":text.toString();
    }

    static SortedMap<Integer,Long> parseEnds(String text,long duration) {
        SortedMap<Integer,Long> ends=new TreeMap<>();
        if(text==null||!text.startsWith("ends=")||text.length()>100)return Collections.unmodifiableSortedMap(ends);
        int lastIndex=-1;long lastMs=0;
        for(String row:text.substring(5).split(",",-1)){
            if(!row.matches("[0-6]:[0-9]{1,8}"))return Collections.emptySortedMap();
            int colon=row.indexOf(':');
            int index=Integer.parseInt(row.substring(0,colon));
            long ms=Long.parseLong(row.substring(colon+1));
            if(index<=lastIndex||ms<=lastMs||ms>duration)return Collections.emptySortedMap();
            ends.put(index,ms);lastIndex=index;lastMs=ms;
        }
        return Collections.unmodifiableSortedMap(ends);
    }
}
