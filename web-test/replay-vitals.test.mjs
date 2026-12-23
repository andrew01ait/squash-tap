import test from 'node:test';
import assert from 'node:assert/strict';
import {approximateReplayMinute,replayMinuteReading,replayPulseLevel} from '../public/replay-vitals.mjs';
import {matchVitalsBaseline} from '../public/journal-vitals.mjs';
const timeline={schema:1,minutes:20,rows:[[0,100,10,2],[5,140,30,4],[12,160,null,7],[19,130,0,1.5]],ends:[[0,6],[1,15],[2,19]]};
test('cursor respects measured rounded set end anchors and never advances time from actual point timestamps',()=>{
 assert.equal(approximateReplayMinute(timeline,3,0,0),0);
 assert.equal(approximateReplayMinute(timeline,3,0,1),6);
 assert.equal(approximateReplayMinute(timeline,3,1,0),6);
 assert.equal(approximateReplayMinute(timeline,3,1,1),15);
 assert.equal(approximateReplayMinute(timeline,3,2,1),19);
 assert.equal(approximateReplayMinute(timeline,3,0,.5),3);
 assert.equal(approximateReplayMinute(timeline,3,0,NaN),null);
});
test('fallback uses recorded timeline bounds and nearby measured anchors, even across a skipped game',()=>{
 const partial={...timeline,ends:[[0,6],[2,19]]};
 assert.equal(approximateReplayMinute(partial,3,2,0),12.5);
 assert.equal(approximateReplayMinute({...timeline,ends:[]},2,0,1),10);
 const zero={...timeline,ends:[[0,0],[1,15]]};
 assert.equal(approximateReplayMinute(zero,3,0,.5),0);
});
test('readout uses exact observed minute bucket, missing gaps never get carry-forward values',()=>{
 assert.deepEqual(replayMinuteReading(timeline,5.75),{minute:5,row:[5,140,30,4]});
 assert.deepEqual(replayMinuteReading(timeline,6),{minute:6,row:null});
 assert.deepEqual(replayMinuteReading(timeline,19.5),{minute:19,row:[19,130,0,1.5]});
 assert.deepEqual(replayMinuteReading(timeline,20),{minute:19,row:[19,130,0,1.5]});
});
test('pulse labels require existing personal range based on at least 5 prior comparable matches',()=>{
 assert.equal(replayPulseLevel(90,{low:110,high:150,count:5}),'below');
 assert.equal(replayPulseLevel(110,{low:110,high:150,count:5}),'typical');
 assert.equal(replayPulseLevel(160,{low:110,high:150,count:5}),'above');
 assert.equal(replayPulseLevel(null,{low:110,high:150,count:5}),null);
 assert.equal(replayPulseLevel(160,{low:110,high:150,count:4}),null);
 const row=(id,date)=>{const a=Array(36).fill('');a[0]='1';a[1]=id;a[2]=date;a[7]=date+'T12:00:00Z';a[8]=date+'T12:20:00Z';a[9]='UTC';return a;};
 const latest=row('latest','2026-12-10');
 const rows=[latest,...Array.from({length:5},(_,i)=>row('previous'+i,'2026-12-0'+(i+1)))];
 const reports=new Map(rows.map((r,i)=>[r[1],{avgBpm:120+i*5,intensity:'above'}]));
 const result=matchVitalsBaseline(latest,reports.get('latest'),rows,reports);
 assert.equal(result.pulseRange.count,5);
 assert.equal(result.rating.source,'onWatch');
 assert.equal(matchVitalsBaseline(latest,reports.get('latest'),rows.slice(0,-1),reports).pulseRange,null);
});
