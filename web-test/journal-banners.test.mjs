import test from 'node:test';
import assert from 'node:assert/strict';
import {resultBannerRecord,renderPlayersBanner,renderResultsBanner} from '../public/journal-banners.mjs';

const match=(left,right,retired='')=>Object.assign([],{11:left,12:right,23:retired});
function surface(){
  const create=(tag)=>({tag, textContent:'', attributes:{}, children:[],
    setAttribute(name,val){this.attributes[name]=val;},append(...nodes){this.children.push(...nodes);},
    replaceChildren(...nodes){this.children=nodes;}});
  globalThis.document={createElement:create,createElementNS:(_ns,tag)=>create(tag)};
  return create('section');
}
const texts=node=>[node.textContent,...node.children.flatMap(texts)].filter(Boolean);
const withRole=(node,role)=>node.attributes[role]!==undefined||node.children.some(child=>withRole(child,role));

test('results use the supplied scope and count retirement outcomes as elsewhere in the journal',()=>{
  const rows=[match(3,0),match(1,3),match(2,1,'me')];
  assert.deepEqual(resultBannerRecord(rows),{played:3,won:1,lost:2,winRate:33});
  const container=surface();
  renderResultsBanner(container,{rows,scope:'Squash · Singles',averageSeconds:925.5,timedCount:2});
  const readout=texts(container);
  for(const entry of ['33%','Squash · Singles','15 min 26 s','Based on 2 recorded match times']) assert.ok(readout.includes(entry),entry);
  assert.ok(withRole(container,'aria-hidden'));
});

test('zero matches do not imply a zero percent win rate or a run time',()=>{
  const container=surface();
  renderResultsBanner(container);
  assert.ok(texts(container).includes('—'));
  assert.ok(!texts(container).includes('0%'));
  assert.ok(!texts(container).includes('Avg. match time'));
});

test('player banner distinguishes active, recently played and archived counts',()=>{
  const container=surface();
  renderPlayersBanner(container,{active:21,recent:7,archived:5,visible:1});
  assert.deepEqual(texts(container),['Player overview','Your player list','Active players','21','Played in last 30 days','7','Archived','5']);
});
