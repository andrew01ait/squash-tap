import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { runInNewContext } from 'node:vm';
import { handleAnalytics } from '../worker/site-analytics.mjs';

const origin='https://app.example';
const config={name:'Test',publicLanding:true};
async function browser({path='/',embedded=false,prerendering=false,status='visible'}={}) {
  const script=await handleAnalytics(new Request(origin+'/usage/landing.js'),null,config);
  assert.equal(script.status,200);
  const window={}; window.self=window; window.top=embedded?{}:window;
  const calls=[], events=new Map();
  const document={
    visibilityState:status,prerendering,referrer:'https://google.at/sensitive?q=private',
    addEventListener:(type,fn)=>events.set(type,fn), removeEventListener:(type)=>events.delete(type),
  };
  runInNewContext(await script.text(),{
    window,document,URL,URLSearchParams,location:new URL(path,origin),
    fetch:(path,options)=>{calls.push([path,options]);return Promise.resolve({ok:true});},
  });
  return {document,calls,events};
}

test('loads only on the public landing and counts once when actually visible, without identifiers',async()=>{
  for(const path of ['/admin','/play','/transfer','/referee','/live','/usage/event']){
    assert.equal((await browser({path})).calls.length,0,path);
  }
  assert.equal((await browser({embedded:true})).calls.length,0);
  const fixture=await browser({prerendering:true,status:'hidden'});
  assert.equal(fixture.calls.length,0);
  fixture.document.visibilityState='visible';
  fixture.events.get('visibilitychange')();
  assert.equal(fixture.calls.length,0);
  fixture.document.prerendering=false;
  const activate=fixture.events.get('prerenderingchange');
  activate(); activate(); 
  assert.equal(fixture.calls.length,1);
  const [path,opts]=fixture.calls[0];
  assert.equal(path,'/usage/event');
  assert.equal(String(opts.body),'kind=landing&source=Google');
  assert.equal(opts.mode,'same-origin');
  assert.equal(opts.referrerPolicy,'origin');
  assert.equal(opts.credentials,'omit');
  assert.equal((await browser()).calls.length,1,'another real document also counts');
  assert.match(readFileSync(new URL('../public/index.html',import.meta.url),'utf8'), /src="\/usage\/landing\.js"/);
});

test('accepts only a same-origin aggregate; unknown country is never guessed',async()=>{
  const statements=[];
  const db={
    prepare(sql){return {bind:(...args)=>{statements.push([sql,args]);return {};}};},
    async batch(){},
  };
  async function report(from,site,fields,country){
    const req=new Request(origin+'/usage/event',{
      method:'POST',body:new URLSearchParams(fields),
      headers:{Origin:from,'Sec-Fetch-Site':site,'User-Agent':'Mozilla/5.0 (Windows NT 10.0)'},
    });
    if(country)Object.defineProperty(req,'cf',{value:{country}});
    return handleAnalytics(req,db,config);
  }
  const fields={kind:'landing',source:'Google'};
  assert.equal((await report('null','same-origin',fields)).status,404);
  assert.equal((await report('https://bad.example','same-site',fields)).status,404);
  assert.equal((await report(origin,'same-origin',{...fields,path:'/private'})).status,404);
  assert.equal(statements.length,0);
  assert.equal((await report(origin,'same-origin',fields,'AT')).status,204);
  assert.deepEqual(statements[0][1].slice(1),['landing','Google','AT']);
  assert.deepEqual(statements[1][1].slice(1),['landing','computer']);
  assert.equal((await report(origin,'same-origin',fields)).status,204);
  assert.deepEqual(statements[2][1].slice(1),['landing','Google','']);
});
