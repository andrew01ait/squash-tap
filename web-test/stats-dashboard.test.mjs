import test from 'node:test';
import assert from 'node:assert/strict';
import {InsightNode} from './insight-dom.mjs';
import {paintDashboard,recentWindows} from '../public/stats-dashboard.mjs';

const games=Array.from({length:20},(_,i)=>['1','m'+i,'2026-12-'+String(i+1).padStart(2,'0'),String(i+1),'op','Rival','3','','','','',i%3?'2':'0',i%3?'0':'2','11','5','11','5','','','','','','']);
test('dashboard windows compare saved matches in chronological groups without overlap',()=>{
  const {latest,previous}=recentWindows(games);
  assert.deepEqual(latest.map(x=>x[1]),['m19','m18','m17','m16','m15','m14','m13','m12','m11','m10']);
  assert.deepEqual(previous.map(x=>x[1]),['m9','m8','m7','m6','m5','m4','m3','m2','m1','m0']);
});
test('dashboard visually distinguishes no result, a true zero, and an incomplete comparison',()=>{
  const doc=globalThis.document;globalThis.document={createElement:tag=>new InsightNode(tag),createElementNS:(_,tag)=>new InsightNode(tag)};
  try{
    const view=new InsightNode('section');
    paintDashboard(view,{rows:[],formRows:[],scope:'Squash'});
    assert.match(view.textContent,/— *Win rate/);
    assert.equal(view.all().filter(n=>n.tag==='circle').length,1);
    paintDashboard(view,{rows:[games[0]],formRows:[games[0]],scope:'Squash'});
    assert.match(view.textContent,/0% *Win rate/);
    assert.match(view.textContent,/Compare after 20 matches/);
    assert.equal(view.querySelectorAll('.dash-tiles').length,1);
    assert.equal(view.querySelector('.dash-tiles').attributes['aria-label'],'Wins: 0. Losses: 1.');
    paintDashboard(view,{rows:games,formRows:games,scope:'Squash',averageSeconds:1272,timedCount:12});
    assert.equal(view.querySelectorAll('.dash-tiles').length,2);
    assert.match(view.textContent,/percentage points/);
    assert.match(view.textContent,/Avg\. match time/);
    assert.match(view.textContent,/21 min 12 s/);
    assert.match(view.textContent,/12 of 20 timed/);
  }finally{if(doc===undefined)delete globalThis.document;else globalThis.document=doc;}
});
