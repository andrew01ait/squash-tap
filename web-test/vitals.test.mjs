import test from 'node:test';
import assert from 'node:assert/strict';
import {InsightNode} from './insight-dom.mjs';
import {vitalsFromSnapshot,freshLiveIntensity,LIVE_INTENSITY_MAX_AGE_MS} from '../public/vitals-data.mjs';
import {renderMatchVitals,renderVitalsInsights,summarizeVitals,matchVitalsBaseline,estimatedKm} from '../public/journal-vitals.mjs';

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
  assert.equal(box.querySelector('details.vitals-recent').open,false);
  box.querySelector('details').open=true;
  box.querySelector('details.vitals-recent').open=true;
  renderVitalsInsights(box,{rows,reports,onMatch:id=>taps.push(id)});
  assert.equal(box.querySelector('details.vitals-recent').open,true);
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
function row(id,day,{hour='12',sport='squash',mode='singles'}={}){
  const values=['3',id,day,'1'];
  if(hour!==null){values[7]=day+'T'+hour+':00:00Z';values[9]='UTC';}
  values[24]=sport;values[25]=mode;
  return values;
}
test('match baseline uses prior matches only, in the same sport and mode, and an independent count per metric',()=>{
  const current=row('match','2026-12-15',{hour:'15'});
  const before=row('before','2026-12-15',{hour:'13'});
  const ambiguous=row('unknown-time','2026-12-15',{hour:null});
  const after=row('after','2026-12-15',{hour:'16'});
  const differentSport=row('tennis','2026-12-14',{sport:'tennis'});
  const doubles=row('doubles','2026-12-14',{mode:'doubles'});
  const older=row('older','2026-12-14');
  const cohort=[current,before,ambiguous,after,differentSport,doubles,older];
  const known=new Map(cohort.map(match=>[match[1],{avgBpm:280,kcal:200}]));
  known.set('before',{avgBpm:100,steps:0});
  known.set('older',{avgBpm:120,steps:2000,kcal:250});
  const result=matchVitalsBaseline(current,known.get('match'),cohort,known);
  assert.deepEqual(result.avgBpm,{count:2,average:110});
  assert.deepEqual(result.steps,{count:2,average:1000});
  assert.deepEqual(result.distance,{count:2,average:.7});
  assert.deepEqual(result.kcal,{count:1,average:250});
  assert.equal(result.rating,null);
  assert.ok(Math.abs(estimatedKm(1163)-.8141)<1e-10);
  assert.equal(estimatedKm(0),0);
  assert.equal(estimatedKm(undefined),null);
});
test('journal fallback follows a personal pulse-only range from at least five of the last ten comparable matches',()=>{
  const current=row('current','2026-12-15');
  const history=Array.from({length:12},(_,i)=>row('old-'+i,'2026-12-'+String(i+1).padStart(2,'0')));
  const samples=new Map(history.map((match,i)=>[match[1],{avgBpm:i<2?240:140}]));
  const level=bpm=>matchVitalsBaseline(current,{avgBpm:bpm,steps:100000,kcal:9999},history,samples).rating;
  assert.deepEqual(level(145),{level:'above',source:'fromJournal',count:10});
  assert.equal(level(142).level,'typical');
  assert.equal(level(136).level,'below');
  assert.equal(matchVitalsBaseline(current,{avgBpm:150},history.slice(-4),samples).rating,null);
  assert.equal(matchVitalsBaseline(current,{steps:15000},history,samples).rating,null);
  assert.deepEqual(matchVitalsBaseline(current,{avgBpm:150,intensity:'below'},history,samples).rating,{level:'below',source:'onWatch'});
});
test('unmeasured matches do not displace measured matches from the baseline window',()=>{
  const current=row('current','2026-12-15');
  const earlier=row('earlier','2026-12-01');
  const gaps=Array.from({length:11},(_,i)=>row('gap-'+i,'2026-12-'+String(i+2).padStart(2,'0')));
  const result=matchVitalsBaseline(current,{avgBpm:145},[earlier,...gaps],new Map([['earlier',{avgBpm:140}]]));
  assert.deepEqual(result.avgBpm,{count:1,average:140});
});
test('match detail renders visual comparison, approximate km, rating and no unrelated person or hidden trace',()=>{
  globalThis.document={createElement:tag=>new InsightNode(tag)};
  const box=new InsightNode('div');
  const current=row('current','2026-12-15'), earlier=row('earlier','2026-12-14');
  const report={avgBpm:147,steps:1163,kcal:271,intensity:'typical'};
  renderMatchVitals(box,report,{row:current,rows:[current,earlier],reports:new Map([['earlier',{avgBpm:130,steps:1000}]])});
  assert.match(box.textContent,/This match 147 bpm/);
  assert.match(box.textContent,/Your avg\. · 1 prior 130 bpm/);
  assert.match(box.textContent,/≈ 0\.81 km/);
  assert.match(box.textContent,/≈ 0\.70 km/);
  assert.match(box.textContent,/Watch rating/);
  assert.match(box.textContent,/No earlier match with this reading/);
  assert.doesNotMatch(box.textContent,/PRIVATE/);
  const meters=box.querySelectorAll('meter');
  assert.equal(meters.length,7);
  assert.ok(meters.every(meter=>meter.attributes['aria-hidden']==='true'&&meter.value<=100));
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
