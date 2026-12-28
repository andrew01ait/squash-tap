import test,{beforeEach,afterEach} from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync,readdirSync} from 'node:fs';
import {createRequire} from 'node:module';
import {livePeriodComplete,validateLive} from '../public/live-data.mjs';
const require=createRequire(import.meta.url),wranglerRequire=createRequire(require.resolve('wrangler/package.json')),{Miniflare}=wranglerRequire('miniflare');
let mf,db;const id='11223344556677889900aabbccddeeff',owner='o'.repeat(43),viewer='v'.repeat(43),cipher='1.'+'i'.repeat(16)+'.'+'c'.repeat(80);
test('live winner display honours explicit completion and counted games on older watches',()=>{
  const d={sets:[1,1],setScores:[{a:11,b:5},{a:9,b:11},{a:8,b:3}]};
  assert.deepEqual(d.setScores.map((_,i)=>livePeriodComplete(d,i)),[true,true,false]);
  d.setScores[0].complete=false;
  assert.equal(livePeriodComplete(d,0),false);
  d.setScores[2].complete=true;
  assert.equal(livePeriodComplete(d,2),true);
});
beforeEach(async()=>{mf=new Miniflare({modules:true,scriptPath:'web-test/live-entry.mjs',compatibilityDate:'2026-05-15',d1Databases:['DB']});db=await mf.getD1Database('DB');for(const f of readdirSync('drizzle').filter(f=>f.endsWith('.sql')).sort())for(const sql of readFileSync('drizzle/'+f,'utf8').split('--> statement-breakpoint'))if(sql.trim())await db.prepare(sql).run();});
afterEach(async()=>mf.dispose());
const api=(path='',method='GET',token,body,extra={})=>mf.dispatchFetch('https://test.local/api/live'+path,{method,headers:{'Content-Type':'application/json',...(token?{Authorization:'Bearer '+token}:{}),...extra},...(body?{body:JSON.stringify(body)}:{})});
const create=()=>api('','POST',null,{id,ownerToken:owner,viewerToken:viewer,cipher});
test('audience can read only this opaque snapshot and never edit or end it',async()=>{assert.equal((await create()).status,201);assert.equal((await api('/'+id,'GET',viewer)).status,200);for(const method of ['PUT','DELETE'])assert.equal((await api('/'+id,method,viewer,{revision:2,cipher})).status,403);assert.equal((await api('/'+id,'GET',owner)).status,403);const row=await db.prepare('SELECT * FROM live_games').first();assert.equal(row.cipher,cipher);assert.equal(row.owner_hash.length,64);assert.notEqual(row.owner_hash,owner);assert.notEqual(row.viewer_hash,viewer);});
test('updates are ordered so a delayed score cannot overwrite a newer score',async()=>{await create();assert.equal((await api('/'+id,'PUT',owner,{revision:3,cipher})).status,200);assert.equal((await api('/'+id,'PUT',owner,{revision:2,cipher})).status,409);assert.equal((await api('/'+id,'PUT',owner,{revision:3,cipher})).status,409);assert.equal((await (await api('/'+id,'GET',viewer)).json()).revision,3);});
test('parallel updates leave the highest accepted revision',async()=>{await create();await Promise.all([2,5,3,4].map(revision=>api('/'+id,'PUT',owner,{revision,cipher})));assert.equal((await (await api('/'+id,'GET',viewer)).json()).revision,5);});
test('watch stop revokes the audience link',async()=>{await create();assert.equal((await api('/'+id,'DELETE',owner)).status,200);assert.equal((await api('/'+id,'GET',viewer)).status,404);assert.equal(await db.prepare('SELECT * FROM live_games').first(),null);});
test('expiry refuses reads and expired snapshots are removed on later creation',async()=>{const data=await (await create()).json();assert.ok(data.expiresAt-Date.now()>7.9*3600000);await db.prepare('UPDATE live_games SET expires_at=0').run();assert.equal((await api('/'+id,'GET',viewer)).status,404);assert.equal((await create()).status,201);assert.equal((await db.prepare('SELECT count(*) n FROM live_games').first()).n,1);});
test('missing or unrelated capabilities cannot read scores and there is no listing',async()=>{await create();assert.equal((await api('/'+id)).status,401);assert.equal((await api('/'+id,'GET','x'.repeat(43))).status,401);assert.equal((await api()).status,405);assert.equal((await api('/all','GET',viewer)).status,404);});
test('plaintext, oversized input, invalid revisions and cross-origin requests are refused',async()=>{assert.equal((await api('','POST',null,{id,ownerToken:owner,viewerToken:viewer,cipher:'Andrew 10–9'})).status,400);assert.equal((await api('','POST',null,{id,ownerToken:owner,viewerToken:viewer,cipher:'x'.repeat(50000)})).status,400);assert.equal((await api('','POST',null,{id,ownerToken:owner,viewerToken:viewer,cipher},{Origin:'https://evil.example'})).status,403);await create();for(const revision of [-1,1,2.5,2147483648])assert.equal((await api('/'+id,'PUT',owner,{revision,cipher})).status,400);});
test('responses prevent caching and cross-origin access',async()=>{await create();const r=await api('/'+id,'GET',viewer);assert.match(r.headers.get('Cache-Control'),/no-store/);assert.equal(r.headers.get('Access-Control-Allow-Origin'),null);assert.equal(r.headers.get('Referrer-Policy'),'no-referrer');});
test('link creation has a bounded per-IP rate without retaining raw IP',async()=>{for(let n=0;n<12;n++)assert.equal((await create()).status,n===0?201:409);assert.equal((await create()).status,429);const row=await db.prepare('SELECT * FROM transfer_rates').first();assert.equal(row.id.length,64);});
test('viewer validates sport, display values and bounds before rendering',()=>{const d={schema:1,sport:'pickleball',mode:'doubles',names:['Andrew + Partner','Alexandra Montgomery-Smith + Pat'],points:['10','9'],sets:[1,0],setScores:[{a:11,b:5,matchTie:false},{a:10,b:9,matchTie:false}],phase:'playing',server:2,serveName:'Partner',rules:'Traditional side-out',scoreCall:'10–9–2',winner:-1};assert.equal(validateLive(d),d);assert.equal(validateLive({...d,names:['A'.repeat(120)+' + '+'B'.repeat(120),'Opponent']}).names[0].length,243);for(const patch of [{sport:'football'},{points:['<script>','0']},{server:9},{names:['a'.repeat(261),'B']},{setScores:[]},{phase:'unknown'}])assert.throws(()=>validateLive({...d,...patch}));});

test('discard notices contain no names, scores or history',()=>{assert.deepEqual(validateLive({schema:1,phase:'discarded'}),{schema:1,phase:'discarded'});for(const extra of [{names:['Me','Pat']},{points:['10','9']},{matchId:'old'}])assert.throws(()=>validateLive({schema:1,phase:'discarded',...extra}));});

test('discard replaces the old ciphertext while preserving audience read-only access',async()=>{await create();const {seal,open,b64}=await import('../public/interchange.mjs');const key=b64(new Uint8Array(32).fill(9)),notice=await seal(id,'out',key,JSON.stringify({schema:1,phase:'discarded'}));assert.equal((await api('/'+id,'PUT',owner,{revision:2,cipher:notice})).status,200);const data=await (await api('/'+id,'GET',viewer)).json();assert.deepEqual(validateLive(JSON.parse(await open(id,'out',key,data.cipher))),{schema:1,phase:'discarded'});assert.notEqual(data.cipher,cipher);assert.equal((await api('/'+id,'PUT',viewer,{revision:3,cipher})).status,403);});

test('finished results get ten minutes and repeated updates do not extend the deadline',async()=>{const initial=await (await create()).json(),completedAt=Date.now()-2000;const first=await (await api('/'+id,'PUT',owner,{revision:2,cipher,completedAt})).json();assert.equal(first.expiresAt,completedAt+600000);assert.ok(first.expiresAt<initial.expiresAt);await api('/'+id,'PUT',owner,{revision:3,cipher,completedAt:Date.now()});assert.equal((await (await api('/'+id,'GET',viewer)).json()).expiresAt,first.expiresAt);await api('/'+id,'PUT',owner,{revision:4,cipher,completedAt:0});assert.equal((await (await api('/'+id,'GET',viewer)).json()).expiresAt,initial.expiresAt);const finishedAgain=await (await api('/'+id,'PUT',owner,{revision:5,cipher,completedAt:Date.now()})).json();assert.ok(finishedAgain.expiresAt>first.expiresAt);assert.equal((await api('/'+id,'PUT',owner,{revision:4,cipher,completedAt:0})).status,409);});
test('completion near the live expiry still leaves a full ten-minute final window',async()=>{await create();const short=Date.now()+3000;await db.prepare('UPDATE live_games SET expires_at=?,active_expires_at=?').bind(short,short).run();const completedAt=Date.now();assert.equal((await api('/'+id,'PUT',owner,{revision:2,cipher,completedAt})).status,200);const result=await (await api('/'+id,'GET',viewer)).json();assert.equal(result.expiresAt,completedAt+600000);assert.ok(result.expiresAt>short);});
test('a delayed offline completion expires against the completion time',async()=>{await create();assert.equal((await api('/'+id,'PUT',owner,{revision:2,cipher,completedAt:Date.now()-660000})).status,200);assert.equal((await api('/'+id,'GET',viewer)).status,404);});
test('old links retain their live expiry and recover it on Undo',async()=>{const initial=await (await create()).json();await db.prepare('UPDATE live_games SET active_expires_at=NULL').run();await api('/'+id,'PUT',owner,{revision:2,cipher});assert.equal((await (await api('/'+id,'GET',viewer)).json()).expiresAt,initial.expiresAt);await api('/'+id,'PUT',owner,{revision:3,cipher,completedAt:Date.now()});await api('/'+id,'PUT',owner,{revision:4,cipher,completedAt:0});assert.equal((await (await api('/'+id,'GET',viewer)).json()).expiresAt,initial.expiresAt);for(const completedAt of [-1,'now',0.5,Number.MAX_SAFE_INTEGER+1])assert.equal((await api('/'+id,'PUT',owner,{revision:5,cipher,completedAt})).status,400);assert.equal((await api('/'+id,'PUT',viewer,{revision:5,cipher,completedAt:0})).status,403);});
test('starting a finished broadcast gives ten minutes rather than eight hours',async()=>{const completedAt=Date.now();const r=await api('','POST',null,{id,ownerToken:owner,viewerToken:viewer,cipher,completedAt});assert.equal(r.status,201);assert.equal((await r.json()).expiresAt,completedAt+600000);});
test('previous meetings and final results are validated with bounded scores and dates',()=>{const d={schema:1,sport:'squash',mode:'singles',names:['Me','Pat'],points:['11','9'],sets:[2,0],setScores:[{a:11,b:9,matchTie:false}],phase:'finished',server:-1,serveName:'',rules:'PAR 11',scoreCall:'',winner:0,retiredPlayer:-1,headToHead:{won:2,lost:1,last:{date:'2026-11-10',sets:[2,1],scores:[{a:11,b:4,matchTie:false,complete:true}],winner:0,retiredPlayer:-1}}};assert.equal(validateLive(d),d);for(const patch of [{won:10001},{won:-1},{won:0,lost:0},{last:{...d.headToHead.last,date:'2026-02-31'}},{last:{...d.headToHead.last,scores:[]}},{last:{...d.headToHead.last,retiredPlayer:5}}])assert.throws(()=>validateLive({...d,headToHead:{...d.headToHead,...patch}}));assert.throws(()=>validateLive({...d,winner:-1}));assert.throws(()=>validateLive({...d,finishedAt:-1}));assert.equal(validateLive({...d,headToHead:undefined}).phase,'finished');});

test('relay gates separately encrypted charts, purges expiration, and idle opt-out without removing score',async()=>{
 const {seal,open,b64}=await import('../public/interchange.mjs');
 const key=b64(new Uint8Array(32).fill(7));
 const score={schema:1,sport:'squash',mode:'singles',names:['Demo A','Demo B'],points:['9','7'],sets:[1,0],setScores:[{a:9,b:7,matchTie:false}],phase:'playing',server:0,serveName:'Demo A',rules:'PAR 11',scoreCall:'',winner:-1};
 const chart={observedMinute:Math.floor(Date.now()/60_000),timeline:{schema:1,minutes:1,rows:[[0,130,20,3.2]],ends:[]}};
 const encrypted=await seal(id,'out',key,JSON.stringify(score)),chartCipher=await seal(id,'chart',key,JSON.stringify(chart));
 const fields={chartCipher,chartExpiresAt:Date.now()+60000000};
 assert.equal((await api('','POST',null,{id,ownerToken:owner,viewerToken:viewer,cipher:encrypted,...fields})).status,201);
 const read=async()=>{const r=await api('/'+id,'GET',viewer);assert.match(r.headers.get('Cache-Control'),/no-store/);const data=await r.json();return {data,score:JSON.parse(await open(id,'out',key,data.cipher))};};
 for(const frame of await Promise.all([read(),read()])){
  assert.equal(frame.score.vitalChart,undefined);assert.deepEqual(JSON.parse(await open(id,'chart',key,frame.data.chartCipher)),chart);
  assert.ok(frame.data.chartExpiresAt-Date.now()<=180000);await assert.rejects(open(id,'out',key,frame.data.chartCipher));
 }
 // A caller can decrypt only an envelope the relay still supplies; no UI trust needed.
 await db.prepare('UPDATE live_games SET chart_expires_at=? WHERE id=?').bind(Date.now()-1,id).run();
 const expired=await read();assert.equal(expired.data.chartCipher,undefined);assert.deepEqual(expired.score.points,['9','7']);
 assert.equal((await db.prepare('SELECT chart_cipher FROM live_games').first()).chart_cipher,null);
 assert.equal((await api('/'+id,'PUT',owner,{revision:2,cipher:encrypted,...fields})).status,200);
 assert.equal((await read()).data.chartCipher,chartCipher);
 assert.equal((await api('/'+id,'PUT',owner,{revision:3,cipher:encrypted})).status,200);
 for(const frame of await Promise.all([read(),read()])){assert.deepEqual(frame.score.points,['9','7']);assert.equal(frame.data.chartCipher,undefined);}
 assert.equal((await db.prepare('SELECT chart_cipher FROM live_games').first()).chart_cipher,null);
 assert.equal((await api('/'+id,'GET','z'.repeat(43))).status,401);
 // Valid finished envelope never extends beyond existing final link TTL.
 const completed=Date.now()-4000;
 assert.equal((await api('/'+id,'PUT',owner,{revision:4,cipher:encrypted,completedAt:completed,...fields})).status,200);
 const final=(await read()).data;assert.equal(final.chartExpiresAt,completed+600000);assert.equal(final.chartExpiresAt,final.expiresAt);
 await db.prepare('UPDATE live_games SET expires_at=? WHERE id=?').bind(Date.now()-1,id).run();
 assert.equal((await api('/'+id,'GET',viewer)).status,404);
});

test('additive chart migration preserves an existing legacy broadcast and old owner updates',async()=>{
 const legacy=new Miniflare({modules:true,scriptPath:'web-test/live-entry.mjs',compatibilityDate:'2026-05-15',d1Databases:['DB']});
 try{
  const old=await legacy.getD1Database('DB'),files=readdirSync('drizzle').filter(f=>f.endsWith('.sql')).sort();
  for(const f of files.filter(f=>!f.startsWith('0009_')))for(const sql of readFileSync('drizzle/'+f,'utf8').split('--> statement-breakpoint'))if(sql.trim())await old.prepare(sql).run();
  const sha=async v=>Array.from(new Uint8Array(await crypto.subtle.digest('SHA-256',new TextEncoder().encode(v))),b=>b.toString(16).padStart(2,'0')).join('');
  const now=Date.now(),expiry=now+1800000;
  await old.prepare('INSERT INTO live_games(id,owner_hash,viewer_hash,expires_at,active_expires_at,revision,cipher,updated_at) VALUES(?,?,?,?,?,7,?,?)').bind(id,await sha(owner),await sha(viewer),expiry,expiry,cipher,now).run();
  for(const f of files.filter(f=>f.startsWith('0009_')))for(const sql of readFileSync('drizzle/'+f,'utf8').split('--> statement-breakpoint'))if(sql.trim())await old.prepare(sql).run();
  const oldApi=(method,token,body)=>legacy.dispatchFetch('https://test.local/api/live/'+id,{method,headers:{'Content-Type':'application/json',Authorization:'Bearer '+token},...(body?{body:JSON.stringify(body)}:{})});
  const read=await (await oldApi('GET',viewer)).json();
  assert.equal(read.cipher,cipher);assert.equal(read.revision,7);assert.equal(read.expiresAt,expiry);assert.equal(read.chartCipher,undefined);
  assert.equal((await oldApi('PUT',owner,{revision:8,cipher})).status,200);
  const updated=await (await oldApi('GET',viewer)).json();assert.equal(updated.revision,8);assert.equal(updated.chartCipher,undefined);assert.equal(updated.expiresAt,expiry);
 }finally{await legacy.dispose();}
});
