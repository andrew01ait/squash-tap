import test from 'node:test';
import assert from 'node:assert/strict';
import {cleanVitalTimeline,cleanAudienceChart} from '../public/vital-charts.mjs';
import {vitalsFromSnapshot} from '../public/vitals-data.mjs';
const timeline={schema:1,minutes:3,rows:[[0,130,20,3.2],[2,150,null,5]],ends:[[0,2]]};
test('chart data allowlist preserves gaps and drops raw data',()=>{
 assert.deepEqual(cleanVitalTimeline({...timeline,rawSamples:[1,2],captureTimes:[1,2]}),timeline);
 for(const input of [{...timeline,minutes:361},{...timeline,rows:[[0,900,20,3]]},{...timeline,rows:[[1,130,1,null],[1,150,1,3]]},{...timeline,rows:[[0,null,null,null]]},{...timeline,rows:[[0,130,1,12.34]]}])assert.equal(cleanVitalTimeline(input),null);
});
test('private permission cannot be inferred from legacy summary or unrelated match',()=>{
 const reports={me:{avgBpm:145,timeline},other:{avgBpm:125,timeline}};
 const selected=[['1','me']];
 assert.equal(vitalsFromSnapshot(reports,selected).get('me').timeline,undefined);
 const allowed=vitalsFromSnapshot(reports,selected,true);assert.deepEqual(allowed.get('me').timeline,timeline);assert.equal(allowed.has('other'),false);
});
test('public charts require appropriate phase, fresh measurement and explicitly separate chart payload',()=>{
 const now=Date.now(),observedMinute=Math.floor(now/60000);
 const frame={phase:'playing',matchVitals:{me:{timeline}},vitalIntensity:{level:'above'}};
 assert.equal(cleanAudienceChart(frame,now),null);
 const shared={...frame,vitalChart:{observedMinute,timeline}};
 assert.deepEqual(cleanAudienceChart(shared,now),{observedMinute,timeline});
 assert.equal(cleanAudienceChart({...shared,phase:'ready'},now),null);
 assert.equal(cleanAudienceChart({...shared,phase:'discarded'},now),null);
 assert.equal(cleanAudienceChart(shared,now+180000),null);
 assert.deepEqual(cleanAudienceChart({...shared,phase:'finished'},now+180000),{observedMinute,timeline});
});
