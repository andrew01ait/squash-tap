/** Synthetic browser smoke test. Run with CHROME_BIN=/path/to/chromium node web-test/vitals-browser.mjs. */
import assert from 'node:assert/strict';
import {spawn} from 'node:child_process';
import fs from 'node:fs/promises';
import http from 'node:http';
import path from 'node:path';
import {b64,seal,writeCsv} from '../public/interchange.mjs';

const root=path.resolve('public'), id='a'.repeat(32), token='b'.repeat(43), key=b64(new Uint8Array(32).fill(3));
const rows=[['1','with-vitals','2026-12-02','1','other','Synthetic Rival','3','','','','','2','0','11','5','11','6','','','','','',''],
  ['1','earlier-vitals','2026-12-01','1','other','Synthetic Rival','3','','','','','2','0','11','5','11','6','','','','','',''],
  ['1','unmeasured','2026-12-03','1','other','Synthetic Rival','3','','','','','2','0','11','7','11','9','','','','','','']];
const privateCipher=await seal(id,'out',key,JSON.stringify({schema:1,sessionId:id,csv:writeCsv(rows),totalResults:3,
  opponents:[{id:'other',name:'Synthetic Rival'}],matchVitals:{'with-vitals':{avgBpm:145,minBpm:112,maxBpm:172,steps:0,kcal:33,intensity:'above'},'earlier-vitals':{avgBpm:125,steps:1000,kcal:30}}}));
let phase='playing', hint, failed=false, hang=false, liveReads=0;
const server=http.createServer(async(req,res)=>{
  try{
    const url=new URL(req.url,'http://127.0.0.1');
    const endpoint=url.pathname==='/api/live/'+id;
    if(endpoint||url.pathname==='/api/transfer/'+id+'/outgoing'){
      assert.equal(req.headers.authorization,'Bearer '+token);
      if(endpoint)liveReads++;
      if(endpoint && hang){setTimeout(()=>{if(!res.destroyed){res.statusCode=503;res.end();}},9000).unref();return;}
      if(endpoint && failed){res.statusCode=503;res.end();return;}
      const frame={schema:1,sport:'squash',mode:'singles',names:['Synthetic Scorer','Synthetic Rival'],points:['9','7'],
        sets:[1,0],setScores:[{a:11,b:6,matchTie:false},{a:9,b:7,matchTie:false}],phase,server:0,serveName:'Synthetic Scorer',
        rules:'Best of 3',scoreCall:'',winner:phase==='finished'?0:-1,vitalIntensity:hint};
      const cipher=endpoint?await seal(id,'out',key,JSON.stringify(frame)):privateCipher;
      res.setHeader('Content-Type','application/json');res.end(JSON.stringify({expiresAt:Date.now()+3600000,updatedAt:Date.now(),cipher}));return;
    }
    const file=path.resolve(root,'.'+url.pathname);
    if(!file.startsWith(root+'/'))throw Error('Unexpected request');
    const mime={'.html':'text/html','.mjs':'text/javascript','.css':'text/css','.svg':'image/svg+xml','.json':'application/json'}[path.extname(file)]||'application/octet-stream';
    res.setHeader('Content-Type',mime);res.end(await fs.readFile(file));
  }catch{res.statusCode=404;res.end();}
});
await new Promise(r=>server.listen(0,'127.0.0.1',r));
const profile=await fs.mkdtemp('/tmp/ks-vitals-chrome-');
const chrome=spawn(process.env.CHROME_BIN||'chromium',['--headless=new','--hide-scrollbars','--no-sandbox','--disable-dev-shm-usage','--remote-debugging-port=0','--user-data-dir='+profile,'about:blank'],{stdio:'ignore'});
const wait=ms=>new Promise(r=>setTimeout(r,ms));
let socket;
try{
  let port;for(let i=0;i<60&&!port;i++){try{port=+(await fs.readFile(path.join(profile,'DevToolsActivePort'),'utf8')).split('\n')[0]}catch{await wait(100)}}
  assert.ok(port,'Chromium did not launch; set CHROME_BIN to a working Chromium executable');
  const targets=await (await fetch('http://127.0.0.1:'+port+'/json/list')).json();
  socket=new WebSocket(targets.find(t=>t.type==='page').webSocketDebuggerUrl);
  await new Promise((resolve,reject)=>{socket.onopen=resolve;socket.onerror=reject;});
  let seq=0;const ops=new Map(),errors=[];
  socket.onmessage=event=>{const data=JSON.parse(event.data),resolve=ops.get(data.id);if(resolve){ops.delete(data.id);resolve(data);} if(data.method==='Runtime.exceptionThrown') errors.push(data.params.exceptionDetails.text+' '+data.params.exceptionDetails.exception?.description);};
  async function send(method,params={}){const mid=++seq;const data=await new Promise(r=>{ops.set(mid,r);socket.send(JSON.stringify({id:mid,method,params}));});if(data.error)throw Error(data.error.message);return data.result;}
  async function js(expression){const r=await send('Runtime.evaluate',{expression,returnByValue:true});if(r.exceptionDetails)throw Error(r.exceptionDetails.exception?.description||r.exceptionDetails.text);return r.result.value;}
  async function until(expression, millis=5_000){for(const end=Date.now()+millis;Date.now()<end;){if(await js(expression))return;await wait(75);}throw Error('Missing browser result: '+expression+' · '+await js('document.body?.innerText?.slice(0,800)'));}
  await send('Page.enable');await send('Runtime.enable');
  const base='http://127.0.0.1:'+server.address().port;
  const fragment='id='+id+'&p='+token+'&k='+key;
  for(const [width,height] of [[320,740],[390,844],[852,393],[768,1024],[1440,940]]){
    await send('Emulation.setDeviceMetricsOverride',{width,height,deviceScaleFactor:1,mobile:false});
    await send('Page.navigate',{url:base+'/transfer.html?qa='+width+'#view=statistics&'+fragment});
    await until("location.pathname==='/transfer.html' && Boolean(document.querySelector('#stats-vitals:not([open]) .stats-caption'))");
    assert.match(await js("document.querySelector('#stats-vitals .stats-caption').textContent"),/2 of 3 matches/);
    assert.equal(await js("Array.from(document.querySelector('#stats-jump').options).some(o=>o.value==='stats-vitals')"),true);
    await js("document.querySelector('#stats-vitals > summary').click()");
    assert.match(await js("document.querySelector('#stats-vitals .vitals-tiles').textContent"),/135 bpm.*500.*0\.35 km.*32 kcal/s);
    assert.equal(await js('document.documentElement.scrollWidth>innerWidth'),false);
    assert.equal(await js("document.querySelector('.vitals-recent').open"),false);
    assert.equal(await js("document.querySelector('.vitals-match').getClientRects().length"),0);
    await js("document.querySelector('.vitals-recent > summary').click()");
    assert.equal(await js("document.querySelector('.vitals-recent').open"),true);
    await js("document.querySelector('#stats-vitals .vitals-match').click()");
    await until("Boolean(document.querySelector('details[data-match-id=\"with-vitals\"][open] .vitals-slot'))");
    assert.match(await js("document.querySelector('.vitals-slot').textContent"),/112–172 bpm/);
    assert.equal(await js("document.querySelector('.vitals-rating').dataset.level"),'above');
    const focused="document.querySelector('details[data-match-id=\"with-vitals\"] .vitals-slot')";
    assert.match(await js(focused+'.textContent'),/125 bpm.*0\.00 km.*0\.70 km/s);
    assert.equal(await js("document.querySelectorAll('.vitals-slot').length"),2);
    assert.equal(await js('document.documentElement.scrollWidth>innerWidth'),false);
    hint={level:'above',sampledAtMs:Date.now()};
    await send('Page.navigate',{url:base+'/live.html?qa='+width+'#'+fragment});
    await until("location.search==='?qa="+width+"' && !document.querySelector('#live-intensity')?.hidden && Boolean(document.querySelector('#live-intensity')?.textContent)");
    assert.match(await js("document.querySelector('#live-intensity').textContent"),/above usual/);
    assert.equal(await js('document.documentElement.scrollWidth>innerWidth'),false);
  }
  phase='paused';
  await until("document.querySelector('#phase').textContent==='Paused' && document.querySelector('#live-intensity').hidden");
  phase='playing';hint={level:'below',sampledAtMs:Date.now()};
  await until("!document.querySelector('#live-intensity').hidden");
  failed=true;
  await until("document.querySelector('#live-intensity').hidden && document.querySelector('#connection').classList.contains('error')");
  failed=false;
  hint={level:'typical',sampledAtMs:Date.now()-8_500};
  await until("!document.querySelector('#live-intensity').hidden");
  hang=true;
  await until("document.querySelector('#live-intensity').hidden && !document.querySelector('#connection').classList.contains('error')",7000);
  assert.equal(await js("document.querySelector('#live-intensity').textContent"),'');
  hang=false;phase='finished';hint={level:'typical',sampledAtMs:Date.now()};
  await until("document.querySelector('#phase').textContent.startsWith('Final') && document.querySelector('#live-intensity').hidden",15_000);
  assert.deepEqual(errors,[]);
  console.log('Private journal + live bridge on 5 viewports; pause, failed poll, independent age-out and final cleanup passed ('+liveReads+' mock polls).');
} finally {
  socket?.close();chrome.kill();
  server.closeAllConnections();server.close();
}
