/** Run after npm run build; uses only a disposable local Worker and database. */
import assert from "node:assert/strict";
import {createRequire} from "node:module";
import {createHash} from "node:crypto";
import {readFileSync,readdirSync} from "node:fs";
import {resolve} from "node:path";
import {request as httpRequest} from "node:http";
import {setTimeout as delay} from "node:timers/promises";
const require=createRequire(import.meta.url);
const {Miniflare}=createRequire(require.resolve("wrangler/package.json"))("miniflare");
const workerRoot=resolve("dist/server");
const modules=["index.js",...readdirSync(workerRoot,{recursive:true}).filter(x=>x!=="index.js"&&/\.[cm]?js$/.test(x))];
// Only the copied executable fixture uses a made-up owner, never the build on disk.
const fixtureOwner="operator@example.invalid";
const siteOwner=readFileSync("worker/index.ts","utf8").match(/ownerEmailHash: "(UNCONFIGURED|[a-f0-9]{64})"/)[1];
const fixtureOwnerHash=createHash("sha256").update(fixtureOwner).digest("hex");
let swapped=false;
const miniflareModules=modules.map(x=>{
  const path=resolve(workerRoot,x), contents=readFileSync(path,"utf8");
  if(!contents.includes(siteOwner))return {type:"ESModule",path};
  swapped=true;
  return {type:"ESModule",path,contents:contents.replaceAll(siteOwner,fixtureOwnerHash)};
});
assert.ok(swapped,"fixture owner must be configured in compiled Worker");
const mf=new Miniflare({
  modules:miniflareModules,modulesRoot:workerRoot,
  compatibilityDate:"2026-05-15",compatibilityFlags:["nodejs_compat"],
  d1Databases:["DB"],r2Buckets:["BUCKET"],
  assets:{directory:"dist/client",routerConfig:{has_user_worker:true}},
});
try{
  const db=await mf.getD1Database("DB");
  for (const f of readdirSync("drizzle").filter(f=>f.endsWith(".sql")).sort())
    for(const sql of readFileSync("drizzle/"+f,"utf8").split("--> statement-breakpoint"))
      if(sql.trim())await db.prepare(sql).run();

  const nav={"sec-fetch-mode":"navigate","sec-fetch-dest":"document","user-agent":"Test Browser 1",
    referer:"https://github.com/example/?example=not-persisted"};
  // Node's Fetch API substitutes its own Sec-Fetch-Mode. Send the actual
  // browser navigation headers over the local Miniflare HTTP interface.
  const endpoint=await mf.ready;
  const request=(path,{headers={},method="GET",body}={})=>new Promise((resolve,reject)=>{
    const form=body instanceof URLSearchParams;
    const payload=body===undefined?undefined:(form?body.toString():JSON.stringify(body));
    const req=httpRequest(new URL(path,endpoint),{method,headers:{
      ...headers,...(payload===undefined?{}:{"Content-Type":form?"application/x-www-form-urlencoded":"application/json","Content-Length":Buffer.byteLength(payload)})
    }},res=>{
      const chunks=[];res.on("error",reject);res.on("data",chunk=>chunks.push(chunk));
      res.on("end",()=>resolve({
        status:res.statusCode,headers:new Headers(res.headers),
        async text(){return Buffer.concat(chunks).toString()},
      }));
    });req.on("error",reject);req.end(payload);
  });
  const landing=await request("/",{headers:nav});
  assert.equal(landing.status,200);
  assert.match(landing.headers.get("content-type")||"",/^text\/html/);
  assert.equal(await landing.text(),readFileSync("public/index.html","utf8"));

  const phoneNav={...nav,"user-agent":"Mozilla/5.0 (Android 15; Mobile) AppleWebKit/537.36"};
  const tabletNav={...nav,"user-agent":"Mozilla/5.0 (iPad; CPU OS 17_0 like Mac OS X) AppleWebKit/605.1"};
  const computerNav={...nav,"user-agent":"Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36"};
  for(const headers of [phoneNav,tabletNav,computerNav]){
    assert.equal((await request("/",{headers})).status,200);
  }
  assert.equal((await request("/admin",{headers:phoneNav})).status,200);
  assert.equal((await request("/",{headers:{...computerNav,"sec-purpose":"prefetch"}})).status,200);

  const alias=await request("/index.html?lang=de",{headers:nav});
  assert.equal(alias.status,308);
  assert.equal(new URL(alias.headers.get("location"),"https://test.local").pathname,"/");
  assert.equal(new URL(alias.headers.get("location"),"https://test.local").search,"?lang=de");

  const admin=await request("/admin",{headers:nav});
  assert.equal(admin.status,200);
  assert.match(admin.headers.get("cache-control")||"",/no-store/);
  const adminHtml=await admin.text();
  assert.match(adminHtml,/Mit ChatGPT anmelden/);
  assert.match(adminHtml,/Wear OS · Private Statistik/);
  assert.match(adminHtml,/--bg:#080d17;[^}]*--accent:#8ed3ff;[^}]*--card-radius:18px;--control-radius:13px/);
  assert.equal((await request("/admin")).status,200,"ordinary navigation without optional metadata can reach login");
  assert.equal((await request("/admin",{headers:{"sec-fetch-mode":"cors","sec-fetch-dest":"empty"}})).status,403);
  assert.equal((await request("/admin/android",{method:"POST"})).status,401);
  assert.equal((await request("/usage/analytics.js")).status,404);
  assert.equal((await request("/usage/event",{method:"POST",headers:{origin:endpoint.origin}})).status,404);

  const collector=await request("/usage/landing.js");
  assert.equal(collector.status,200);
  assert.match(await collector.text(),/visibilityState/);
  assert.match(await landing.text(), /src="\/usage\/landing\.js"/);
  assert.equal((await db.prepare("SELECT COUNT(*) n FROM site_usage_daily").first()).n,0,
    "only actual client reports count; document fetches do not double count");
  for(const headers of [nav,phoneNav,tabletNav,computerNav]){
    const received=await request("/usage/event",{
      method:"POST",headers:{origin:endpoint.origin,"sec-fetch-site":"same-origin","user-agent":headers["user-agent"]},
      body:new URLSearchParams({kind:"landing",source:"GitHub"}),
    });
    assert.equal(received.status,204);
  }

  const transfer=await request("/transfer.html",{headers:nav});
  assert.ok([200,301,302,307,308].includes(transfer.status),
    "bare phone link remains on the existing handler or canonical redirect");
  if (transfer.status!==200) assert.match(transfer.headers.get("location")||"",/\btransfer(?:\.html)?(?:\/?$|\?)/);
  assert.equal((await request("/favicon.svg")).status,200);
  assert.equal((await request("/release.properties")).status,200);
  assert.equal((await request("/",{method:"HEAD",headers:nav})).status,200);
  const relayId="a".repeat(32), liveId="b".repeat(32), roomId="c".repeat(32);
  const own="a".repeat(43), guest="b".repeat(43), third="c".repeat(43);
  const cipher="1."+"x".repeat(16)+"."+"y".repeat(40);
  const outgoing={id:relayId,ownerToken:own,guestToken:guest,cipher};
  const upload=(path,body,token)=>request(path,{method:"POST",body,headers:token?{Authorization:"Bearer "+token}:{}});
  const incomingPath=`/api/transfer/${relayId}/incoming`;
  assert.equal((await upload("/api/transfer",outgoing)).status,201);
  assert.equal((await upload("/api/transfer",outgoing)).status,409);
  assert.equal((await upload(incomingPath,{cipher},guest)).status,201);
  assert.equal((await upload(incomingPath,{cipher},guest)).status,409);
  assert.equal((await request(`/api/transfer/${relayId}/outgoing`,{headers:{Authorization:"Bearer "+guest}})).status,200);

  const live={id:liveId,ownerToken:own,viewerToken:guest,cipher};
  assert.equal((await upload("/api/live",live)).status,201);
  assert.equal((await upload("/api/live",live)).status,409);
  assert.equal((await request(`/api/live/${liveId}`,{headers:{Authorization:"Bearer "+guest}})).status,200);

  const room={id:roomId,writer:own,reader:guest,admin:third,joinCode:"ABCD012345",
    cipher,pairing:cipher+"p",watchJoin:true,final:false,revision:0};
  assert.equal((await upload("/api/rooms",room)).status,201);
  assert.equal((await upload("/api/rooms",room)).status,200);
  assert.equal((await request(`/api/rooms/${roomId}`,{headers:{Authorization:"Bearer "+guest}})).status,200);

  for(let tries=0; tries<12; tries++){
    const row=await db.prepare("SELECT source,n FROM site_usage_daily WHERE kind='landing'").first();
    const exchanges=await db.prepare("SELECT SUM(n) AS n FROM site_usage_exchanges").first();
    if(row?.n===4 && exchanges?.n===4)break;
    await delay(50);
  }
  assert.deepEqual((await db.prepare("SELECT source,n FROM site_usage_daily").all()).results,
    [{source:"GitHub",n:4}]);
  const deviceRows=(await db.prepare("SELECT * FROM site_usage_device_daily ORDER BY device").all()).results;
  assert.ok(deviceRows.every(x=>/^\d{4}-\d{2}-\d{2}$/.test(x.day) &&
    JSON.stringify(Object.keys(x).sort())===JSON.stringify(["day","device","kind","n"])));
  assert.deepEqual(deviceRows.map(({kind,device,n})=>[kind,device,n]),
    [["landing","computer",1],["landing","phone",1],["landing","tablet",1],["landing","unknown",1]]);
  const exchangeRows=(await db.prepare("SELECT * FROM site_usage_exchanges ORDER BY kind").all()).results;
  assert.ok(exchangeRows.every(x=>/^\d{4}-\d{2}-\d{2}$/.test(x.day) &&
    JSON.stringify(Object.keys(x).sort())===JSON.stringify(["day","kind","n"])));
  assert.deepEqual(exchangeRows.map(({kind,n})=>[kind,n]),
    [["live-share",1],["phone-transfer",2],["referee-room",1]]);
  const confirmOpen=()=>request(`/api/transfer/${relayId}/opened`,{
    method:"POST",headers:{origin:endpoint.origin,Authorization:"Bearer "+guest,"sec-fetch-site":"same-origin"},
  });
  assert.equal((await confirmOpen()).status,204);
  assert.equal((await confirmOpen()).status,204);
  assert.equal((await db.prepare("SELECT n FROM site_usage_phone_link_daily").first()).n,1);
  const loginHeaders={"oai-authenticated-user-id":"synthetic-owner","oai-authenticated-user-email":fixtureOwner};
  const password="Only a synthetic long test password";
  const setup=await request("/admin/setup",{method:"POST",
    headers:{...loginHeaders,origin:endpoint.origin},
    body:new URLSearchParams({password,confirm:password}),
  });
  assert.equal(setup.status,303);
  const cookie=setup.headers.get("set-cookie").split(";")[0];
  const ownerPage=await request("/admin?tage=7",{headers:{...nav,...loginHeaders,cookie}});
  assert.equal(ownerPage.status,200);
  const ownerHtml=await ownerPage.text();
  assert.match(ownerHtml,/Landingpage-Aufrufe/);
  assert.match(ownerHtml,/Datenaustausch mit der Website/);
  assert.match(ownerHtml,/Gültige temporäre Handy-Links/);
  assert.match(ownerHtml,/Werte als Tabelle/);
  assert.equal((ownerHtml.match(/data-chart="timeline-bars" data-grouping="day"/g)??[]).length,3);
  assert.equal((ownerHtml.match(/<rect class="timeline-bar"/g)??[]).length,5);
  assert.match(ownerHtml,/<title>[^<]+Handy-Links erstmals geöffnet: 1<\/title>/);
  assert.ok(ownerHtml.indexOf("Handy-Links im Verlauf")<ownerHtml.indexOf("Konten und temporäre Links"));
  assert.match(ownerHtml,/<title>[^<]+Landingpage-Aufrufe: 4<\/title>/);
  assert.doesNotMatch(ownerHtml,/Gemeldete PWA-Starts/);
  console.log("Keep Score built Worker: public landing counters, private owner bars after password, four accepted writes, and no PWA metric.");
}finally{await mf.dispose();}
