import { readFile, readdir, stat, unlink } from 'node:fs/promises';
import { createHash } from 'node:crypto';
import { resolve } from 'node:path';
import { ARCHIVED_APKS } from '../worker/apk-archive.mjs';
const root = resolve(import.meta.dirname, '..');
const source = resolve(root,'public/apks');
const target = resolve(root,'dist/client/apks');
const rows = JSON.parse(await readFile(resolve(root,'public/builds.json'),'utf8'));
const release = await readFile(resolve(root,'public/release.properties'),'utf8');
const current = /^apkUrl=.*\/apks\/([^\r\n]+)$/m.exec(release)?.[1];
if (!current || !rows.some(r => r.filename===current)) throw Error('Missing current release metadata');
const archivedNames = new Set();
const digest = data => createHash('sha256').update(data).digest('hex');
// Validate the entire allowlist before removing a single generated copy.
for (const row of ARCHIVED_APKS) {
  if (!/^(KeepScore|SquashTap)-\d+\.\d+\.\d+\.apk$/.test(row.filename) || row.filename===current || archivedNames.has(row.filename)) throw Error('Invalid archive entry');
  if (!rows.some(r => r.filename===row.filename && r.sha256===row.sha256 && r.sizeBytes===row.sizeBytes && r.versionCode===row.versionCode)) throw Error('Archive metadata differs');
  archivedNames.add(row.filename);
  for (const dir of [source,target]) {
    const data=await readFile(resolve(dir,row.filename));
    if(data.length!==row.sizeBytes || digest(data)!==row.sha256)throw Error('Historical APK differs: '+row.filename);
  }
}
for (const row of rows.filter(r=>!archivedNames.has(r.filename))) {
  const b=await readFile(resolve(target,row.filename));
  if(b.length!==row.sizeBytes || digest(b)!==row.sha256)throw Error('Retained APK differs: '+row.filename);
}
for (const row of ARCHIVED_APKS) await unlink(resolve(target,row.filename));
console.log('Excluded '+ARCHIVED_APKS.length+' verified archive copies from built dist only; all original files retained.');
