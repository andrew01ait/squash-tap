import {InsightNode as Element} from './insight-dom.mjs';
import test from 'node:test';
import assert from 'node:assert/strict';
import {formScopes,compareForm,compareEvents,closeSquashGames,bestOfFiveSquash} from '../public/insights-form.mjs';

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
  assert.deepEqual([result.won,result.lost],[2,2]);
  assert.deepEqual([result.totalWon,result.totalLost],[2,3]);
  assert.deepEqual(result.matches[0].games.map(x=>x.kind),['close']);
  assert.deepEqual(result.matches[1].games.map(x=>x.kind),['close','extended','extended']);
});

test('best-of-five squash groups verified three-, four- and five-game matches only',()=>{
  const gameWin=[11,2],gameLoss=[2,11];
  const row=(day,games,extra={})=>{
    const row=squash(day,{scores:games,retired:extra.retired});
    row[6]=extra.best??'5';
    row[11]=String(games.filter(([a,b])=>a>b).length);
    row[12]=String(games.filter(([a,b])=>b>a).length);
    return row;
  };
  const rows=[
    row(1,[gameWin,gameWin,gameWin]),
    row(2,[gameWin,gameLoss,gameWin,gameWin]),
    row(3,[gameLoss,gameLoss,gameWin,gameWin,gameLoss]),
    row(4,[gameWin,gameLoss],{retired:'opponent'}),
    row(5,[gameWin,gameWin],{best:'3'}),
    row(6,[],{best:''}),
    row(7,[gameWin,gameWin,gameLoss]),
    row(8,[gameWin,gameWin,gameWin,gameLoss]),
  ];
  rows[6][11]='3';
  assert.deepEqual(bestOfFiveSquash(rows),{counts:{3:1,4:1,5:1},winsByLength:{3:1,4:1,5:0},retired:1,unknown:3,completed:3});
});

test('form renders filtered match data, an all-event comparison, and collapsed cards and focused close-game filter and match-length card',async()=>{
  const {renderFormInsights}=await import('../public/insights-form.mjs');
  const doc=globalThis.document;globalThis.document={createElement:tag=>new Element(tag)};
  try{
    const rows=[squash(1,{scores:[[11,9],[10,12]]})], other=squash(2,{won:false});
    const container=new Element('div');
    let opened='';
    const flatten=node=>[node,...node.children.flatMap(flatten)];
    renderFormInsights(container,{rows,eventRows:[...rows,other],sport:'squash',mode:'singles',
      eventFor:r=>r[1]==='m1'?'Tuesday':'League',activeEvent:'Tuesday',onMatch:id=>{opened=id;}});
    let all=flatten(container);
    assert.equal(all.find(e=>e.id==='stats-form').open,false);
    assert.ok(all.some(e=>e.textContent==='100% · 1 match'));
    assert.ok(all.some(e=>e.textContent==='League'));
    assert.ok(all.some(e=>e.textContent==='Shown across events, ignoring the event filter above.'));
    assert.ok(all.some(e=>e.textContent==='50% of close games won'));
    assert.ok(all.some(e=>e.textContent==='All completed games'));
    assert.ok(all.some(e=>e.textContent==='Close games only'));
    assert.equal(all.filter(e=>e.className==='stats-chart-row'&&e.textContent.includes('1 won · 1 lost')).length,2);
    assert.ok(all.some(e=>e.textContent==='Completed best-of-five matches: 0'));
    assert.ok(all.some(e=>e.textContent==='Share of matches by length, not win rate.'));
    const heatmap=all.find(e=>e.tag==='details'&&e.children[0].textContent==='Matches with close games');
    assert.equal(heatmap.querySelectorAll('.stats-game-tile').length,0);
    heatmap.open=true;heatmap.handlers.toggle();
    all=flatten(heatmap);
    assert.ok(all.some(e=>e.dataset.kind==='close'));
    assert.ok(all.some(e=>e.dataset.kind==='extended'));
    assert.ok(all.some(e=>e.className?.split(' ').includes('stats-game-heading')));
    assert.ok(all.every(e=>e.tag!=='table'));
    const filter=all.find(e=>e.tag==='select');
    filter.value='lost';filter.handlers.change();
    all=flatten(heatmap);
    assert.deepEqual(all.filter(e=>e.dataset.kind).map(e=>e.dataset.kind),['extended']);
    assert.ok(all.some(e=>e.textContent==='Lost'));
    all.find(e=>e.tag==='button'&&e.textContent.includes('Alice')).handlers.click();
    assert.equal(opened,'m1');
  }finally{if(doc===undefined)delete globalThis.document;else globalThis.document=doc;}
});


test('best-of-five visualization uses share of all completed matches with readable wins and losses',async()=>{
  const {renderFormInsights}=await import('../public/insights-form.mjs');
  const doc=globalThis.document;globalThis.document={createElement:tag=>Object.assign(new Element(tag),{style:{}})};
  try{
    const container=new Element('div');
    const win=[11,2], loss=[2,11];
    const rows=[[win,win,win],[loss,loss,loss],[loss,win,loss,win,win],[win,loss,win,win]]
      .map((scores,i)=>{
        const row=squash(i+1,{scores});
        row[6]='5';row[11]=String(scores.filter(pair=>pair===win).length);row[12]=String(scores.filter(pair=>pair===loss).length);
        return row;
      });
    renderFormInsights(container,{rows,sport:'squash',mode:'singles'});
    const card=container.children.find(el=>el.id==='stats-bo5');
    const totals=card.querySelectorAll('.phone-bo5-row');
    assert.match(totals[0].textContent,/3 games 50%/);
    assert.match(totals[0].textContent,/2 of 4 completed matches/);
    assert.match(totals[0].textContent,/1 won · 1 lost/);
    assert.deepEqual(totals[0].querySelector('.phone-bo5-track').children.map(span=>span.style.width),['25%','25%']);
    assert.deepEqual(totals[2].querySelector('.phone-bo5-track').children.map(span=>span.style.width),['25%','0%']);
  }finally{if(doc===undefined)delete globalThis.document;else globalThis.document=doc;}
});
