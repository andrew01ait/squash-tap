import test from 'node:test';
import assert from 'node:assert/strict';
import {formScopes,compareForm,compareEvents,closeSquashGames} from '../public/insights-form.mjs';

function squash(day,{won=true,minutes=null,scores=null,retired=''}={}){
  const [ours,theirs]=won?[2,0]:[0,2];
  const d='2026-12-'+String(day).padStart(2,'0');
  const start=minutes===null?'':d+'T08:00:00Z';
  const end=minutes===null?'':new Date(Date.parse(start)+minutes*60000).toISOString();
  const games=(scores||(won?[[11,4],[11,6]]:[[4,11],[6,11]])).flat().map(String);
  return ['1','m'+day,d,'1','alice','Alice','3',start,end,minutes===null?'':'Europe/Vienna','',''+ours,''+theirs,...games,...Array(10-games.length).fill(''),retired];
}

test('form separates each sport/mode and compares chronological ten-match windows',()=>{
  const results=Array.from({length:22},(_,i)=>squash(i+1,{won:i>=12}));
  const doubles=[...squash(23)];doubles[0]='3';doubles[24]='tennis';doubles[25]='doubles';
  const singles=[...squash(24)];singles[0]='3';singles[24]='tennis';singles[25]='singles';
  const groups=formScopes([...results,doubles,singles],'all','all');
  assert.deepEqual(groups.map(x=>[x.key,x.rows.length]),[['tennis:singles',1],['tennis:doubles',1],['squash:singles',22]]);
  const compared=compareForm(groups[2].rows);
  assert.deepEqual([compared.latest.won,compared.previous.won,compared.complete],[10,0,true]);
  assert.equal(compareForm(results.slice(0,12)).previous.played,2);
  assert.equal(compareForm(results.slice(0,12)).complete,false);
});

test('median duration omits missing and implausibly long matches and shows coverage',()=>{
  const rows=[squash(1,{minutes:10}),squash(2,{minutes:30}),squash(3,{minutes:1210}),squash(4)];
  const {latest,previous,complete}=compareForm(rows);
  assert.equal(latest.played,4);assert.equal(latest.usableTimes,2);assert.equal(latest.medianSeconds,1200);
  assert.equal(previous.medianSeconds,null);assert.equal(complete,false);
});

test('event comparison shows untagged and small samples without combining labels',()=>{
  const rows=[squash(1),squash(2,{won:false}),squash(3),squash(4,{won:false})];
  const labels={m1:'League',m2:'League',m3:'Tuesday'};
  assert.deepEqual(compareEvents(rows,row=>labels[row[1]]),[
    {label:'League',played:2,wins:1,losses:1,winRate:50,small:true},
    {label:'Tuesday',played:1,wins:1,losses:0,winRate:100,small:true},
    {label:'',played:1,wins:0,losses:1,winRate:0,small:true},
  ]);
});

test('squash counts only completed games, separating 11–9 from extended play',()=>{
  const a=squash(1,{scores:[[11,9],[10,12],[13,11]]});
  const b=squash(2,{scores:[[9,11],[5,11],[11,10]],retired:'me'});
  const c=squash(3,{scores:[[3,2]],retired:'opponent'});
  const tennis=[...squash(4)];tennis[0]='3';tennis[24]='tennis';tennis[25]='singles';
  const result=closeSquashGames([a,b,c,tennis]);
  assert.deepEqual([result.total,result.close,result.extended,result.twoPoint],[5,2,2,4]);
  assert.deepEqual(result.matches[1].games.map(x=>x.kind),['close','ordinary','unfinished','missing','missing']);
  assert.deepEqual(result.matches[2].games.slice(0,3).map(x=>x.kind),['close','extended','extended']);
});

test('form renders filtered match data, an all-event comparison, and a lazy accessible game heatmap',async()=>{
  const {renderFormInsights}=await import('../public/insights-form.mjs');
  class Element {
    constructor(tag){ this.tag=tag;this.children=[];this.handlers={};this.dataset={}; }
    append(...children){this.children.push(...children);}
    replaceChildren(...children){this.children=children;}
    addEventListener(name,fn){this.handlers[name]=fn;}
    createTHead(){const h=new Element('thead');this.append(h);return h;}
    createTBody(){const h=new Element('tbody');this.append(h);return h;}
    insertRow(){const r=new Element('tr');this.append(r);return r;}
    get lastElementChild(){return this.children.at(-1);}
  }
  const doc=globalThis.document;globalThis.document={createElement:tag=>new Element(tag)};
  try{
    const rows=[squash(1,{scores:[[11,9],[12,10]]})], other=squash(2,{won:false});
    const container=new Element('div');
    let opened='';
    const flatten=node=>[node,...node.children.flatMap(flatten)];
    renderFormInsights(container,{rows,eventRows:[...rows,other],sport:'squash',mode:'singles',
      eventFor:r=>r[1]==='m1'?'Tuesday':'League',activeEvent:'Tuesday',onMatch:id=>{opened=id;}});
    let all=flatten(container);
    assert.ok(all.some(e=>e.textContent==='Form'));
    assert.ok(all.some(e=>e.textContent==='1 of 10 matches'));
    assert.ok(all.some(e=>e.textContent==='League'));
    assert.ok(all.some(e=>e.textContent==='Shown across events, ignoring the event filter above.'));
    assert.ok(all.some(e=>e.textContent==='2 of 2 completed games were decided by two points.'));
    const heatmap=all.find(e=>e.tag==='details'&&e.children[0].textContent==='Show game-by-game heatmap');
    heatmap.open=true;heatmap.handlers.toggle();
    all=flatten(heatmap);
    assert.ok(all.some(e=>e.dataset.kind==='close'));
    assert.ok(all.some(e=>e.dataset.kind==='extended'));
    all.find(e=>e.tag==='button'&&e.textContent.includes('Match 1')).handlers.click();
    assert.equal(opened,'m1');
  }finally{if(doc===undefined)delete globalThis.document;else globalThis.document=doc;}
});
