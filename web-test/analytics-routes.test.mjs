import test from "node:test";
import assert from "node:assert/strict";
import {isAnalyticsRoute,isPublicLanding} from "../worker/analytics-routes.mjs";

test("only the public marketing route contributes analytics", () => {
  assert.equal(isPublicLanding("/"), true);
  for (const path of ["/index.html","/support","/privacy.html","/transfer","/transfer.html","/api/transfer","/api/live","/api/rooms","/referee","/live","/watch-invite.html","/release.properties","/apks/KeepScore-0.23.22.apk","/admin/","/usage/event"]) {
    assert.equal(isPublicLanding(path), false, path);
  }
  assert.equal(isAnalyticsRoute("/admin"), true);
  assert.equal(isAnalyticsRoute("/admin/data"), true);
  assert.equal(isAnalyticsRoute("/usage/event"), true);
  assert.equal(isAnalyticsRoute("/usage/landing.js"), true);
  assert.equal(isAnalyticsRoute("/api/rooms"), false);
  assert.equal(isAnalyticsRoute("/administrator"), false);
});

test("only newly accepted data exchanges call the collector with a fixed category", async () => {
  const {acceptedExchangeCategory,observeExchangeResponse}=await import("../worker/analytics-routes.mjs");
  const session="0123456789abcdef0123456789abcdef";
  const allowed=[
    ["/api/transfer","phone-transfer"],
    [`/api/transfer/${session}/incoming/`,"phone-transfer"],
    ["/api/live","live-share"],
    ["/api/rooms","referee-room"],
  ];
  const pending=[],events=[],db={};
  const ctx={waitUntil(job){pending.push(job)}};
  const write=(...args)=>{events.push(args);throw Error("counter unavailable")};
  for(const [path,category] of allowed){
    const response=new Response("opaque", {status:201});
    assert.equal(acceptedExchangeCategory(path,"POST",201),category);
    assert.equal(observeExchangeResponse(path,"POST",response,db,ctx,write),response);
    for(const status of [200,204,400,401,403,404,409,429,503]){
      assert.equal(acceptedExchangeCategory(path,"POST",status),null);
    }
    for(const method of ["GET","HEAD","PUT","DELETE","PATCH"]){
      assert.equal(acceptedExchangeCategory(path,method,201),null);
    }
  }
  for(const path of [`/api/transfer/${session}/outgoing`, `/api/live/${session}`, `/api/rooms/${session}`, "/api/rooms/join", "/transfer.html", "/release.properties", "/apks/KeepScore-0.23.22.apk"]){
    assert.equal(acceptedExchangeCategory(path,"POST",201),null,path);
  }
  await Promise.all(pending);
  assert.deepEqual(events,allowed.map(([,category])=>[db,category]));
});
