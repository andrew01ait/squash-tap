import test from 'node:test';
import assert from 'node:assert/strict';
import {confirmPhoneLinkOpen} from '../public/phone-link-open.mjs';
function fixture({visible=true,usesPreview=false,topLevel=true,expired=false,missing=false}={}){
  const events=new EventTarget(),calls=[];
  let current=missing?null:{id:'fixture-id',token:'fixture-guest',expiresAt:expired?9:11};
  confirmPhoneLinkOpen({currentLink:()=>current,isVisible:()=>visible,usesPreview,topLevel,document:events,
    fetch:async(...args)=>{calls.push(args);throw Error('offline');},now:()=>10});
  return {calls,show(){visible=true;events.dispatchEvent(new Event('visibilitychange'));},expire(){current=null;}};
}
test('visible validated link emits bodyless same-origin relay confirmation and never sends referrer or key',()=>{
  const ready=fixture();
  assert.deepEqual(ready.calls,[['/api/transfer/fixture-id/opened',{
    method:'POST',credentials:'omit',cache:'no-store',keepalive:true,referrerPolicy:'no-referrer',
    headers:{Authorization:'Bearer fixture-guest'},
  }]]);
});
test('hidden link waits for visibility; invalid, embedded, preview or expired links never confirm',()=>{
  const hidden=fixture({visible:false});
  assert.equal(hidden.calls.length,0);hidden.show();hidden.show();assert.equal(hidden.calls.length,1);
  const stale=fixture({visible:false});stale.expire();stale.show();assert.equal(stale.calls.length,0);
  for(const options of [{expired:true},{missing:true},{topLevel:false},{usesPreview:true}]){
    const f=fixture(options);f.show();assert.equal(f.calls.length,0);
  }
});
