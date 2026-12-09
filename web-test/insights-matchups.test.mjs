import test from 'node:test';
import assert from 'node:assert/strict';
import {groupedOpponents,groupedDoubles,matchupWindows} from '../public/insights-matchups.mjs';

function squash(day,{win=true,close=false,opponent='op'}={}){
  const w=close?9:2;
  const points=win?[11,w,11,w]:[w,11,w,11];
  return ['1','match-'+day,'2026-12-'+String(day).padStart(2,'0'),'1',opponent,'Opponent','3','','','','',
    win?'2':'0',win?'0':'2',...points.map(String),'','','','','','',''];
}
function tennis(day,{partner='partner',opp='op',opp2='op2',doubles=true,known=false}={}){
  const r=squash(day);r[0]='3';r[4]=opp;r[5]='Rival';
  r[13]='6';r[14]='4';r[15]='6';r[16]='4';
  r[24]='tennis';r[25]=doubles?'doubles':'singles';r[26]='tennis,'+(doubles?1:0)+',6,advantage,0';
  r[31]=known?'25,19,-1,-1;25,20,-1,-1':'-1,-1,-1,-1;-1,-1,-1,-1';
  r[32]=partner;r[33]='Partner';r[34]=opp2;r[35]='Other Rival';
  return r;
}

test('opponent windows use equal, dated cohorts, require 3 vs 3, cap at 5 vs 5',()=>{
  const rows=Array.from({length:13},(_,i)=>squash(i+1,{win:i>7})).reverse();
  assert.equal(matchupWindows(rows.slice(0,5)),null);
  const short=matchupWindows(rows.slice(0,7));
  assert.equal(short.size,3);
  assert.equal(short.previous.played,3);
  const long=matchupWindows(rows);
  assert.equal(long.size,5);
  assert.equal(long.recent.won,5);
  assert.equal(long.previous.won,0);
  assert.equal(long.recent.gameMargin,2);
  assert.equal(long.previous.gameMargin,-2);
});

test('improving recorded point margin is distinct from flat match wins',()=>{
  const rows=[
    squash(1,{close:true}),squash(2,{win:false}),squash(3,{win:false}),
    squash(4),squash(5,{win:false,close:true}),squash(6,{win:false,close:true}),
  ];
  const result=matchupWindows(rows);
  assert.equal(result.previous.won,result.recent.won);
  assert.equal(result.pointsImprovedDespiteFlatWins,true);
  assert.equal(result.recent.pointCount,3);
  assert.ok(result.recent.pointMargin>result.previous.pointMargin);
});

test('tennis set, game and known-point margins do not mix units',()=>{
  const rows=Array.from({length:6},(_,i)=>tennis(i+1,{known:i>=3}));
  const result=matchupWindows(rows);
  assert.equal(result.previous.setMargin,2);
  assert.equal(result.previous.gameMargin,4);
  assert.equal(result.previous.pointMargin,null);
  assert.equal(result.previous.pointCount,0);
  assert.equal(result.recent.pointMargin,11);
  assert.equal(result.pointsImprovedDespiteFlatWins,false);
  assert.throws(()=>matchupWindows([...rows,squash(9)]),/one sport and mode/);
});

test('opponents are grouped only by stable opposing roles and sport/mode',()=>{
  const groups=groupedOpponents([tennis(1),tennis(2,{opp2:'op',partner:'friend'}),tennis(3,{doubles:false,opp2:''}),squash(4)]);
  assert.equal(groups.size,3);
  const doubles=groups.get(JSON.stringify(['tennis','doubles'])).opponents;
  assert.equal(doubles.get('op').rows.length,2);
  assert.equal(doubles.get('op2').rows.length,1);
  assert.equal(doubles.has('friend'),false);
});

test('doubles matrix uses unordered opposing stable IDs and never merges unknowns even with copied names',()=>{
  const rows=[
    tennis(1),tennis(2,{opp:'op2',opp2:'op'}),
    tennis(3,{opp2:''}),tennis(4,{opp2:''}),
    tennis(5,{partner:''}),tennis(6,{partner:''}),
    tennis(7,{partner:'other',opp:'different',opp2:'op2'}),
  ];
  const {partners,pairs,unidentified}=groupedDoubles(rows).get('tennis');
  assert.equal(unidentified,4);
  assert.equal(partners.size,4);
  assert.equal(pairs.size,4);
  const usual=[...partners.values()].find(x=>x.id==='partner');
  assert.equal(usual.rows.length,4);
  assert.equal(usual.matchups.size,3);
  assert.ok([...usual.matchups.values()].some(list=>list.length===2));
  assert.equal([...partners.values()].filter(p=>!p.id).length,2);
});

test('renders both doubles layouts, thin history and accessible score browsing',async()=>{
  const {renderMatchupInsights}=await import('../public/insights-matchups.mjs');
  class Node {
    constructor(tag){this.tag=tag;this.children=[];this.label='';this.listeners={};this.attributes={};}
    append(...children){this.children.push(...children);}
    replaceChildren(...children){this.children=[...children];}
    set textContent(value){this.label=value;this.children=[];}
    get textContent(){return this.label+this.children.map(n=>n.textContent).join(' ');}
    setAttribute(name,value){this.attributes[name]=value;}
    addEventListener(name,fn){this.listeners[name]=fn;}
    all(){return [this,...this.children.flatMap(n=>n.all())];}
  }
  const doc=globalThis.document;globalThis.document={createElement:tag=>new Node(tag)};
  try{
    const container=new Node('main');let chosen=null;
    renderMatchupInsights(container,{rows:[tennis(1),tennis(2,{opp2:''})],sport:'tennis',
      catalog:new Map([['op',{name:'Rival'}]]),partial:true,onMatch:id=>chosen=id});
    const tree=container.all();
    assert.ok(tree.some(n=>n.className==='insight-matrix'));
    assert.ok(tree.some(n=>n.className==='insight-partner-picker'));
    assert.match(container.textContent,/six meetings/);
    assert.match(container.textContent,/this link/);
    assert.match(container.textContent,/n=2/);
    const browse=tree.find(n=>n.tag==='button'&&n.textContent.includes('Won'));
    assert.ok(browse);browse.listeners.click();
    assert.equal(chosen,'match-2');
  }finally{if(doc===undefined)delete globalThis.document;else globalThis.document=doc;}
});
