import test from "node:test";
import assert from "node:assert/strict";
import {DatabaseSync} from "node:sqlite";
import {readFileSync,readdirSync} from "node:fs";
import {createHash} from "node:crypto";
import {keepScoreInsights} from "../worker/owner-insights.mjs";
import {handleAnalytics} from "../worker/site-analytics.mjs";

test("Keep Score distinguishes accountless operation from currently valid temporary links",async()=>{
  const raw=new DatabaseSync(":memory:");
  const schema=readFileSync("drizzle/0000_woozy_bastion.sql","utf8");
  raw.exec(schema);
  const put=raw.prepare("INSERT INTO transfers (id,owner_hash,guest_hash,expires_at,incoming) VALUES (?,?,?,?,0)");
  const now=Date.now();
  put.run("expired","synthetic","synthetic",now-10000);
  put.run("current","synthetic","synthetic",now+10000);
  put.run("future","synthetic","synthetic",now+100000);
  put.run("ended","synthetic","synthetic",now+100000);
  raw.prepare("DELETE FROM transfers WHERE id=?").run("ended");
  const calls=[];
  const bindings={prepare(query){
    calls.push(query);
    const statement=raw.prepare(query);
    return {bind(t){assert.ok(Number.isSafeInteger(t));return {first:async()=>statement.get(t)}}};
  }};
  const result=await keepScoreInsights(bindings);
  assert.deepEqual(result.cards.map(({label,value})=>[label,value]),
    [["Synchronisierte Konten",0],["Gültige temporäre Handy-Links",2]]);
  assert.deepEqual(calls,["SELECT COUNT(*) AS n FROM transfers WHERE expires_at > ?"]);
  assert.match(result.note,/unabhängig vom gewählten Zeitraum/);
  assert.doesNotMatch(JSON.stringify(result),/expired|ended|synthetic/);
  raw.close();
});

test("owner dashboard renders the snapshot only after owner and password checks",async()=>{
  const sql=new DatabaseSync(":memory:");
  for(const name of readdirSync("drizzle").filter(x=>x.endsWith(".sql")).sort())
    sql.exec(readFileSync("drizzle/"+name,"utf8"));
  const secret="synthetic-link-identifier";
  sql.prepare("INSERT INTO transfers (id,owner_hash,guest_hash,expires_at,incoming) VALUES (?,?,?,?,0)")
    .run(secret,"synthetic","synthetic",Date.now()+10000);
  const utcDay=(daysAgo)=>new Date(Date.now()-daysAgo*86400000).toISOString().slice(0,10);
  const views=sql.prepare("INSERT INTO site_usage_daily (day,kind,source,country,n) VALUES (?,?,?,?,?)");
  views.run(utcDay(1),"landing","Google","AT",9);
  views.run(utcDay(3),"landing","Google","AT",7);
  views.run(utcDay(25),"landing","Google","AT",2);
  views.run(utcDay(1),"pwa","", "", 1012); // Not an enabled Keep Score chart or metric.
  const exchanges=sql.prepare("INSERT INTO site_usage_exchanges (day,kind,n) VALUES (?,?,?)");
  exchanges.run(utcDay(1),"phone-transfer",5);
  exchanges.run(utcDay(4),"live-share",3);
  sql.prepare("INSERT INTO site_usage_phone_link_daily (day,n) VALUES (?,?)").run(utcDay(1),4);
  const db={
    prepare(query){
      const stmt=sql.prepare(query);
      const op=(args)=>({all:async()=>({results:stmt.all(...args)}),run:async()=>({meta:stmt.run(...args)}),first:async()=>stmt.get(...args)});
      return {...op([]),bind:(...args)=>op(args)};
    },
    batch:async statements=>Promise.all(statements.map(s=>s.run())),
  };
  const host="https://keep-score.example.invalid", identity="operator@example.invalid";
  const config={name:"Keep Score",ownerEmailHash:createHash("sha256").update(identity).digest("hex"),
    pwa:false,phoneLinkTimeline:true,insights:keepScoreInsights,exchanges:["phone-transfer","live-share","referee-room"]};
  const signedIn={"oai-authenticated-user-id":"synthetic-owner","oai-authenticated-user-email":identity};
  const nav={"Sec-Fetch-Mode":"navigate","Sec-Fetch-Dest":"document"};
  const get=(path,headers={})=>handleAnalytics(new Request(host+path,{headers:{...nav,...headers}}),db,config);
  assert.doesNotMatch(await (await get("/admin")).text(),/Gültige temporäre Handy-Links/);
  assert.doesNotMatch(await (await get("/admin",signedIn)).text(),/Gültige temporäre Handy-Links/);

  const password="Only a synthetic long test password";
  const login=await handleAnalytics(new Request(host+"/admin/setup",{
    method:"POST",headers:{...signedIn,Origin:host},
    body:new URLSearchParams({password,confirm:password}),
  }),db,config);
  assert.equal(login.status,303);
  const authenticated={...signedIn,Cookie:login.headers.get("set-cookie").split(";")[0]};
  for(const range of [7,90]){
    const response=await get("/admin?tage="+range,authenticated);
    assert.equal(response.status,200);
    const page=await response.text();
    assert.match(page,/Synchronisierte Konten[\s\S]*?>0</);
    assert.match(page,/Gültige temporäre Handy-Links[\s\S]*?>1</);
    assert.doesNotMatch(page,new RegExp(secret));
    assert.doesNotMatch(page,/Gemeldete PWA-Starts|1[.\s]?012/);
    assert.match(page,/Landingpage-Aufrufe/);
    assert.match(page,/Datenaustausch mit der Website/);
    assert.match(page,/Werte als Tabelle/);
    assert.equal((page.match(/data-chart="timeline-bars"/g)??[]).length,3);
    assert.equal((page.match(/<rect class="timeline-bar"/g)??[]).length,5);
    assert.match(page,/<title>[^<]+Handy-Links erstmals geöffnet: 4<\/title>/);
    assert.ok(page.indexOf("Handy-Links im Verlauf")<page.indexOf("Konten und temporäre Links"));
    assert.ok(page.includes('data-grouping="'+(range===7?'day':'week')+'"'));
    if(range===7)assert.match(page,/<title>[^<]+Landingpage-Aufrufe: 9<\/title>/);
    else assert.match(page,/<title>[^<]+Landingpage-Aufrufe: 16<\/title>/);
  }
  sql.close();
});
