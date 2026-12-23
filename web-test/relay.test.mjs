import test,{beforeEach,afterEach} from 'node:test';import assert from 'node:assert/strict';import {readFileSync} from 'node:fs';import {createRequire} from 'node:module';
const require=createRequire(import.meta.url),wranglerRequire=createRequire(require.resolve('wrangler/package.json')),{Miniflare}=wranglerRequire('miniflare');
let mf,db,bucket;const id='00112233445566778899aabbccddeeff',owner='o'.repeat(43),guest='g'.repeat(43),cipher='1.'+'i'.repeat(16)+'.'+'c'.repeat(80);
beforeEach(async()=>{mf=new Miniflare({modules:true,scriptPath:'web-test/relay-entry.mjs',compatibilityDate:'2026-05-15',d1Databases:['DB'],r2Buckets:['BUCKET']});db=await mf.getD1Database('DB');bucket=await mf.getR2Bucket('BUCKET');for(const file of ['0000_woozy_bastion.sql','0008_site_usage_phone_links.sql'])for(const sql of readFileSync('drizzle/'+file,'utf8').split('--> statement-breakpoint'))if(sql.trim())await db.prepare(sql).run();});
afterEach(async()=>{await mf.dispose();});
async function api(path='',method='GET',token,body,headers={}){return mf.dispatchFetch('https://test.local/api/transfer'+path,{method,headers:{'Content-Type':'application/json',...(token?{Authorization:'Bearer '+token}:{}),...headers},...(body?{body:JSON.stringify(body)}:{})});}
async function create(){return api('','POST',null,{id,ownerToken:owner,guestToken:guest,cipher});}
test('creates opaque expiring payload, hashes tokens and exposes neither key nor data',async()=>{const response=await create();assert.equal(response.status,201);const result=await response.json();assert.equal(result.ttlSeconds,600);const stored=await db.prepare('SELECT * FROM transfers').first();assert.notEqual(stored.owner_hash,owner);assert.equal(stored.owner_hash.length,64);assert.ok(stored.expires_at>Date.now());const listed=await bucket.list();assert.equal(listed.objects.length,1);assert.equal(await (await bucket.get(listed.objects[0].key)).text(),cipher);});
test('journal sessions expire after one hour and sending edits keeps the original deadline',async()=>{
  const started=Date.now(),r=await api('','POST',null,{id,ownerToken:owner,guestToken:guest,cipher,journal:true});
  assert.equal(r.status,201);
  const journal=await r.json();
  assert.equal(journal.ttlSeconds,3600);
  assert.ok(journal.expiresAt>=started+3600000&&journal.expiresAt<=Date.now()+3600000);
  assert.equal((await api('/'+id+'/incoming','POST',guest,{cipher})).status,201);
  assert.equal((await (await api('/'+id+'/incoming','GET',owner)).json()).expiresAt,journal.expiresAt);
  const backupId='aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa';
  const backup=await api('','POST',null,{id:backupId,ownerToken:owner,guestToken:guest,cipher:'2'+cipher.slice(1),journal:true});
  assert.equal(backup.status,201);assert.equal((await backup.json()).ttlSeconds,600);
});
test('phone can fetch outgoing content but cannot receive watch-side input',async()=>{await create();assert.equal((await api('/'+id+'/outgoing','GET',guest)).status,200);assert.equal((await api('/'+id+'/incoming','GET',guest)).status,403);assert.equal((await api('/'+id+'/outgoing','GET',owner)).status,403);});
test('unknown and absent capabilities cannot read content',async()=>{await create();assert.equal((await api('/'+id+'/outgoing','GET','x'.repeat(43))).status,401);assert.equal((await api('/'+id+'/outgoing')).status,401);});
test('incoming changes are one-shot and owner receives exactly the encrypted data',async()=>{await create();assert.equal((await api('/'+id+'/incoming','GET',owner)).status,409);assert.equal((await api('/'+id+'/incoming','POST',owner,{cipher})).status,403);assert.equal((await api('/'+id+'/incoming','POST',guest,{cipher})).status,201);assert.equal((await api('/'+id+'/incoming','POST',guest,{cipher})).status,409);const r=await api('/'+id+'/incoming','GET',owner);assert.equal((await r.json()).cipher,cipher);});
test('watch can end and erase a transfer, phone cannot erase pending changes',async()=>{await create();assert.equal((await api('/'+id,'DELETE',guest)).status,403);assert.equal((await api('/'+id,'DELETE',owner)).status,200);assert.equal((await bucket.list()).objects.length,0);assert.equal((await api('/'+id+'/outgoing','GET',guest)).status,404);});
test('expired sessions are inaccessible and expired objects are cleaned on traffic',async()=>{await create();await db.prepare('UPDATE transfers SET expires_at=? WHERE id=?').bind(Date.now()-1,id).run();await bucket.put('transfers/0000000000001/expired/out','opaque');assert.equal((await api('/'+id+'/outgoing','GET',guest)).status,404);assert.equal(await bucket.get('transfers/0000000000001/expired/out'),null);assert.equal(await db.prepare('SELECT * FROM transfers WHERE id=?').bind(id).first(),null);});
test('untrusted origins and malformed envelopes are refused',async()=>{assert.equal((await api('','POST',null,{id,ownerToken:owner,guestToken:guest,cipher},{Origin:'https://evil.example'})).status,403);assert.equal((await api('','POST',null,{id,ownerToken:owner,guestToken:guest,cipher:'plaintext name'})).status,400);assert.equal((await api('/not-an-id','GET',guest)).status,404);});
test('oversized bodies are bounded before storage',async()=>{const response=await api('','POST',null,{id,ownerToken:owner,guestToken:guest,cipher:'x'.repeat(1500700)});assert.equal(response.status,400);assert.equal((await bucket.list()).objects.length,0);});
test('creation rate is bounded without storing raw IP addresses',async()=>{for(let n=0;n<12;n++){const r=await create();assert.equal(r.status,n===0?201:409);}assert.equal((await create()).status,429);const row=await db.prepare('SELECT * FROM transfer_rates').first();assert.equal(row.id.length,64);});
test('responses forbid caching and do not expose CORS access',async()=>{await create();const r=await api('/'+id+'/outgoing','GET',guest);assert.match(r.headers.get('Cache-Control'),/no-store/);assert.equal(r.headers.get('Access-Control-Allow-Origin'),null);assert.equal(r.headers.get('Referrer-Policy'),'no-referrer');});
test('phone-open confirmations are guest-only and once per valid link, even when concurrent',async()=>{
  await create();
  const path='/'+id+'/opened', origin={Origin:'https://test.local'}, sameOrigin={'Sec-Fetch-Site':'same-origin'};
  const count=async()=>Number((await db.prepare('SELECT COALESCE(SUM(n),0) AS n FROM site_usage_phone_link_daily').first()).n);
  assert.equal((await api('/'+id+'/outgoing','GET',guest)).status,200);
  assert.equal(await count(),0);
  assert.equal((await api(path,'POST',guest,null,{Origin:'https://other.invalid'})).status,403);
  assert.equal((await api(path,'POST',guest,null,{...origin,'Sec-Fetch-Site':'cross-site'})).status,403);
  assert.equal((await api(path,'POST',guest,null,{...origin,'Sec-Purpose':'prefetch'})).status,403);
  assert.equal((await api(path,'POST',guest,{fake:'should not be accepted'},origin)).status,403);
  assert.equal((await api(path,'GET',guest,null,origin)).status,405);
  assert.equal((await api(path,'POST',owner,null,origin)).status,403);
  assert.equal((await api(path,'POST','x'.repeat(43),null,origin)).status,401);
  assert.equal(await count(),0);
  const first=await Promise.all([
    api(path,'POST',guest,null,origin),
    api(path,'POST',guest,null,{...sameOrigin,Origin:'null'}),
  ]);
  assert.deepEqual(first.map(r=>r.status),[204,204]);
  assert.equal(await count(),1);
  assert.deepEqual(Object.keys(await db.prepare('SELECT * FROM site_usage_phone_link_daily').first()).sort(),['day','n']);
  assert.equal((await api(path,'POST',guest,null,origin)).status,204);
  assert.equal(await count(),1);
  await db.prepare('UPDATE transfers SET expires_at=? WHERE id=?').bind(Date.now()-1,id).run();
  assert.equal((await api(path,'POST',guest,null,origin)).status,404);
  assert.equal(await count(),1);
});
