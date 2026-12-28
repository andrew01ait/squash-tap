import test from 'node:test';
import assert from 'node:assert/strict';
import {renderStatistics} from '../public/transfer-view.mjs';

class Element {
  children=[];
  dataset={};
  attributes={};
  classList={add(){}};
  style={setProperty(){}};
  replaceChildren(...children){this.children=children;}
  append(...children){this.children.push(...children);}
  setAttribute(name,value){this.attributes[name]=value;}
  addEventListener(){}
  querySelectorAll(){return [];}
}

test('recent form renders both outcome labels when a QR journal contains results',()=>{
  const ids=['overall-summary','stats-title','statistics-scope','recent-form',
    'match-insights','sport-records','partner-balances','opponent-balances'];
  const elements=Object.fromEntries(ids.map(id=>[id,new Element()]));
  const desc=Object.getOwnPropertyDescriptor(globalThis,'document');
  Object.defineProperty(globalThis,'document',{configurable:true,value:{
    createElement:()=>new Element(),
    getElementById:id=>elements[id],
  }});
  try {
    const won=['1','won','2026-12-04','1','alice','Alice','3','','','','','2','0','11','5','11','6','','','','','',''];
    const lost=['1','lost','2026-12-03','1','alice','Alice','3','','','','','0','2','5','11','6','11','','','','','',''];
    const rows=[won,lost];
    renderStatistics({rows,rowsBySport:rows,catalog:new Map([['alice',{name:'Alice'}]]),
      selectedSport:'squash',scopeCount:2,includedCount:2,totalResults:2,comparisonOptions:{}});
    assert.deepEqual(elements['recent-form'].children.map(button=>button.attributes['aria-label'].split(' · ')[0]),[
      'Lost against Alice','Won against Alice',
    ]);
    const [controls,,matches]=elements['opponent-balances'].children;
    assert.equal(controls.children[0].children[0].type,'search');
    assert.equal(matches.children[0].dataset.playerId,'alice');
  } finally {
    if(desc) Object.defineProperty(globalThis,'document',desc);else delete globalThis.document;
  }
});
