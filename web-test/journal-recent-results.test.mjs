import test from 'node:test';
import assert from 'node:assert/strict';
import {InsightNode} from './insight-dom.mjs';
import {recentResultActivity,renderRecentResults} from '../public/journal-recent-results.mjs';

const now=new Date(2027,0,9,15);
function row(date,time='',zone=''){
  return ['1','m'+date,date,'1','alice','Alice','3',time,'',zone,'','2','0'];
}

test('rolling calendar days cross a year and are inclusive, disjoint, and capped at today',()=>{
  const results=recentResultActivity([
    row('2027-01-10'),row('2027-01-09'),row('2027-01-03'),row('2027-01-02'),row('2026-12-27'),
    row('2026-12-26'),row('2026-12-20'),row('2026-12-19'),row('2026-12-13'),row('2026-12-12'),
    row('2027-01-03','2027-01-02T23:45:00Z','Europe/Vienna'),
  ],now);
  assert.deepEqual(results,{
    blocks:[
      {from:'2027-01-03',to:'2027-01-09',count:3},
      {from:'2026-12-27',to:'2027-01-02',count:2},
      {from:'2026-12-20',to:'2026-12-26',count:2},
      {from:'2026-12-13',to:'2026-12-19',count:2},
    ],total:9,delta:1,
  });
});

test('recent activity shows honest zeros, older volume, and an empty selection',()=>{
  const doc=globalThis.document;globalThis.document={createElement:tag=>new InsightNode(tag)};
  try{
    const container=new InsightNode('div');
    renderRecentResults(container,{rows:[row('2026-12-20')],now});
    assert.match(container.textContent,/Last 7 days 0 matches/);
    assert.match(container.textContent,/Previous 7 days 0 matches/);
    assert.match(container.textContent,/Same number of matches/);
    assert.deepEqual(container.querySelectorAll('progress').map(el=>el.value),[0,1,0,0]);
    assert.deepEqual(container.querySelectorAll('.recent-results-count').map(el=>el.textContent),['0','1','0','0']);
    assert.equal(container.querySelectorAll('.recent-results-date').length,4);
    renderRecentResults(container,{rows:[row('2027-01-02')],now});
    assert.match(container.textContent,/↓ 1 fewer/);
    renderRecentResults(container,{rows:[],now});
    assert.match(container.textContent,/No matches in the last 28 days with these filters/);
    assert.equal(container.querySelectorAll('progress').length,0);
  }finally{if(doc===undefined)delete globalThis.document;else globalThis.document=doc;}
});
