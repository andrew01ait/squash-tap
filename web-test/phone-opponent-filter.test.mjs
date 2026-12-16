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
test('opponent list retains the active controls across data rerenders and keeps records interactive',()=>{
  const doc=globalThis.document;globalThis.document={createElement:tag=>new InsightNode(tag)};
  try{
    const target=new InsightNode('div'), entries=records.map(record=>({...record,node:new InsightNode('details')}));
    mountOpponentFilter(target,entries,new Set(['a']));
    const results=target.querySelector('.phone-opponent-results');
    assert.equal(entries[0].node.open,true);
    const input=target.querySelector('input'),[sort,initial]=target.querySelectorAll('select');
    initial.value='A';initial.handlers.change();
    sort.value='high';sort.handlers.change();
    assert.deepEqual(results.children,[entries[2].node,entries[0].node]);
    input.value='anna';input.handlers.input();
    assert.deepEqual(results.children,[entries[0].node]);
    mountOpponentFilter(target,entries);
    assert.equal(target.querySelector('input').value,'anna');
    assert.equal(target.querySelectorAll('select')[0].value,'high');
    assert.equal(target.querySelectorAll('select')[1].value,'A');
    assert.equal(target.querySelector('.phone-opponent-status').attributes['aria-live'],'polite');
  }finally{if(doc===undefined)delete globalThis.document;else globalThis.document=doc;}
});
