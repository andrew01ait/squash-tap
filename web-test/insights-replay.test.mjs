import test from 'node:test';
import assert from 'node:assert/strict';
import {replaysFromSnapshot} from '../public/insights-replay.mjs';
import {traceRecordedGame} from '../public/referee-scoring.mjs';
import {rowRules} from '../public/sports.mjs';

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
