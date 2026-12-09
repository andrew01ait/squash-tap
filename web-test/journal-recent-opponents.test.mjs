import test from 'node:test';
import assert from 'node:assert/strict';
import {recentOpponentSummary,renderRecentOpponents} from '../public/journal-recent-opponents.mjs';

const now=new Date(2026,11,9,12);
const row=(id,win=true,{date='2026-12-09',other,partner,ids=other||partner?'3':'2',start,zone}={})=>
  Object.assign([],{0:ids,2:date,4:id,7:start,9:zone,11:win?3:1,12:win?1:3,32:partner,34:other});
const people=(...entries)=>new Map(entries.map(([id,name,archived])=>[id,{name,archived}]));

test('use the recorded local day within an inclusive 30-calendar-day scope, excluding future matches',()=>{
  const results=recentOpponentSummary([
    row('a',true,{date:'2026-11-09'}),row('a',true,{date:'2026-11-10'}),
    row('a',true,{date:'2026-11-09',start:'2026-11-09T23:15:00Z',zone:'Europe/Vienna'}),
    row('a',false),row('a',false,{date:'2026-12-10'}),
  ],people(['a','Alpha']),now);
  assert.deepEqual(results.bounds,{from:'2026-11-10',to:'2026-12-09'});
  assert.deepEqual(results.top,[{id:'a',name:'Alpha',meetings:3,won:2,lost:1}]);
  assert.equal(results.highest,null);
  assert.equal(results.lowest,null);
});

test('both opposing slots count once by player ID; active catalog and counterpart-only roles are respected',()=>{
  const catalog=people(['a','Same'],['b','Same'],['p','Partner'],['old','Old',true],['unnamed','  ']);
  const {top}=recentOpponentSummary([row('a',true,{other:'b',partner:'p'}),row('a',false,{other:'a'}),
    row('old'),row('unnamed'),row('removed'),row(''),row('a',true,{other:'p',ids:'2'})],catalog,now);
  assert.deepEqual(top.map(({id,meetings,won,lost})=>[id,meetings,won,lost]),[['a',3,2,1],['b',1,1,0]]);
});

test('highlights require >=3 meetings per opponent and suppress tied extremes without suppressing a unique opposite extreme',()=>{
  let rows=['a','b','c'].flatMap(id=>[row(id),row(id,id==='c'),row(id,false)]);
  rows.push(row('d'),row('d'));
  const catalog=people(['c','Gamma'],['b','Beta'],['a','Alpha'],['d','Dominant']);
  const summary=recentOpponentSummary(rows,catalog,now);
  assert.deepEqual(summary.top.map(x=>x.id),['a','b','c']);
  assert.equal(summary.highest.id,'c');
  assert.equal(summary.lowest,null);
  rows=rows.filter(x=>x[4]!=='c');
  const ties=recentOpponentSummary(rows,catalog,now);
  assert.equal(ties.highest,null);assert.equal(ties.lowest,null);
});

test('renders rows and opens an opponent by stable ID with the same dates',()=>{
  const make=tag=>({tag, textContent:'', attributes:{}, children:[],
    setAttribute(name,val){this.attributes[name]=val;},append(...nodes){this.children.push(...nodes);},
    replaceChildren(...nodes){this.children=nodes;}});
  globalThis.document={createElement:make};
  const container=make('section'),opened=[];
  renderRecentOpponents(container,{rows:[row('a')],catalog:people(['a','Alpha']),now,onOpponent:(...args)=>opened.push(args)});
  const flatten=node=>[node,...node.children.flatMap(flatten)];
  const all=flatten(container);
  assert.ok(all.some(x=>x.textContent==='1 meeting · 1 W · 0 L'));
  assert.ok(all.some(x=>x.textContent==='100%'));
  all.find(x=>x.tag==='button').onclick();
  assert.deepEqual(opened,[['a',{from:'2026-11-10',to:'2026-12-09'}]]);
});
