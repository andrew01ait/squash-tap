import {test} from 'node:test';
import assert from 'node:assert/strict';
import {sourceDownloadAlias} from '../worker/source-download.mjs';
const release='schema=1\nversionName=0.23.25\nversionCode=74';
test('both legacy and canonical GET and HEAD URLs preserve current release source via its GitHub snapshot, without leaking queries',()=>{
  for(const path of ['/SquashTap-source.zip','/KeepScore-source.zip'])for(const method of ['GET','HEAD']){
    const r=sourceDownloadAlias(new Request('https://keep-score.example'+path+'?private=not-forwarded',{method}),release);
    assert.equal(r.status,302);assert.equal(r.headers.get('Location'),'https://github.com/andrew01ait/squash-tap/archive/refs/heads/source-0.23.25.zip');assert.equal(r.headers.get('Cache-Control'),'no-store');assert.equal(r.headers.get('Referrer-Policy'),'no-referrer');
  }
  assert.equal(sourceDownloadAlias(new Request('https://keep-score.example/KeepScore-source.zip'),'versionName=invalid').status,503);
});
test('future releases use their respective snapshot; APK history, pilot and unrelated routes unchanged',()=>{
  assert.equal(sourceDownloadAlias(new Request('https://keep-score.example/KeepScore-source.zip'),'versionName=0.23.26').headers.get('Location'),'https://github.com/andrew01ait/squash-tap/archive/refs/heads/source-0.23.26.zip');
  for(const path of ['/apks/KeepScore-0.23.25.apk','/pilot-updates/retained.apk','/transfer.html','/api/live'])assert.equal(sourceDownloadAlias(new Request('https://keep-score.example'+path),release),null);
  assert.equal(sourceDownloadAlias(new Request('https://keep-score.example/SquashTap-source.zip',{method:'POST'}),release),null);
});
