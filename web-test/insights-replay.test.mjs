import test from 'node:test';
import assert from 'node:assert/strict';
import {replaysFromSnapshot,renderReplay,replayPointGaps} from '../public/insights-replay.mjs';
import {traceRecordedGame} from '../public/referee-scoring.mjs';
import {rowRules} from '../public/sports.mjs';
import {InsightNode} from './insight-dom.mjs';

function row(id, first, second, spec) {
  const r=Array(36).fill('');
  r[0]=spec?'3':'1'; r[1]=id;r[6]='3';
  [r[13],r[14]]=first.map(String);
  if(second)[r[15],r[16]]=second.map(String);
  if(spec){[r[24],r[25],r[26],r[31]]=spec;}
  return r;
}
const blue={rallies:'B'.repeat(11)};
const squash=row('recorded',[11,0],[11,7]);
const snapshot=matches=>({schema:1,matches});

test('scopes optional replay and isolates invalid entries without inventing legacy points',()=>{
  const results=replaysFromSnapshot(snapshot({recorded:[blue,null],ghost:[blue],invalid:[{rallies:'BBX'},null]}),
    [squash,row('invalid',[11,0],[11,7]),row('manual',[11,0])]);
  assert.deepEqual([...results.keys()],['recorded']);
  assert.equal(results.get('recorded').games[1],null);
  assert.equal(replaysFromSnapshot(null,[squash]).size,0);
  assert.equal(replaysFromSnapshot(snapshot({recorded:[{rallies:'B'.repeat(10001)},null]}),[squash]).size,0);
  assert.equal(replaysFromSnapshot(snapshot({recorded:[{rallies:'B'.repeat(12)},null]}),[squash]).size,0);
  assert.equal(replaysFromSnapshot(snapshot({recorded:[{rallies:'R'.repeat(11)},null]}),[squash]).size,0);
});

test('pickleball preserves non-scoring rallies, and requires serving data',()=>{
  const pickle=row('p',[0,11],null,['pickleball','singles','pickleball,0,11,side-out,0','0,11,-1,-1,-1,-1']);
  const game={rallies:'R'.repeat(12),first:0,other:1};
  assert.equal(replaysFromSnapshot(snapshot({p:[game]}),[pickle]).size,1);
  assert.equal(replaysFromSnapshot(snapshot({p:[{rallies:game.rallies}]}),[pickle]).size,0);
  const {frames}=traceRecordedGame(rowRules(pickle),false,game.rallies,0,1,true);
  assert.equal(frames[1].noPoint,true);
  assert.deepEqual(frames[1].score,[0,0]);
  assert.equal(frames[1].side,1);
  assert.deepEqual(frames.at(-1).score,[0,11]);
});

test('tennis shows real game points and a tiebreak, rejecting inconsistent detail totals',()=>{
  const tennis=row('t',[7,6],null,['tennis','singles','tennis,0,6,advantage,0','31,24,7,0,-1,-1']);
  const rallies='BBBBRRRR'.repeat(6)+'B'.repeat(7);
  assert.equal(replaysFromSnapshot(snapshot({t:[{rallies}]}),[tennis]).size,1);
  const trace=traceRecordedGame(rowRules(tennis),false,rallies,undefined,undefined,true);
  assert.deepEqual(trace.frames[1].points,['15','0']);
  assert.deepEqual(trace.frames[49].points,['1','0']);
  assert.equal(trace.frames[49].tieBreak,true);
  assert.deepEqual(trace.frames.at(-1).score,[7,6]);
  tennis[31]='31,24,7,1,-1,-1';
  assert.equal(replaysFromSnapshot(snapshot({t:[{rallies}]}),[tennis]).size,0);
});

test('replays genuine partial recorded retired games',()=>{
  const tennis=row('t',[1,0],null,['tennis','singles','tennis,0,6,advantage,0','5,2,-1,-1,1,2']);
  const rallies='BBBBRRB';
  assert.equal(replaysFromSnapshot(snapshot({t:[{rallies}]}),[tennis]).size,1);
  const trace=traceRecordedGame(rowRules(tennis),false,rallies,undefined,undefined,true);
  assert.deepEqual(trace.frames.at(-1).points,['15','30']);
});

test('point gap uses actual scored rallies rather than games or serve changes',()=>{
  const pickle=row('p',[0,11],null,['pickleball','singles','pickleball,0,11,side-out,0','0,11,-1,-1,-1,-1']);
  const tennis=row('t',[7,6],null,['tennis','singles','tennis,0,6,advantage,0','31,24,7,0,-1,-1']);
  const pickleFrames=traceRecordedGame(rowRules(pickle),false,'R'.repeat(12),0,1,true).frames;
  const tennisFrames=traceRecordedGame(rowRules(tennis),false,'BBBBRRRR'.repeat(6)+'B'.repeat(7),undefined,undefined,true).frames;
  assert.deepEqual(replayPointGaps(pickleFrames).slice(0,4),[0,0,-1,-2]);
  assert.equal(replayPointGaps(tennisFrames).at(-1),7);
});

test('phone replay supports play, pause, scoring chart, skipped games, and scrubbing',context=>{
  context.mock.timers.enable({apis:['setTimeout']});
  const first='BBBBRRRRBBBBBBB'; // 11–4
  const last='RRBBBBBBBBBBB'; // 11–2
  const data=row('m',[11,4],[4,11]);
  [data[17],data[18]]=['11','2'];
  const replay=replaysFromSnapshot(snapshot({m:[{rallies:first},null,{rallies:last}]}),[data]).get('m');
  assert.ok(replay);
  const doc={createElement:tag=>new InsightNode(tag),createElementNS:(_,tag)=>new InsightNode(tag)};
  const container=new InsightNode('div');
  container.ownerDocument=doc;
  data[5]='Synthetic Rival';
  renderReplay(container,data,replay);
  const card=container.querySelector('details');
  const el=selector=>card.querySelector(selector);
  card.open=true;card.listeners.toggle();
  const select=el('select'),slider=el('input'),play=el('button.replay-play');
  assert.equal(select.children[1].disabled,true);
  assert.equal(el('.replay-lead').textContent,'Level');
  assert.equal(slider.max,String(first.length));
  play.listeners.click();
  context.mock.timers.tick(660);
  assert.equal(slider.value,'1');
  assert.equal(el('.replay-lead').textContent,'You +1');
  assert.equal(el('.replay-chip').textContent,'●');
  play.listeners.click();
  context.mock.timers.tick(660);
  assert.equal(slider.value,'1');
  slider.value='8';slider.listeners.input();
  assert.equal(el('.replay-lead').textContent,'Level');
  assert.match(el('.replay-caption').textContent,/Synthetic Rival.*won the point/);
  slider.value=slider.max;slider.listeners.input();
  play.listeners.click();
  context.mock.timers.tick(1050);
  assert.equal(select.value,'2');
  assert.equal(slider.value,'0');
  context.mock.timers.tick(660);
  assert.equal(el('.replay-lead').textContent,'Synthetic Rival +1');
  assert.equal(el('.replay-lead').dataset.side,'b');
  card.open=false;card.listeners.toggle();
  context.mock.timers.tick(660);
  assert.equal(slider.value,'1');
  card.open=true;card.listeners.toggle();
  slider.value=slider.max;slider.listeners.input();
  assert.equal(play.attributes['aria-label'],'Replay');
  play.listeners.click();
  assert.equal(select.value,'0');
  assert.equal(slider.value,'0');
  card.open=false;card.listeners.toggle();
});
