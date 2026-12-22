/** Development-only synthetic watch. This module is removed from production builds. */
import {handleLive} from '../worker/live.mjs';
import {handleRooms} from '../worker/rooms.mjs';
import {roomKey,sealSnapshot} from '../public/referee-store.mjs';
import {handleTransfer} from '../worker/relay.mjs';
import {seal,open,b64,writeCsv} from '../public/interchange.mjs';
const fullBackup="{\"application\":\"Keep Score\",\"package\":\"at.andrew.squashtap\",\"schema\":1,\"createdAt\":\"2026-11-11T07:33:35.112601130Z\",\"payload\":\"S1NCMQAAAFtCNDpBQmROTVh4amRYSnlaVzUwTFdKaFkydDFjSHd6ZkRGOFFnQUFBQUFBQUFBQUFBR2h5WWJFMVFBQUFBQUFBQUFBQUFkRmRHTXZWVlJEQVFBQUFBQUFBQUFBAAAAn08xOkFBQUFBUUFrTXpWbE5HUm1NV0V0Tm1Ga1lTMDBNalV4TFRnM05UQXRORFJsTjJNMlpESXpZall5QUE1S3c3eHlaMlZ1SU8yZ3ZPMi91QUFBQUFBQkFBNWpkWEp5Wlc1MExXSmhZMnQxY0FBa016VmxOR1JtTVdFdE5tRmtZUzAwTWpVeExUZzNOVEF0TkRSbE4yTTJaREl6WWpZeQAAAAEAAAAHbXlfbmFtZQAAAAZBbmRyw6k\",\"sha256\":\"F3s7rVBVOXaPgU7d8raKMOXzf1wipO06-nysLKwtMiA\"}";
const owner='w'.repeat(43),guest='p'.repeat(43),key=b64(new Uint8Array(32).fill(7));
function audienceScore(phase='playing'){
 const final=phase==='finished';return {schema:1,matchId:'audience-preview',sport:'pickleball',mode:'doubles',names:['André + Partner','Alexandra Montgomery-Smith + Pat'],points:final?['11','9']:['10','9'],sets:final?[2,1]:[1,0],setScores:final?[{a:11,b:5,matchTie:false},{a:6,b:11,matchTie:false},{a:11,b:9,matchTie:false}]:[{a:11,b:5,matchTie:false},{a:10,b:9,matchTie:false}],bestOf:3,server:final?-1:2,serveName:final?'':'Partner',scoreCall:final?'':'10–9–2',phase,winner:final?0:-1,retiredPlayer:-1,rules:'Traditional side-out · to 11, win by two',headToHead:{won:3,lost:2,last:{date:'2026-11-07',sets:[1,2],scores:[{a:11,b:8,matchTie:false,complete:true},{a:7,b:11,matchTie:false,complete:true},{a:9,b:11,matchTie:false,complete:true}],winner:1,retiredPlayer:-1}}};
}
export async function preview(request,env){
 const url=new URL(request.url);
 if(url.pathname==='/__transfer-preview/web-layout'){
  const pages={
   landing:'/',audience:'/__transfer-preview/live',referee:'/__transfer-preview/referee',
   journal:'/__transfer-preview/?view=results',players:'/__transfer-preview/?view=opponents',
   backup:'/__transfer-preview/?view=backup',diagnostics:'/__transfer-preview/diagnostics'
  };
  const name=url.searchParams.get('screen')||'journal';
  if(!Object.hasOwn(pages,name))return new Response('Unknown fixture',{status:404});
  const sizes=[['Small phone',320,690],['Phone',393,852],['Landscape phone',852,393],['Foldable',674,780],['Tablet portrait',768,1024],['Tablet landscape',1024,768]];
  const controls=sizes.map(([label,width,height])=>`<button type="button" data-w="${width}" data-h="${height}">${label}</button>`).join('');
  const views=Object.keys(pages).map(key=>`<a href="?screen=${key}">${key}</a>`).join('');
  const html=`<!doctype html><meta charset="utf-8"><title>Keep Score responsive QA</title>
   <style>body{margin:12px;background:#263449;color:white;font:14px system-ui}nav{display:flex;flex-wrap:wrap;gap:8px;margin-bottom:8px}button,a{padding:6px 10px;color:#edf4ff;background:#132337;border:1px solid #64819c;border-radius:4px}iframe{display:block;border:0;background:#101725}</style>
   <nav aria-label="Screens">${views}</nav><nav aria-label="Viewport">${controls}</nav>
   <iframe title="Application" width="393" height="852" src="${pages[name]}"></iframe>
   <script>const frame=document.querySelector('iframe');for(const button of document.querySelectorAll('button'))button.onclick=()=>{frame.width=button.dataset.w;frame.height=button.dataset.h}</script>`;
  return new Response(html,{headers:{'Content-Type':'text/html; charset=utf-8','Cache-Control':'no-store'}});
 }
 if(url.pathname==='/__transfer-preview/phone-journal'){
  const id=crypto.randomUUID().replaceAll('-','');
  const names=['Élodie','Alex','Bea','Chris','Diego','Mira','Noah','Zoe','Alex'];
  const playerId=name=>'fixture-'+names.indexOf(name);
  const rows=names.map((name,i)=>{
    const date=new Date(Date.now()-(i+1)*86_400_000).toISOString().slice(0,10);
    const score=i===0?[3,1,11,8,7,11,11,7,11,5]:i%3===0?[2,3,11,9,7,11,11,5,8,11,9,11]:[3,0,11,8,11,9,11,5];
    const row=Array(23).fill('');
    row.splice(0,13,'1','sample-'+i,date,String(names.length-i),playerId(name),name,'5',date+'T12:00:00Z',date+'T12:24:00Z','Europe/Vienna','1440',...score.slice(0,2).map(String));
    row.splice(13,score.length-2,...score.slice(2).map(String));
    return row;
  });
  const pointReplay={schema:1,matches:{'sample-0':[
    {rallies:'RRRBRRBRRR'+'B'.repeat(9)},
    {rallies:'BRBRBRBRBRBRBR'+'RRRR'},
    {rallies:'RRRRBBRRR'+'B'.repeat(9)},
    {rallies:'RRRBBRR'+'B'.repeat(9)},
  ]}};
  const matchVitals=Object.fromEntries(rows.slice(0,-1).map((row,i)=>[row[1],{avgBpm:i?133+i:155,minBpm:105,maxBpm:172,steps:950+i*58,kcal:199+i*14,activeSeconds:1440}]));
  const payload={myName:'Cameron',supportsYourName:true,supportsResultEdits:true,totalResults:rows.length,schema:1,sessionId:id,
   opponents:[...new Set(names)].map(name=>({name,id:playerId(name),archived:false,sports:['squash']})),csv:writeCsv(rows),pointReplay,matchVitals};
  const cipher=await seal(id,'out',key,JSON.stringify(payload));
  const created=await handleTransfer(new Request(url.origin+'/api/transfer',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({id,ownerToken:owner,guestToken:guest,cipher})}),env);
  if(!created.ok)return created;
  const view=url.searchParams.get('view')==='statistics'?'statistics':'results';
  const dest='/transfer.html#view='+view+'&id='+id+'&p='+guest+'&k='+key;
  const w=url.searchParams.get('width');
  if(!['320','393','852'].includes(w))return Response.redirect(url.origin+dest,302);
  return new Response('<!doctype html><meta charset="utf-8"><title>Synthetic Keep Score journal</title><style>body{margin:8px;background:#243648}iframe{display:block;border:0}</style><iframe title="Phone journal" width="'+w+'" height="'+(w==='852'?393:840)+'" src="'+dest.replaceAll('&','&amp;')+'"></iframe>',{headers:{'Content-Type':'text/html; charset=utf-8','Cache-Control':'no-store'}});
 }
 if(url.pathname==='/__transfer-preview/diagnostics'){
  const report='Keep Score · Wear OS\nApplication 0.18.1\n\nMatch screen\nSquash · best of 3\n\nConnection\nLast public score received successfully.';
  const stream=new Blob([report]).stream().pipeThrough(new CompressionStream('gzip'));
  const bytes=new Uint8Array(await new Response(stream).arrayBuffer());
  return Response.redirect(url.origin+'/diagnostics.html#d='+b64(bytes),302);
 }
 if(url.pathname==='/__transfer-preview/referee'){
  const id=crypto.randomUUID().replaceAll('-',''), random=()=>b64(crypto.getRandomValues(new Uint8Array(32)));
  const writer=random(),reader=random(),secret=random(),refereeInvite=random(),joinCode=id.slice(0,10).toUpperCase();
  const snapshot={schema:1,match:'M1|'+id+'|3|1|',labels:['Cameron','Noémie','',''],startedAt:0,finishedAt:0,zone:'',final:false};
  const cipher=await sealSnapshot(await roomKey(secret),id,snapshot);
  const context='KeepScore:pair:1:'+joinCode;
  const pairingKey=await crypto.subtle.importKey('raw',await crypto.subtle.digest('SHA-256',new TextEncoder().encode(context)),'AES-GCM',false,['encrypt']);
  const iv=crypto.getRandomValues(new Uint8Array(12));
  const encrypted=await crypto.subtle.encrypt({name:'AES-GCM',iv,additionalData:new TextEncoder().encode(context)},pairingKey,new TextEncoder().encode(JSON.stringify({id,key:secret,managed:true})));
  const pairing='1.'+b64(iv)+'.'+b64(new Uint8Array(encrypted));
  const create=await handleRooms(new Request(url.origin+'/api/rooms',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({id,writer,reader,refereeInvite,admin:random(),joinCode,pairing,watchJoin:false,cipher,revision:0,final:false})}),env);
  if(!create.ok)return create;
  return Response.redirect(url.origin+'/referee-join.html#'+new URLSearchParams({id,invite:refereeInvite,key:secret}),302);
 }

 if(url.pathname.endsWith('/landing-layouts')){
  const width=url.searchParams.get('narrow')==='1'?320:393,src=url.origin+'/index.html?landing-preview='+width+'#live-scores';
  return new Response('<!doctype html><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Live streaming section layout QA</title><style>body{margin:16px;background:#253148;color:white;font:14px system-ui;display:flex;gap:18px}iframe{border:1px solid #63738a;border-radius:14px;display:block}h2{font-size:14px;margin:0 0 8px}</style><section><h2>Portrait · '+width+' × 852 CSS px</h2><iframe title="Portrait landing" width="'+width+'" height="852" src="'+src+'"></iframe></section><section><h2>Landscape · 852 × 393 CSS px</h2><iframe title="Landscape landing" width="852" height="393" src="'+src+'"></iframe></section>',{headers:{'Content-Type':'text/html; charset=utf-8','Cache-Control':'no-store'}});
 }

 if(['/audience-discard','/audience-stop','/audience-finish','/audience-resume','/audience-expire'].some(p=>url.pathname.endsWith(p))){
  const id=url.searchParams.get('id');if(request.method!=='POST'||!/^[a-f0-9]{32}$/.test(id))return new Response('Invalid synthetic action',{status:400});
  if(url.pathname.endsWith('/audience-expire')){await env.DB.prepare('UPDATE live_games SET expires_at=? WHERE id=?').bind(Date.now()+5000,id).run();return new Response('Synthetic expiry set');}
  if(url.pathname.endsWith('/audience-stop'))return handleLive(new Request(url.origin+'/api/live/'+id,{method:'DELETE',headers:{Authorization:'Bearer '+owner}}),env);
  const phase=url.pathname.endsWith('/audience-finish')?'finished':url.pathname.endsWith('/audience-resume')?'playing':'discarded',row=await env.DB.prepare('SELECT revision FROM live_games WHERE id=?').bind(id).first();const cipher=await seal(id,'out',key,JSON.stringify(phase==='discarded'?{schema:1,phase}:audienceScore(phase)));return handleLive(new Request(url.origin+'/api/live/'+id,{method:'PUT',headers:{Authorization:'Bearer '+owner,'Content-Type':'application/json'},body:JSON.stringify({revision:(row?.revision||1)+1,cipher,...(phase==='discarded'?{}:{completedAt:phase==='finished'?Date.now():0})})}),env);
 }
 if(url.pathname.endsWith('/live')||url.pathname.endsWith('/audience-layouts')||url.pathname.endsWith('/live-controls')){
  const id=crypto.randomUUID().replaceAll('-','');const score=audienceScore(url.searchParams.get('phase')==='finished'?'finished':'playing');
  if(url.searchParams.get('charts')==='1'){
   score.sport='squash';score.mode='singles';score.names=['Alex (demo)','Sam (demo)'];score.rules='Best of 5 · to 11, win by two';score.scoreCall='';score.points=['9','7'];score.sets=[1,1];score.setScores=[{a:11,b:6,matchTie:false,complete:true},{a:8,b:11,matchTie:false,complete:true},{a:9,b:7,matchTie:false,complete:false}];score.headToHead=undefined;score.bestOf=5;score.serveName='Alex (demo)';
   score.vitalChart={observedMinute:Math.floor(Date.now()/60_000),timeline:{schema:1,minutes:32,rows:Array.from({length:32},(_,m)=>[m,Math.round(115+42*Math.sin(Math.min(1,m/9)*1.7)+15*Math.sin(m*.53)),Math.round(74+33*Math.sin(m*.91)),Math.round((6.2+2.7*Math.sin(m*.73))*10)/10]).filter(row=>![11,12,23].includes(row[0])),ends:[[0,11],[1,23]]}};
  }
  const chart=score.vitalChart;delete score.vitalChart;const cipher=await seal(id,'out',key,JSON.stringify(score));const chartFields=chart?{chartCipher:await seal(id,'chart',key,JSON.stringify(chart)),chartExpiresAt:chart.observedMinute*60000+180000}:{};const r=await handleLive(new Request(url.origin+'/api/live',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({id,ownerToken:owner,viewerToken:guest,cipher,completedAt:score.phase==='finished'?Date.now():0,...chartFields})}),env);if(!r.ok)return r;
  const audience=url.origin+'/live.html#id='+id+'&p='+guest+'&k='+key;
  if(url.pathname.endsWith('/live-controls'))return new Response('<!doctype html><meta charset="utf-8"><title>Audience transition QA</title><style>body{margin:16px;background:#253148;color:white;font:14px system-ui;display:flex;gap:24px}iframe.viewer{border:1px solid #63738a;border-radius:14px;display:block}button{padding:14px;margin:8px;border-radius:12px;cursor:pointer;font:inherit}h1{font-size:20px}</style><iframe class="viewer" title="Audience preview" width="393" height="852" src="'+audience+'"></iframe><section><h1>Synthetic watch controls</h1><form action="/__transfer-preview/audience-finish?id='+id+'" method="post" target="action"><button>Finish match</button></form><form action="/__transfer-preview/audience-resume?id='+id+'" method="post" target="action"><button>Undo finish</button></form><form action="/__transfer-preview/audience-expire?id='+id+'" method="post" target="action"><button>Expire final result</button></form><form action="/__transfer-preview/audience-discard?id='+id+'" method="post" target="action"><button>Discard match</button></form><form action="/__transfer-preview/audience-stop?id='+id+'" method="post" target="action"><button>Stop sharing</button></form><p>Only this local synthetic broadcast is affected.</p></section><iframe hidden name="action" title="Action response"></iframe>',{headers:{'Content-Type':'text/html; charset=utf-8','Cache-Control':'no-store'}});
  if(url.searchParams.get('charts')==='1'&&url.searchParams.get('width'))return new Response('<!doctype html><meta charset="utf-8"><title>Synthetic chart QA</title><style>body{margin:0;background:#182639;color:#cfdae5;font:14px system-ui}iframe{display:block;border:0}p{margin:5px 8px}</style><p>DEMO · synthetic readings</p><iframe title="Phone live chart" width="'+(['320','360','390'].includes(url.searchParams.get('width'))?url.searchParams.get('width'):'390')+'" height="1800" src="'+audience.replaceAll('&','&amp;')+'"></iframe>',{headers:{'Content-Type':'text/html; charset=utf-8','Cache-Control':'no-store'}});
  if(url.pathname.endsWith('/audience-layouts'))return new Response('<!doctype html><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Audience phone layout QA</title><style>body{margin:16px;background:#253148;color:white;font:14px system-ui;display:flex;gap:18px}iframe{border:1px solid #63738a;border-radius:14px;display:block}h2{font-size:14px;margin:0 0 8px}</style><section><h2>Portrait · 393 × 852 CSS px</h2><iframe title="Portrait audience" width="393" height="852" src="'+audience+'"></iframe></section><section><h2>Landscape · 852 × 393 CSS px</h2><iframe title="Landscape audience" width="852" height="393" src="'+audience+'"></iframe></section>',{headers:{'Content-Type':'text/html','Cache-Control':'no-store'}});
  return Response.redirect(audience,302);
 }
 if(url.pathname.endsWith('/result')){
  const id=url.searchParams.get('id');if(!/^[a-f0-9]{32}$/.test(id))return new Response('Invalid fixture',{status:400});
  const r=await handleTransfer(new Request(url.origin+'/api/transfer/'+id+'/incoming',{headers:{Authorization:'Bearer '+owner}}),env);const data=await r.json();
  return new Response(r.ok?await open(id,'in',key,data.cipher):JSON.stringify(data),{status:r.status,headers:{'Content-Type':'application/json','Cache-Control':'no-store'}});
 }
 const id=crypto.randomUUID().replaceAll('-','');const rows=[['1','preview-match','2026-11-04','1','martin','Martin','3','2026-11-04T09:00:00Z','2026-11-04T09:25:00Z','Europe/Vienna','1500','2','0','11','4','11','5','','','','','',''],['1','older-match','2026-11-03','1','','','3','','','','','0','2','4','11','5','11','','','','','','']];
 rows.push(['3','tennis-match','2026-11-08','1','martin','Martin','3','','','','','2','0','6','3','7','5','','','','','','','','tennis','singles','tennis,0,6,advantage,0','','','','','-1,-1,-1,-1;-1,-1,-1,-1','','','','']);
 const payload={myName:'André',supportsYourName:true,supportsFullBackup:true,supportsPickleball:true,fullBackup,supportsResultEdits:true,supportsMultisport:true,supportsRetirement:true,selectedSport:'tennis',totalResults:3,schema:1,sessionId:id,baseDirectory:'synthetic-preview',currentMatchId:'current-preview',currentOpponentId:'',opponents:[{id:'martin',name:'Martin',archived:false,sports:['squash','tennis']}],csv:writeCsv(rows)};
 const cipher=await seal(id,'out',key,JSON.stringify(payload));const created=await handleTransfer(new Request(url.origin+'/api/transfer',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({id,ownerToken:owner,guestToken:guest,cipher})}),env);
 if(!created.ok)return created;return Response.redirect(url.origin+'/transfer.html#id='+id+'&p='+guest+'&k='+key+'&view='+(['backup','opponents','results'].includes(url.searchParams.get('view'))?url.searchParams.get('view'):'results'),302);
}
