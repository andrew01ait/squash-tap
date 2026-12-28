import test from 'node:test';
import assert from 'node:assert/strict';
import {opponentInitial,selectOpponentRecords,mountOpponentFilter} from '../public/phone-opponent-filter.mjs';
import {InsightNode} from './insight-dom.mjs';

const records=[
  {id:'a',name:'Änna Tester',played:4,winRate:25},
  {id:'b',name:'Berta Test',played:5,winRate:80},
  {id:'c',name:'Álvaro Demo',played:3,winRate:100},
  {id:'d',name:'42 Demo',played:0,winRate:null},
];
const ids=x=>x.map(i=>i.id);
test('opponents combine accent-insensitive token search and alphabet filter, with independent sorting',()=>{
  assert.equal(opponentInitial('Änna'),'A');assert.equal(opponentInitial('42 Demo'),'#');
  assert.deepEqual(ids(selectOpponentRecords(records,{sort:'played'})),['b','a','c','d']);
  assert.deepEqual(ids(selectOpponentRecords(records,{sort:'low'})),['a','b','c','d']);
  assert.deepEqual(ids(selectOpponentRecords(records,{sort:'high'})),['c','b','a','d']);
  assert.deepEqual(ids(selectOpponentRecords(records,{query:'TESTER ANNA',initial:'A'})),['a']);
  assert.deepEqual(ids(selectOpponentRecords(records,{query:'demo',initial:'#'})),['d']);
  assert.deepEqual(ids(selectOpponentRecords(records,{query:'demo',initial:'B'})),[]);
});
function withPicker(run){
  const doc=globalThis.document;globalThis.document={createElement(tag){
    const node=new InsightNode(tag);
    node.focus=()=>{node.focused=true;};
    if(tag==='dialog'){
      node.showModal=()=>{node.open=true;};
      node.close=()=>{node.open=false;node.handlers.close?.();};
    }
    return node;
  }};
  try{return run(new InsightNode('div'),records.map(record=>({...record,node:new InsightNode('details')})));}
  finally{if(doc===undefined)delete globalThis.document;else globalThis.document=doc;}
}
const choose=(target,caption)=>target.querySelectorAll('button.phone-initial-option').find(button=>button.textContent===caption).handlers.click();
test('a modal initial picker keeps the selected filter and manually opened visible rows',()=>withPicker((target,entries)=>{
  mountOpponentFilter(target,entries,new Set(['a']));
  const results=target.querySelector('.phone-opponent-results'),input=target.querySelector('input'),sort=target.querySelector('select');
  const trigger=target.querySelector('.phone-initial-trigger');
  trigger.handlers.click();
  const dialog=target.querySelector('dialog');
  assert.equal(dialog.open,true);
  assert.equal(trigger.attributes['aria-haspopup'],'dialog');
  choose(target,'A');
  assert.equal(dialog.open,false);
  sort.value='high';sort.handlers.change();
  assert.deepEqual(results.children,[entries[2].node,entries[0].node]);
  assert.equal(entries[0].node.open,true);
  assert.ok(!entries[2].node.open);
  input.value='anna';input.handlers.input();
  assert.deepEqual(results.children,[entries[0].node]);
  mountOpponentFilter(target,entries,new Set(['a']));
  assert.equal(target.querySelector('input').value,'anna');
  assert.equal(target.querySelector('select').value,'high');
  assert.equal(target.querySelector('.phone-initial-trigger').textContent,'A');
  assert.equal(target.querySelector('.phone-opponent-status').attributes['aria-live'],'polite');
}));
test('clearing initials never reopens a hidden row or opens the first result',()=>withPicker((target,entries)=>{
  mountOpponentFilter(target,entries,new Set(['b']));
  const results=target.querySelector('.phone-opponent-results');
  choose(target,'A');
  assert.equal(entries[1].node.open,false);
  assert.deepEqual(results.children,[entries[0].node,entries[2].node]);
  choose(target,'All letters');
  assert.deepEqual(results.children,[entries[1].node,entries[0].node,entries[2].node,entries[3].node]);
  assert.equal(results.children.some(row=>row.open),false);
  const first=results.children[0];first.open=true;choose(target,'All letters');
  assert.equal(first.open,true,'selecting the same filter leaves manual expansion alone');
}));
