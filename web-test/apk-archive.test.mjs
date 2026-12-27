import test from 'node:test';
import assert from 'node:assert/strict';
import { archivedApkResponse, ARCHIVED_APKS, APK_ARCHIVE_ORIGIN } from '../worker/apk-archive.mjs';
import { readFileSync } from 'node:fs';
const release = readFileSync(new URL('../public/release.properties',import.meta.url),'utf8');
const rows = JSON.parse(readFileSync(new URL('../public/builds.json',import.meta.url),'utf8'));
const request = (path, method='GET') => new Request('https://squash-tap-andrew.endruuu.chatgpt.site'+path,{method});
test('all archive entries match original manifest and redirect only to fixed archive without query',()=>{
  assert.equal(ARCHIVED_APKS.length,40);
  for(const entry of ARCHIVED_APKS){
    assert.deepEqual(rows.find(r=>r.filename===entry.filename),entry);
    for(const method of ['GET','HEAD']){
      const r=archivedApkResponse(request('/apks/'+entry.filename+'?token=private',method),release);
      assert.equal(r.status,302);assert.equal(r.headers.get('location'),APK_ARCHIVE_ORIGIN+'/apks/'+entry.filename);
      assert.equal(r.headers.get('referrer-policy'),'no-referrer');
    }
  }
});
test('all current and newer retained APKs, pilot and other routes stay direct',()=>{
  for(const entry of rows.filter(r=>!ARCHIVED_APKS.some(a=>a.filename===r.filename)))assert.equal(archivedApkResponse(request('/apks/'+entry.filename),release),null);
  for(const path of ['/release.properties','/pilot-updates/abc/release.properties','/pilot-updates/abc/KeepScore-0.8.0.apk','/apks/unknown.apk','/apks/%53quashTap-0.3.0.apk','/api/transfer'])assert.equal(archivedApkResponse(request(path),release),null);
  assert.equal(archivedApkResponse(request('/apks/'+ARCHIVED_APKS[0].filename,'POST'),release),null);
  assert.equal(archivedApkResponse(request('/apks/'+ARCHIVED_APKS[0].filename),'apkUrl=https://example.com/apks/'+ARCHIVED_APKS[0].filename),null);
});
