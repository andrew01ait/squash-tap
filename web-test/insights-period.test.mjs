import test from 'node:test';
import assert from 'node:assert/strict';
import {InsightNode} from './insight-dom.mjs';
import {comparePeriods,periodBounds,renderPeriodInsights} from '../public/insights-period.mjs';

const jan=new Date(2027,0,9,12);
function row(date,won,{time='',zone=''}={}){
  return ['1','m'+date,date,'1','alice','Alice','3',time,'',zone,'',won?'2':'0',won?'0':'2'];
}

test('calendar periods cross year boundaries and keep current partial months separate from previous full months',()=>{
  assert.deepEqual(periodBounds('current',jan),{from:'2027-01-01',to:'2027-01-09'});
  assert.deepEqual(periodBounds('last3',jan),{from:'2026-11-01',to:'2027-01-09'});
  assert.deepEqual(periodBounds('last6',jan),{from:'2026-08-01',to:'2027-01-09'});
  assert.deepEqual(periodBounds('previous3',jan),{from:'2026-10-01',to:'2026-12-31'});
  assert.deepEqual(periodBounds('previous6',jan),{from:'2026-07-01',to:'2026-12-31'});
  assert.deepEqual(periodBounds('previous1',new Date(2028,2,1,12)),{from:'2028-02-01',to:'2028-02-29'});
});
test('date bounds are inclusive and use each match’s recorded local date rather than UTC',()=>{
  const results=[
    row('2026-09-30',true),
    row('2026-10-01',false),
    row('2026-12-31',true),
    row('2027-01-01',true,{time:'2026-12-31T23:30:00Z',zone:'Europe/Vienna'}),
    row('2027-01-09',true),
    row('2027-01-10',false),
  ];
  const comparison=comparePeriods(results,'current','previous3',jan);
  assert.deepEqual([comparison.a.won,comparison.a.lost,comparison.b.won,comparison.b.lost],[2,0,1,1]);
  assert.equal(comparison.delta,50);
  assert.equal(comparison.overlap,false);
  const inverse=comparePeriods(results,'previous3','current',jan);
  assert.equal(inverse.delta,-50);
});
test('same ranges, ties, overlapping windows and empty periods are distinct',()=>{
  const rows=[row('2027-01-01',true),row('2026-12-31',true)];
  let data=comparePeriods(rows,'current','all',jan);
  assert.equal(data.overlap,true);
  assert.equal(data.delta,0);
  data=comparePeriods(rows,'last3','last3',jan);
  assert.equal(data.same,true);
  assert.equal(data.delta,null);
  data=comparePeriods([], 'current','all',jan);
  assert.equal(data.a.rate,null);
  assert.equal(data.delta,null);
});
test('period card renders two independent controls, changes counts and remembers selection across renders',()=>{
  const doc=globalThis.document;globalThis.document={createElement:tag=>new InsightNode(tag)};
  try{
    const container=new InsightNode('div'),selection={};
    const options={rows:[row('2027-01-01',false),row('2026-12-31',true)],selection,now:jan,partial:true};
    renderPeriodInsights(container,options);
    const card=container.children[0];
    assert.equal(card.id,'stats-period-comparison');
    assert.equal(card.dataset.statsShort,'Compare periods');
    assert.match(container.textContent,/A: 0% · B: 50%/);
    assert.match(container.textContent,/↓ −50 percentage points/);
    const help=container.querySelector('details.phone-period-help');
    assert.equal(help.open,false);
    assert.equal(help.querySelector('summary').attributes['aria-label'],'About this comparison');
    assert.match(help.textContent,/These periods overlap/);
    assert.match(help.textContent,/Saved dates:/);
    assert.match(container.textContent,/Only matches in this Phone Link are included/);
    const [a,b]=container.querySelectorAll('select');
    b.value='previous3';b.handlers.change();
    assert.match(container.textContent,/↓ −100 percentage points/);
    a.value='previous3';a.handlers.change();
    assert.match(container.textContent,/Same timeframe/);
    assert.doesNotMatch(container.textContent,/percentage points/);
    card.open=true;
    renderPeriodInsights(container,options);
    assert.equal(container.children[0].open,true);
    assert.deepEqual(container.querySelectorAll('select').map(el=>el.value),['previous3','previous3']);
  }finally{if(doc===undefined)delete globalThis.document;else globalThis.document=doc;}
});
