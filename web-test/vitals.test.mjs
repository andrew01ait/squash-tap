import test from 'node:test';
import assert from 'node:assert/strict';
import {InsightNode} from './insight-dom.mjs';
import {vitalsFromSnapshot,freshLiveIntensity,LIVE_INTENSITY_MAX_AGE_MS} from '../public/vitals-data.mjs';
import {renderMatchVitals,renderVitalsInsights,summarizeVitals} from '../public/journal-vitals.mjs';

const rows=[['1','a','2026-12-01','1'],['1','b','2026-12-02','2'],['1','c','2026-12-03','1']];
const reports=vitalsFromSnapshot({
  a:{avgBpm:120,minBpm:88,maxBpm:143, steps:0, kcal:30, intensity:'below', rawTrace:'PRIVATE'},
  b:{avgBpm:140,intensity:'above'},
  c:{steps:3.1,kcal:'10',avgBpm:280,minBpm:110,maxBpm:175,intensity:'other'},
  outsider:{avgBpm:200},
},rows);

test('private summaries scope to transferred match IDs and isolate malformed optional fields',()=>{
  assert.deepEqual([...reports],[
    ['a',{avgBpm:120,minBpm:88,maxBpm:143,steps:0,kcal:30,intensity:'below'}],
    ['b',{avgBpm:140,intensity:'above'}],
  ]);
  assert.equal(vitalsFromSnapshot(null,rows).size,0);
  assert.equal(vitalsFromSnapshot([],rows).size,0);
  assert.equal(vitalsFromSnapshot({a:{activeSeconds:23}},rows).size,0);
});
test('private stats preserve genuine zero, average only measured scoped matches and track metric coverage',()=>{
  const data=summarizeVitals(rows,reports);
  assert.equal(data.measured.length,2);
  assert.deepEqual(data.avgBpm,{count:2,average:130});
  assert.deepEqual(data.steps,{count:1,average:0});
  assert.deepEqual(data.kcal,{count:1,average:30});
  assert.deepEqual(data.intensity,{below:1,typical:0,above:1});
  assert.deepEqual(summarizeVitals([rows[1]],reports).steps,{count:0,average:null});
});
test('private disclosure and match drilldown use the scoped data and do not display absent metrics',()=>{
  globalThis.document={createElement:tag=>new InsightNode(tag)};
  const box=new InsightNode('div'), taps=[];
  renderVitalsInsights(box,{rows,reports,onMatch:id=>taps.push(id)});
  assert.match(box.textContent,/2 of 3 matches with vitals/);
  assert.match(box.textContent,/130 bpm/);
  assert.match(box.textContent,/0 1 of 3 matches/);
  assert.equal(box.querySelector('details').open,false);
  box.querySelector('details').open=true;
  const buttons=box.querySelectorAll('button.vitals-match');
  assert.equal(buttons.length,2);
  buttons[0].listeners.click();
  assert.deepEqual(taps,['b']);
  renderVitalsInsights(box,{rows:[rows[2]],reports});
  assert.equal(box.querySelector('details').open,true);
  assert.match(box.textContent,/No vitals in this selection/);
  renderMatchVitals(box,reports.get('b'));
  assert.match(box.textContent,/140 bpm/);
  assert.doesNotMatch(box.textContent,/Steps|kcal|PRIVATE/);
  renderVitalsInsights(box,{rows,reports:new Map()});
  assert.equal(box.children.length,0);
});
test('audience intensity must be categorical, current and playing; unrelated score timestamps cannot refresh it',()=>{
  const now=Date.UTC(2026,11,9,16,30), sampledAtMs=now-3000;
  const frame={phase:'playing',updatedAt:now,vitalIntensity:{level:'typical',sampledAtMs}};
  assert.deepEqual(freshLiveIntensity(frame,now),{level:'typical',expiresAtMs:sampledAtMs+LIVE_INTENSITY_MAX_AGE_MS});
  for(const phase of ['ready','paused','interval','finished','discarded'])assert.equal(freshLiveIntensity({...frame,phase},now),null);
  for(const vitalIntensity of [undefined,{},120,{level:'high',sampledAtMs},{level:'above',sampledAtMs:now+1},{level:'above',sampledAtMs,avgBpm:120}])
    assert.equal(freshLiveIntensity({...frame,vitalIntensity},now),null);
  assert.equal(freshLiveIntensity({...frame,updatedAt:now+9000},sampledAtMs+LIVE_INTENSITY_MAX_AGE_MS),null);
});
