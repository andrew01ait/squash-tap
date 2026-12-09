import test from 'node:test';
import assert from 'node:assert/strict';
import {renderPlayersBanner,renderResultsBanner} from '../public/journal-banners.mjs';
import {InsightNode} from './insight-dom.mjs';

function withSurface(run){
  const before=globalThis.document;
  globalThis.document={createElement:tag=>new InsightNode(tag),createElementNS:(_,tag)=>new InsightNode(tag)};
  try{run(new InsightNode('section'));}
  finally{if(before===undefined)delete globalThis.document;else globalThis.document=before;}
}
const allText=node=>node.all().map(x=>x.label).filter(Boolean);
const row=()=>Object.assign(Array(36).fill(''),{0:'3',1:'latest',2:'2026-12-09',5:'Rival A',11:'1',12:'2',25:'doubles',35:'Rival B'});
test('Results banner shows the exact match, opponents, date and score with no aggregate statistic',()=>{
  withSurface(container=>{
    let opened=null;
    renderResultsBanner(container,{row:row(),scope:'Padel · Doubles',durationSeconds:925,onMatch:id=>opened=id});
    const texts=allText(container);
    for(const entry of ['1–2','Lost','vs. Rival A + Rival B','Dec 9, 2026 · Padel · Doubles · 15 min 25 s'])assert.ok(texts.includes(entry),entry);
    assert.equal(container.querySelector('.journal-banner__score').attributes['aria-label'],'Your side 1, opponent 2. Lost');
    assert.doesNotMatch(container.textContent,/%|Win rate|Avg\. match time/);
    container.querySelector('button').listeners.click();
    assert.equal(opened,'latest');
  });
});
test('retirement and empty Results do not invent duration or scores',()=>{
  withSurface(container=>{
    const retired=row();retired[11]='1';retired[12]='0';retired[23]='me';
    renderResultsBanner(container,{row:retired});
    assert.match(container.textContent,/Lost · You retired/);
    assert.doesNotMatch(container.textContent,/min/);
    renderResultsBanner(container,{row:null});
    assert.match(container.textContent,/No matches fit these filters/);
    assert.equal(container.querySelector('.journal-banner__score'),undefined);
    assert.equal(container.querySelector('button'),undefined);
  });
});
test('Players banner keeps the active, recent and archived counts',()=>{
  withSurface(container=>{
    renderPlayersBanner(container,{active:21,recent:7,archived:5,visible:1});
    assert.deepEqual(allText(container),['Player overview','Your player list','Active players','21','Played in last 30 days','7','Archived','5']);
  });
});
