const COOKIE = '__Secure-site-usage';
const PBKDF2_ITERATIONS = 100000;
const enc = new TextEncoder();
const hex = data => Array.from(new Uint8Array(data), b => b.toString(16).padStart(2,'0')).join('');
const random = length => hex(crypto.getRandomValues(new Uint8Array(length)));
const sha = async value => hex(await crypto.subtle.digest('SHA-256', enc.encode(value)));
const day = (delta=0) => new Date(Date.now()+delta*86400000).toISOString().slice(0,10);
const secure = {
  'Cache-Control':'private, no-store', 'X-Robots-Tag':'noindex, nofollow, noarchive',
  'X-Content-Type-Options':'nosniff', 'Referrer-Policy':'same-origin',
  'Content-Security-Policy':"default-src 'none'; style-src 'unsafe-inline'; form-action 'self'; base-uri 'none'; frame-ancestors 'none'",
};
const esc = s => String(s).replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const denial = (message,status) => new Response(message,{status,headers:{...secure,'Content-Type':'text/plain; charset=utf-8'}});
const integer = n => Number(n).toLocaleString('de-AT');
function same(a,b){
  if(typeof a !== 'string'|| typeof b !== 'string'||a.length!==b.length)return false;
  let diff=0; for(let i=0;i<a.length;i++)diff|=a.charCodeAt(i)^b.charCodeAt(i);
  return diff===0;
}
async function derive(password,salt){
  const key=await crypto.subtle.importKey('raw',enc.encode(password),{name:'PBKDF2'},false,['deriveBits']);
  return hex(await crypto.subtle.deriveBits({name:'PBKDF2',hash:'SHA-256',salt:enc.encode(salt),iterations:PBKDF2_ITERATIONS},key,256));
}
function cookie(token,age){return COOKIE+'='+token+'; Path=/admin; Max-Age='+age+'; Secure; HttpOnly; SameSite=Strict';}
function getToken(request){
  const matches=(request.headers.get('Cookie')??'').split(';').map(x=>x.trim()).filter(x=>x.startsWith(COOKIE+'='));
  if(matches.length!==1)return null;
  const token=matches[0].slice(COOKIE.length+1);
  return /^[a-f0-9]{64}$/.test(token)?token:null;
}
function redirect(path,setCookie){
  return new Response(null,{status:303,headers:{...secure,Location:path,...(setCookie?{'Set-Cookie':setCookie}:{})}});
}
function isBot(request){
  return /bot|crawler|spider|preview|headless|curl|wget|lighthouse|facebookexternalhit/i.test(request.headers.get('User-Agent')??'') ||
    /prefetch|prerender/i.test((request.headers.get('Sec-Purpose')??'')+' '+(request.headers.get('Purpose')??''));
}
function sourceName(referer, ownHost){
  if(!referer)return 'Direkt / unbekannt';
  let host;try{host=new URL(referer).hostname.toLowerCase();}catch{return 'Andere Verweise';}
  if(host===ownHost)return 'Eigene Website';
  const ends = domain => host===domain || host.endsWith('.'+domain);
  if(ends('google.com')||ends('google.at')||ends('google.de'))return 'Google';
  if(ends('bing.com')||ends('duckduckgo.com')||ends('ecosia.org')||ends('search.yahoo.com'))return 'Andere Suchmaschinen';
  if(ends('facebook.com')||ends('instagram.com')||ends('threads.net'))return 'Facebook / Instagram';
  if(ends('reddit.com')||ends('t.co')||ends('x.com')||ends('bsky.app')||ends('tiktok.com'))return 'Andere soziale Netzwerke';
  if(ends('chatgpt.com')||ends('chatgpt.site'))return 'ChatGPT';
  if(ends('github.com'))return 'GitHub';
  return 'Andere Verweise';
}
const deviceLabels=Object.freeze({computer:'Computer',phone:'Smartphone',tablet:'Tablet',unknown:'Unbekannt'});
export function classifyDevice(headers) {
  const agent=headers.get('User-Agent')??'';
  if(!agent || /wear os|smartwatch|watchos|applewatch|tv|playstation|xbox|kindle.*mobile/i.test(agent))return 'unknown';
  if(/ipad|tablet|kindle|silk|android(?!.*mobile)/i.test(agent))return 'tablet';
  if(/iphone|ipod|windows phone|android.*mobile|\bmobile\b/i.test(agent)||headers.get('Sec-CH-UA-Mobile')==='?1')return 'phone';
  if(/windows nt|macintosh|cros|x11|linux (x86|i[3-6]86)|freebsd/i.test(agent))return 'computer';
  return 'unknown';
}
async function increment(db,kind,source,country,headers){
  const date=day(), device=classifyDevice(headers);
  await db.batch([
    db.prepare('INSERT INTO site_usage_daily (day,kind,source,country,n) VALUES (?,?,?,?,1) ON CONFLICT(day,kind,source,country) DO UPDATE SET n=n+1').bind(date,kind,source,country),
    db.prepare('INSERT INTO site_usage_device_daily (day,kind,device,n) VALUES (?,?,?,1) ON CONFLICT(day,kind,device) DO UPDATE SET n=n+1').bind(date,kind,device),
  ]);
}
const exchanges = Object.freeze({
  'device-sync':'Geräteabgleich',
  'contact-sync':'Kontaktabgleich',
  'online-turn':'Online-Spielzüge',
  'phone-transfer':'Übertragung zwischen App und Website',
  'live-share':'Live-Freigaben gestartet',
  'referee-room':'Online-Schiedsrichterräume erstellt',
});
export async function recordDataExchange(db,kind) {
  if(!db||!Object.hasOwn(exchanges,kind))return;
  try {
    await db.prepare('INSERT INTO site_usage_exchanges (day,kind,n) VALUES (?,?,1) ON CONFLICT(day,kind) DO UPDATE SET n=n+1').bind(day(),kind).run();
  } catch { /* Analytics must not interrupt the app or any transfer. */ }
}
// The public landing page alone loads this script. It does not persist
// state across documents or include private links or raw referrers in events.
const publicLandingClient = `(() => {
  if(window.top!==window.self || location.pathname!=='/')return;
  let sent=false;
  const report=()=>{
    if(sent || document.prerendering || document.visibilityState!=='visible')return;
    sent=true;
    document.removeEventListener('visibilitychange',report);
    document.removeEventListener('prerenderingchange',report);
    const source=(${sourceName.toString()})(document.referrer,location.hostname);
    void fetch('/usage/event',{
      method:'POST',mode:'same-origin',credentials:'omit',keepalive:true,referrerPolicy:'origin',
      headers:{'Content-Type':'application/x-www-form-urlencoded'},body:new URLSearchParams({kind:'landing',source})
    }).catch(()=>{});
  };
  document.addEventListener('visibilitychange',report);
  document.addEventListener('prerenderingchange',report);
  report();
})();`;
const client = `(() => {
  const script=document.currentScript;
  const kind=script?.dataset.kind;
  const featureEnabled=__FEATURE_ENABLED__;
  const featureKey='site-usage-feature-opt-in-v1';
  if(!['pwa','landing'].includes(kind)||window.top!==window.self) return;
  const key='site-usage-opt-in-v1-'+kind, counted='site-usage-tab-v1-'+kind;
  const source=(${sourceName.toString()})(document.referrer,location.hostname);
  function load(){try{return localStorage.getItem(key) ?? (kind==='pwa'?localStorage.getItem('site-usage-opt-in-v1'):null);}catch{return null;}}
  function store(s){try{localStorage.setItem(key,s);}catch{}}
  function count(){
    if(load()!=='yes'||document.visibilityState!=='visible')return;
    try{if(sessionStorage.getItem(counted)||(kind==='pwa'&&sessionStorage.getItem('site-usage-tab-v1')))return;sessionStorage.setItem(counted,'1');}catch{return;}
    fetch('/usage/event',{method:'POST',credentials:'omit',keepalive:true,referrerPolicy:'no-referrer',headers:{'Content-Type':'application/x-www-form-urlencoded'},body:new URLSearchParams(kind==='landing'?{kind,source}:{kind})})
      .then(r=>{if(!r.ok)sessionStorage.removeItem(counted);}).catch(()=>{try{sessionStorage.removeItem(counted);}catch{}});
  }
  function ui(){
    if(document.getElementById('site-usage-preferences'))return;
    const d=document.createElement('details');d.id='site-usage-preferences';
    const title=document.createElement('summary');title.textContent='Nutzungsstatistik';d.append(title);
    const p=document.createElement('p');p.textContent='Freiwillig: '+(kind==='landing'?'Aufrufe und grobe Herkunft':'App-Starts')+' und grobe Geräteklasse anonym mitzählen. Keine Geräte-ID oder App-Inhalte. Du kannst die Einstellung jederzeit ändern.';d.append(p);
    for(const [text,setting] of [['Erlauben','yes'],['Nicht erlauben','no']]){
      const b=document.createElement('button');b.type='button';b.textContent=text;
      const paint=()=>b.setAttribute('aria-pressed',String(load()===setting));paint();
      d.addEventListener('change',paint);
      b.addEventListener('click',()=>{store(setting);d.dispatchEvent(new Event('change'));if(setting==='yes')count();d.open=false;});
      d.append(b);
    }
    if(kind==='pwa'&&featureEnabled){
      const readFeature=()=>{try{return localStorage.getItem(featureKey);}catch{return null;}};
      const featureGroup=document.createElement('fieldset');
      const legend=document.createElement('legend');legend.textContent='Nutzung von Funktionen';featureGroup.append(legend);
      const explain=document.createElement('p');explain.textContent='Optional: Bewusste Aktionen wie eine Routensuche oder das Öffnen eines Favoriten anonym mitzählen. Keine Suchbegriffe, Ziele, Standorte oder Namen. Unabhängig von der Statistik für App-Starts.';featureGroup.append(explain);
      for(const [text,setting] of [['Funktionsnutzung erlauben','yes'],['Funktionsnutzung nicht erlauben','no']]){
        const b=document.createElement('button');b.type='button';b.textContent=text;
        const paint=()=>b.setAttribute('aria-pressed',String(readFeature()===setting));paint();
        featureGroup.addEventListener('change',paint);
        b.addEventListener('click',()=>{try{localStorage.setItem(featureKey,setting);}catch{}featureGroup.dispatchEvent(new Event('change'));});
        featureGroup.append(b);
      }
      d.append(featureGroup);
    }
    const footer=document.querySelector('[data-site-usage-mount]')||document.querySelector('footer');
    (footer||document.body).append(d);
    count();
  }
  document.addEventListener('visibilitychange',count);
  if(document.readyState==='loading')document.addEventListener('DOMContentLoaded',ui,{once:true});else ui();
})();`;
const css = `
:root{color-scheme:dark;--bg:#0d1626;--panel:#17253a;--line:#3a5069;--ink:#f3f8ff;--muted:#c0d0e0;--accent:#94f3d9;--blue:#8cd3ff;--amber:#fbd88c;--violet:#c3b0ff;--rose:#ff99af;--orange:#ffc19e;--lime:#d2ed92}
*{box-sizing:border-box}body{margin:0;background:var(--bg);color:var(--ink);font:1rem/1.5 system-ui,sans-serif}
main{width:min(72rem,100%);margin:auto;padding:clamp(1rem,4vw,3rem)}header{display:flex;gap:1rem;align-items:flex-start;justify-content:space-between;flex-wrap:wrap}
h1,h2,h3,p{margin:0 0 .65rem}h1{font-size:clamp(2rem,4vw,3.3rem);line-height:1.04}h2{font-size:1.25rem}.muted{color:var(--muted)}a{color:var(--blue)}nav{display:flex;gap:.45rem;flex-wrap:wrap;margin:1.1rem 0}
nav a,.button,button{padding:.52rem .88rem;border:1px solid var(--line);border-radius:var(--control-radius,.65rem);background:var(--panel);color:var(--ink);font:inherit;text-decoration:none}
button{cursor:pointer}nav a[aria-current],.primary{background:var(--accent);color:var(--on-accent,#082420);border-color:var(--accent);font-weight:680}
a:focus-visible,button:focus-visible,input:focus-visible,summary:focus-visible{outline:2px solid var(--accent);outline-offset:3px}
section,.auth{background:var(--panel);border:1px solid var(--line);border-radius:var(--card-radius,1rem);padding:clamp(1rem,3vw,1.55rem);margin-bottom:1rem;box-shadow:var(--card-shadow,none)}
.brand{display:flex;align-items:center;gap:.65rem;margin:0 0 .85rem}.brand-mark{display:grid;place-items:center;min-width:2.1rem;height:2.1rem;padding:.1rem .23rem;border-radius:var(--control-radius,.65rem);background:var(--accent);color:var(--on-accent,#082420);font-weight:850;font-size:.96rem;line-height:1}.brand-name{display:block;font-weight:840;line-height:1.15}.brand-kicker{display:block;font-size:.875rem;color:var(--muted);line-height:1.25}.auth{max-width:39rem;margin:5vh auto}.auth label{display:block;margin:.6rem 0}
input{max-width:100%;border:1px solid var(--line);border-radius:.5rem;padding:.5rem;background:var(--bg);color:var(--ink);font:inherit}
.metrics,.split{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,16rem),1fr));gap:1rem}
.snapshot-cell{min-width:0;padding:.6rem 0}.snapshot-cell h3{font-size:1rem}.kpi{display:block;font-size:clamp(1.7rem,5vw,2.7rem);font-weight:760;color:var(--accent)}
.plot{display:block;width:100%;height:auto;max-height:19rem;overflow:visible}.chart-caption{font-size:.875rem;margin:.5rem 0}.table-wrap{overflow-x:auto}.table td{font-variant-numeric:tabular-nums}.plot-bars .timeline-bar{transition:opacity 120ms}.plot-bars .timeline-bar:hover{opacity:.75}@media(max-width:520px){.plot-bars text{font-size:21px}}.chart-empty{margin-top:1rem;padding:1rem;border:1px dashed var(--line);border-radius:.6rem;color:var(--muted)}
dl,dt,dd{margin:0}.row{display:grid;grid-template-columns:minmax(0,1fr) auto;gap:.18rem .55rem;margin:.75rem 0}.row dt{overflow-wrap:anywhere}.row dd{font-variant-numeric:tabular-nums}.track{grid-column:1/-1;background:var(--bg);height:.55rem;border-radius:1rem;overflow:hidden}.bar{height:100%;background:var(--blue)}
.legend{display:flex;flex-wrap:wrap;gap:.6rem 1rem;margin:.45rem 0}.legend b{color:var(--accent)}.legend em{color:var(--blue);font-style:normal}
.axis{display:flex;justify-content:space-between;color:var(--muted);gap:.5rem;margin:.35rem 0}
summary{cursor:pointer}.table{width:100%;border-collapse:collapse}.table th,.table td{text-align:left;padding:.3rem;border-bottom:1px solid var(--line)}
.label{display:block;margin:.35rem 0}.notice{border-left:.25rem solid var(--amber);padding-left:.7rem}.inline{display:flex;gap:.8rem;flex-wrap:wrap;align-items:end}.right{margin:0}
`;
const words = {title:'Nutzungsstatistik', web:'Landingpage-Aufrufe', pwa:'Gemeldete PWA-Starts'};
function themeCss(theme={}){
  const rules=['color-scheme:'+(theme.scheme==='light'?'light':'dark')];
  for(const key of ['bg','panel','line','ink','muted','accent','blue','amber','violet','rose','orange','lime']){
    if(typeof theme[key]==='string'&&/^#(?:[\da-f]{3}|[\da-f]{6})$/i.test(theme[key]))rules.push('--'+key+':'+theme[key]);
  }
  if(typeof theme.onAccent==='string'&&/^#(?:[\da-f]{3}|[\da-f]{6})$/i.test(theme.onAccent))rules.push('--on-accent:'+theme.onAccent);
  for(const [key,cssKey] of [['radius','card-radius'],['controlRadius','control-radius']]){
    if(Number.isInteger(theme[key])&&theme[key]>=0&&theme[key]<=32)rules.push('--'+cssKey+':'+theme[key]+'px');
  }
  if(theme.shadow==='offset')rules.push('--card-shadow:3px 4px 0 var(--line)');
  if(theme.shadow==='soft')rules.push('--card-shadow:0 10px 24px #00000014');
  return ':root{'+rules.join(';')+'}'+(theme.heading==='serif'?'h1,h2{font-family:Georgia,serif}':'');
}
function branding(config){
  const {mark,kicker}=config.theme??{};
  return '<div class="brand">'+(mark?'<span class="brand-mark" aria-hidden="true">'+esc(mark)+'</span>':'')+
    '<div><span class="brand-name">'+esc(config.name)+'</span><span class="brand-kicker">'+esc(kicker??'Privater Admin-Bereich')+'</span></div></div>';
}
function html(content,title,status=200,theme){
  return new Response('<!doctype html><html lang="de"><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><title>'+esc(title)+'</title><style>'+css+themeCss(theme)+'</style><main>'+content+'</main></html>',
    {status,headers:{...secure,'Content-Type':'text/html; charset=utf-8'}});
}
function login(config,kind,message=''){
  const title = kind==='setup'?'Admin-Passwort festlegen':'Admin anmelden';
  const setup=kind==='setup';
  return html('<section class="auth">'+branding(config)+'<h1>'+title+'</h1>'+
    (message?'<p role="alert" class="notice">'+esc(message)+'</p>':'')+
    (setup?'<p>Für deinen bestätigten ChatGPT-Zugang. Wähle ein eigenes, starkes Passwort mit mindestens 16 Zeichen.</p>':'<p>Gib das Passwort für die Nutzungsstatistik ein.</p>')+
    '<form method="post" action="/admin/'+kind+'"><label for="pw">Passwort</label><p><input required minlength="16" maxlength="128" type="password" id="pw" name="password" autocomplete="'+(setup?'new-password':'current-password')+'"></p>'+
    (setup?'<label for="again">Passwort wiederholen</label><p><input required minlength="16" maxlength="128" type="password" id="again" name="confirm" autocomplete="new-password"></p>':'')+
    '<button class="primary">'+(setup?'Passwort speichern':'Anmelden')+'</button></form></section>',config.name+' · '+title,200,config.theme);
}
function formatDate(s){return s.slice(8,10)+'.'+s.slice(5,7)+'.'+s.slice(0,4);}
function bucketLabel(bucket,compact=false){
  const short = d=>d.slice(8,10)+'.'+d.slice(5,7)+'.';
  if(bucket.from===bucket.to)return compact?short(bucket.from):formatDate(bucket.from);
  return compact?short(bucket.to):short(bucket.from)+' – '+formatDate(bucket.to);
}
export function chartBuckets(rows,specs,span){
  const len=span===7?1:7, out=[];
  if(!rows.length)return out;
  // Anchor the full seven-day blocks to the end of the selected window; never
  // pad or invent days outside that window. The oldest block may be shorter.
  const first=rows.length%len||len;
  for(let i=0;i<rows.length;){
    const part=rows.slice(i,i+(i===0?first:len));
    const values=Object.fromEntries(specs.map(({key})=>[key,part.reduce((sum,row)=>sum+Math.max(0,Number(row[key])||0),0)]));
    out.push({from:part[0].day,to:part.at(-1).day,length:part.length,partial:part.length<len,values});
    i+=part.length;
  }
  return out;
}
function chart(rows,specs,span,{stacked=false}={}){
  const buckets=chartBuckets(rows,specs,span), count=buckets.length;
  const total=b=>specs.reduce((sum,s)=>sum+b.values[s.key],0);
  const max=Math.max(0,...buckets.map(b=>stacked?total(b):Math.max(0,...Object.values(b.values))));
  if(!max)return '<p class="chart-empty">Noch keine erfassten Ereignisse für diesen Zeitraum.</p>';
  const magnitude=Math.pow(10,Math.floor(Math.log10(Math.max(1,max/4))));
  const step=Math.max(1,[1,2,2.5,5,10].map(v=>Math.ceil(v*magnitude)).find(v=>v>=max/4)??1);
  const top=Math.max(step,Math.ceil(max/step)*step);
  const left=64,right=600, upper=15, lower=184, width=right-left;
  const groupWidth=width/Math.max(1,count), chartWidth=Math.min(48,groupWidth*.76);
  const cell=chartWidth/(stacked?1:Math.max(1,specs.length));
  const gap=stacked||specs.length===1?0:Math.min(3,cell*.18);
  const y=value=>lower-(lower-upper)*value/top;
  const pos=i=>left+groupWidth*(i+.5);
  const labelStep=count<=7?1:Math.ceil(count/6);
  let svg='<svg class="plot plot-bars" role="img" aria-label="'+
    (span===7?'Säulendiagramm nach Tagen':'Säulendiagramm nach Sieben-Tage-Blöcken')+
    '. Alle Werte stehen in der Tabelle darunter." viewBox="0 0 612 222" data-chart="timeline-bars" data-grouping="'+(span===7?'day':'week')+'">';
  for(let val=0;val<=top;val+=step){
    svg+='<path d="M'+left+' '+y(val).toFixed(2)+' H'+right+'" stroke="var(--line)" stroke-width="1" opacity="'+(val===0?'1':'.32')+'"/>'+
       '<text x="'+(left-8)+'" y="'+(y(val)+4).toFixed(2)+'" fill="var(--muted)" text-anchor="end" font-size="12">'+integer(val)+'</text>';
  }
  buckets.forEach((bucket,i)=>{
    const start=pos(i)-chartWidth/2;
    let above=0;
    specs.forEach(({key,label,color},j)=>{
      const value=bucket.values[key];
      if(!value)return;
      const base=stacked?above:0;
      const height=y(base)-y(base+value), x=start+(stacked?0:j*cell);
      svg+='<rect class="timeline-bar" x="'+x.toFixed(2)+'" y="'+y(base+value).toFixed(2)+'" width="'+(cell-gap).toFixed(2)+'" height="'+height.toFixed(2)+'" rx="'+Math.min(3,height/2).toFixed(2)+'" fill="'+color+'"'+(bucket.partial?' opacity=".72"':'')+'><title>'+esc(bucketLabel(bucket)+' · '+label+': '+integer(value))+'</title></rect>';
      above+=value;
    });
    if(i===0||i===count-1||(i%labelStep===0&&count-1-i>=labelStep)){
      svg+='<text x="'+pos(i).toFixed(2)+'" y="207" fill="var(--muted)" text-anchor="middle" font-size="12">'+bucketLabel(bucket,true)+'</text>';
    }
  });
  svg+='</svg>';
  const grouping=span===7?'Tageswerte.':'Sieben-Tage-Blöcke; Achsenbeschriftung zeigt den letzten Tag des Blocks.';
  const partial=buckets.some(b=>b.partial)?' Der erste Block ist kürzer.':'';
  return svg+'<p class="chart-caption muted">'+grouping+partial+' Heute läuft noch. Keine rückwirkenden Daten.</p>'+
    '<details><summary>Werte als Tabelle</summary><div class="table-wrap"><table class="table"><thead><tr><th scope="col">'+(span===7?'Tag (UTC)':'Zeitraum (UTC)')+'</th>'+
    specs.map(s=>'<th scope="col">'+esc(s.label)+'</th>').join('')+'</tr></thead><tbody>'+
    buckets.map(b=>'<tr><th scope="row">'+esc(bucketLabel(b))+'</th>'+specs.map(s=>'<td>'+integer(b.values[s.key])+'</td>').join('')+'</tr>').join('')+'</tbody></table></div></details>';
}
function breakdown(title,rows){
  const max=Math.max(1,...rows.map(r=>r.n));
  return '<section><h2>'+esc(title)+'</h2>'+(rows.length?'<dl>'+rows.map(r=>'<div class="row"><dt>'+esc(r.label)+'</dt><dd>'+integer(r.n)+'</dd><div aria-hidden="true" class="track"><div class="bar" style="width:'+Math.round(100*r.n/max)+'%"></div></div></div>').join('')+'</dl>':'<p class="chart-empty">Noch keine Daten für diesen Zeitraum.</p>')+'</section>';
}
async function snapshot(db,config){
  if(typeof config.insights!=='function')return '';
  try{
    const panel=await config.insights(db);
    if(!panel||typeof panel.title!=='string')return '';
    const cards=(panel.cards??[]).slice(0,8).map(x=>{
      const value=typeof x.value==='number'&&Number.isFinite(x.value)?integer(x.value):String(x.value??'–');
      return '<div class="snapshot-cell"><h3>'+esc(x.label)+'</h3><strong class="kpi">'+esc(value)+'</strong><p class="muted">'+esc(x.description??'')+'</p></div>';
    }).join('');
    const groups=(panel.breakdowns??[]).slice(0,3).map(g=>breakdown(g.title,(g.rows??[]).slice(0,16).filter(x=>Number.isFinite(Number(x.n))&&Number(x.n)>=0).map(x=>({label:x.label,n:Number(x.n)})))).join('');
    return '<section><h2>'+esc(panel.title)+'</h2><p class="muted">Aktueller Stand · unabhängig vom Zeitraumfilter</p><div class="metrics">'+cards+'</div>'+
      (panel.note?'<p class="muted">'+esc(panel.note)+'</p>':'')+'</section>'+(groups?'<div class="split">'+groups+'</div>':'');
  }catch{return '<section><h2>Aktueller Stand</h2><p class="chart-empty">Diese Zusammenfassung ist vorübergehend nicht verfügbar.</p></section>';}
}
function deviceBreakdown(title,rows){
  return breakdown(title,rows.map(row=>({n:row.n,label:deviceLabels[row.device]??'Unbekannt'})));
}
async function dashboard(request,db,config){
  const url=new URL(request.url);
  const raw=Number(url.searchParams.get('tage'));
  const span=[7,30,90].includes(raw)?raw:30;
  const since=day(1-span);
  const [values,sources,countries,exchangeRows,devices,featureRows,phoneRows,current]=await Promise.all([
    db.prepare('SELECT day,kind,SUM(n) n FROM site_usage_daily WHERE day>=? GROUP BY day,kind ORDER BY day').bind(since).all(),
    db.prepare("SELECT source label,SUM(n) n FROM site_usage_daily WHERE day>=? AND kind='landing' GROUP BY source ORDER BY n DESC").bind(since).all(),
    db.prepare("SELECT country label,SUM(n) n FROM site_usage_daily WHERE day>=? AND kind='landing' GROUP BY country ORDER BY n DESC LIMIT 10").bind(since).all(),
    db.prepare('SELECT day,kind,n FROM site_usage_exchanges WHERE day>=? ORDER BY day').bind(since).all(),
    db.prepare('SELECT kind,device,SUM(n) n FROM site_usage_device_daily WHERE day>=? GROUP BY kind,device ORDER BY n DESC').bind(since).all(),
    config.features?db.prepare('SELECT day,feature,n FROM site_usage_feature_daily WHERE day>=? AND day<=? ORDER BY day,feature').bind(since,day()).all():Promise.resolve({results:[]}),
    config.phoneLinkTimeline?db.prepare('SELECT day,n FROM site_usage_phone_link_daily WHERE day>=? AND day<=? ORDER BY day').bind(since,day()).all():Promise.resolve({results:[]}),
    snapshot(db,config),
  ]);
  const labels=config.features??{};
  const featureColors=['var(--accent)','var(--blue)','var(--violet)','var(--amber)','var(--rose)','var(--lime)'];
  const featureSeries=Object.entries(labels).map(([key,label],i)=>({key,label,color:featureColors[i%featureColors.length]}));
  const featureTotals=Object.fromEntries(featureSeries.map(({key})=>[key,0]));
  const featureTime=new Map();
  if(featureSeries.length)for(let i=span-1;i>=0;i--){
    const d=day(-i);featureTime.set(d,{day:d,...featureTotals});
  }
  for(const row of featureRows.results??[]){
    if(featureTime.has(row.day)&&Object.hasOwn(featureTotals,row.feature)){
      featureTime.get(row.day)[row.feature]=Number(row.n);
      featureTotals[row.feature]+=Number(row.n);
    }
  }
  const featureCounts=featureSeries.map(({key,label})=>({label,n:featureTotals[key]})).sort((a,b)=>b.n-a.n);
  const showPwa=config.pwa!==false, records=values.results??[], landingName=config.clientLanding?'Gemeldete Landingpage-Aufrufe':words.web;
  const totals={landing:0,pwa:0}, time=new Map();
  for(let i=span-1;i>=0;i--){const d=day(-i);time.set(d,{day:d,landing:0,pwa:0});}
  for(const r of records){if(time.has(r.day)&&Object.hasOwn(totals,r.kind)){totals[r.kind]+=Number(r.n);time.get(r.day)[r.kind]=Number(r.n);}}
  const countriesLabel=new Intl.DisplayNames(['de'],{type:'region'});
  const locations=(countries.results??[]).map(r=>({...r,label:r.label?(countriesLabel.of(r.label)||r.label):'Unbekannt'}));
  const categories=Array.isArray(config.exchanges)?config.exchanges.filter(key=>Object.hasOwn(exchanges,key)):[];
  const colors=['var(--violet)','var(--amber)','var(--rose)','var(--lime)','var(--orange)','var(--blue)'];
  const activitySeries=categories.map((key,i)=>({key,label:exchanges[key],color:colors[i]}));
  const activityTime=new Map();
  const activityTotals=Object.fromEntries(categories.map(key=>[key,0]));
  for(const d of time.keys())activityTime.set(d,{day:d,...activityTotals});
  for(const r of exchangeRows.results??[]){
    if(activityTime.has(r.day)&&Object.hasOwn(activityTotals,r.kind)){
      activityTime.get(r.day)[r.kind]=Number(r.n);
      activityTotals[r.kind]+=Number(r.n);
    }
  }
  const transferTotal=Object.values(activityTotals).reduce((a,b)=>a+b,0);
  const metric=(label,value,description)=>'<section><h2>'+esc(label)+'</h2><strong class="kpi">'+esc(value)+'</strong><p class="muted">'+esc(description)+'</p></section>';
  const phoneLabel='Handy-Links erstmals geöffnet';
  const phoneSeries=[{key:'phone',label:phoneLabel,color:'var(--blue)'}];
  const phoneIndex=new Map((phoneRows.results??[]).map(r=>[r.day,Number(r.n)]));
  const phoneTime=[...time.keys()].map(d=>({day:d,phone:phoneIndex.get(d)??0}));
  const phoneTotal=phoneTime.reduce((acc,r)=>acc+r.phone,0);
  const series=[{key:'landing',label:landingName,color:'var(--accent)'}];
  if(showPwa)series.push({key:'pwa',label:words.pwa,color:'var(--blue)'});
  return html('<header><div>'+branding(config)+'<h1>Nutzungsstatistik</h1></div><form class="right" method="post" action="/admin/abmelden"><button>Abmelden</button></form></header>'+
   '<nav aria-label="Zeitraum">'+[7,30,90].map(t=>'<a href="/admin?tage='+t+'"'+(t===span?' aria-current="true"':'')+'>'+t+' Tage</a>').join('')+'</nav>'+
   '<div class="metrics">'+metric(landingName,integer(totals.landing),config.clientLanding?'Nur freiwillig gemeldete Aufrufe je Browser-Tab-Sitzung':'Online-Aufrufe, keine einzelnen Personen')+
   (showPwa?metric(words.pwa,integer(totals.pwa),'Nur freiwillig gemeldete Starts, einmal je Browser-Tab-Sitzung'):'')+
   (config.phoneLinkTimeline?metric(phoneLabel,integer(phoneTotal),'Je gültigem Link einmal, keine einzelnen Personen'):'')+
   (categories.length?metric('Datenaustausch',integer(transferTotal),'Erfolgreiche Vorgänge auf der Website. Keine Nutzerzahl.'):'' )+'</div>'+
   '<section><h2>Web-Nutzung im Verlauf</h2><p class="legend"><b>● '+landingName+'</b>'+(showPwa?'<em>● '+words.pwa+'</em>':'')+'</p>'+
   chart([...time.values()],series,span)+'</section>'+
   (config.phoneLinkTimeline?'<section><h2>Handy-Links im Verlauf</h2><p class="muted">Nur Links, die im Browser erstmals erfolgreich angezeigt wurden. Neu laden zählt nicht erneut. Die Erfassung beginnt mit der Einführung dieses Diagramms.</p>'+
      chart(phoneTime,phoneSeries,span)+'</section>':'')+
   (featureSeries.length?'<section><h2>Funktionen im Verlauf</h2><p class="muted">Nur freiwillig gemeldete, bewusst ausgelöste Aktionen. Keine einzelnen Nutzer:innen.</p><div class="legend">'+
     featureSeries.map(x=>'<span style="color:'+x.color+'">● '+esc(x.label)+' · '+integer(featureTotals[x.key])+'</span>').join('')+
     '</div>'+chart([...featureTime.values()],featureSeries,span,{stacked:true})+'</section>'+breakdown('Foama-PWA · Verwendete Funktionen',featureCounts):'')+
   (categories.length?'<section><h2>Datenaustausch mit der Website</h2><p class="muted">Nur bestätigte Vorgänge. Keine Statusabfragen, keine Geräte- oder Nutzerzahl. Übertragene Inhalte werden für die Statistik nicht erfasst.</p><p class="legend">'+activitySeries.map(x=>'<span style="color:'+x.color+'">● '+esc(x.label)+' · '+integer(activityTotals[x.key])+'</span>').join('')+'</p>'+
      chart([...activityTime.values()],activitySeries,span,{stacked:true})+'</section>':'')+
   '<div class="split">'+breakdown('Woher kamen die Aufrufe?',sources.results??[])+breakdown('Länder · Top 10',locations)+'</div>'+
   '<div class="split">'+deviceBreakdown('Geräte · Landingpage',(devices.results??[]).filter(r=>r.kind==='landing'))+(showPwa?deviceBreakdown('Geräte · Gemeldete PWA-Starts',(devices.results??[]).filter(r=>r.kind==='pwa')):'')+'</div>'+
   '<p class="muted">Die Gerätetypen sind grob geschätzt. Die Balken zeigen Aufrufe, keine einzelnen Geräte.</p>'+

   current+
   '<details><summary>So werden die Zahlen gezählt</summary><p class="muted">Erfassung erst ab Aktivierung; keine rückwirkenden Daten. Referrer werden nur in Quellen-Gruppen gezählt. Länder werden grob aus der Anfrage ermittelt. Geräteklassen werden aus Browserangaben grob abgeleitet. Es werden für die Statistik keine IP-Adressen, Geräte-IDs, vollständigen Browserkennungen oder Referrer gespeichert. Offline-Aufrufe sowie manche ungekennzeichnete Browser-Aufrufe fehlen. Tage werden in UTC gezählt.</p></details>',config.name+' · '+words.title,200,config.theme);
}
function safePost(request){
  return request.headers.get('Origin')===new URL(request.url).origin &&
    (!request.headers.get('Sec-Fetch-Site') || request.headers.get('Sec-Fetch-Site')==='same-origin');
}
async function readForm(request){
  if(!/^application\/x-www-form-urlencoded(?:;|$)/i.test(request.headers.get('Content-Type')??''))return null;
  const reader=request.body?.getReader(); if(!reader)return null;
  let len=0, data=''; const decoder=new TextDecoder();
  while(true){const {value,done}=await reader.read();if(done)break;len+=value.byteLength;if(len>2048){await reader.cancel();return null;}data+=decoder.decode(value,{stream:true});}
  return new URLSearchParams(data+decoder.decode());
}
export async function handleAnalytics(request,db,config){
  const path=new URL(request.url).pathname;
  if(path==='/usage/landing.js'){
    if(request.method!=='GET'||!config.publicLanding)return denial('Nicht verfügbar',404);
    return new Response(publicLandingClient,{headers:{'Content-Type':'application/javascript; charset=utf-8','Cache-Control':'no-store','X-Content-Type-Options':'nosniff','Cross-Origin-Resource-Policy':'same-origin'}});
  }
  if(path==='/usage/analytics.js'){
    if(request.method!=='GET'||(config.pwa===false&&!config.clientLanding))return denial('Nicht verfügbar',404);
    return new Response(client.replace('__FEATURE_ENABLED__',config.features?'true':'false'),{headers:{'Content-Type':'application/javascript; charset=utf-8','Cache-Control':'no-store','X-Content-Type-Options':'nosniff','Cross-Origin-Resource-Policy':'same-origin'}});
  }
  if(path==='/usage/event'){
    if(request.method!=='POST'||!safePost(request)||isBot(request))return denial('Nicht verfügbar',404);
    try{
      const data=await readForm(request), kind=data?.get('kind');
      const categories=['Direkt / unbekannt','Eigene Website','Google','Andere Suchmaschinen','Facebook / Instagram','Andere soziale Netzwerke','ChatGPT','GitHub','Andere Verweise'];
      if(!db)return denial('Vorübergehend nicht verfügbar',503);
      if(kind==='feature'&&config.pwa!==false&&config.features){
        const feature=data.get('feature');
        if(data.size!==2||!feature||!/^([a-z][a-z0-9-]{1,39})$/.test(feature)||!Object.hasOwn(config.features,feature))return denial('Nicht verfügbar',404);
        await db.prepare('INSERT INTO site_usage_feature_daily(day,feature,n) VALUES (?,?,1) ON CONFLICT(day,feature) DO UPDATE SET n=n+1').bind(day(),feature).run();
      }else if(kind==='pwa'&&config.pwa!==false)await increment(db,'pwa','','',request.headers);
      else if(kind==='landing'&&(config.clientLanding||config.publicLanding)){
        if(data.size!==2||!data.has('source'))return denial('Nicht verfügbar',404);
        const source=data.get('source'), country=request.cf?.country;
        await increment(db,'landing',categories.includes(source)?source:'Andere Verweise',typeof country==='string' && /^[A-Z]{2}$/.test(country) && country!=='XX'?country:'',request.headers);
      }else return denial('Nicht verfügbar',404);
    }catch{return denial('Vorübergehend nicht verfügbar',503);}
    return new Response(null,{status:204,headers:{'Cache-Control':'no-store'}});
  }
  if(path!=='/admin'&&!path.startsWith('/admin/'))return null;
  if(request.method==='GET'){
    const mode=request.headers.get('Sec-Fetch-Mode'), dest=request.headers.get('Sec-Fetch-Dest');
    // Reject explicitly embedded/subresource requests, not browsers or gateways
    // that omit Fetch Metadata. Cookie and owner/password checks still apply.
    if((mode&&mode!=='navigate')||(dest&&dest!=='document')){
      return html('<section class="auth">'+branding(config)+'<h1>Admin-Bereich</h1><p>Diese Vorschau zeigt keine privaten Daten.</p><a class="button primary" href="/admin" target="_blank" rel="noopener">Admin-Bereich in neuem Tab öffnen</a></section>',config.name+' · Admin',403,config.theme);
    }
  }
  const identity=request.headers.get('oai-authenticated-user-id');
  const email=request.headers.get('oai-authenticated-user-email');
  if(!identity||!email){
    if(request.method==='GET'&&(path==='/admin'||path==='/admin/')){
      return html('<section class="auth">'+branding(config)+'<h1>Admin-Bereich</h1><p>Nur für den Inhaber. Melde dich zuerst mit deinem ChatGPT-Konto an.</p><a class="button primary" href="/signin-with-chatgpt?return_to=%2Fadmin" target="_top">Mit ChatGPT anmelden</a></section>',config.name+' · Admin',200,config.theme);
    }
    return denial('Anmeldung erforderlich',401);
  }
  if(!same(await sha(email.trim().toLowerCase()),config.ownerEmailHash))return denial('Kein Zugriff',403);
  if(!db)return denial('Statistik ist vorübergehend nicht verfügbar',503);
  try{
    if(request.method==='GET'){
      if(path!=='/admin'&&path!=='/admin/')return denial('Nicht gefunden',404);
      const admin=await db.prepare('SELECT id FROM site_usage_admin WHERE id=1').first();
      if(!admin)return login(config,'setup');
      const token=getToken(request);
      if(!token || !(await db.prepare('SELECT expires FROM site_usage_sessions WHERE token_hash=? AND expires>?').bind(await sha(token),Date.now()).first()))return login(config,'anmelden');
      return await dashboard(request,db,config);
    }
    if(request.method!=='POST'||!safePost(request))return denial('Anfrage abgelehnt',403);
    if(path==='/admin/abmelden'){
      const token=getToken(request);
      if(token)await db.prepare('DELETE FROM site_usage_sessions WHERE token_hash=?').bind(await sha(token)).run();
      return redirect('/admin',cookie('',0));
    }
    if(path!=='/admin/anmelden'&&path!=='/admin/setup')return denial('Nicht gefunden',404);
    const setup=path.endsWith('/setup'), form=await readForm(request), password=form?.get('password')??'';
    const mode=setup?'setup':'anmelden';
    if(password.length<16||password.length>128||!password.trim())return login(config,mode,'Das Passwort muss 16 bis 128 Zeichen lang sein.');
    if(setup){
      if(password!==form?.get('confirm'))return login(config,mode,'Die Passwörter stimmen nicht überein.');
      const salt=random(32);
      const inserted=await db.prepare('INSERT OR IGNORE INTO site_usage_admin (id,salt,password_hash) VALUES(1,?,?)').bind(salt,await derive(password,salt)).run();
      if(!inserted.meta?.changes)return redirect('/admin');
    }else{
      const now=Date.now(), cutoff=now-900000;
      const admin=await db.prepare('UPDATE site_usage_admin SET attempts=CASE WHEN attempt_window<? THEN 1 ELSE attempts+1 END, attempt_window=CASE WHEN attempt_window<? THEN ? ELSE attempt_window END WHERE id=1 AND (attempt_window<? OR attempts<6) RETURNING salt,password_hash').bind(cutoff,cutoff,now,cutoff).first();
      if(!admin)return login(config,mode,'Zu viele Anmeldeversuche. Bitte später erneut versuchen.');
      if(!same(await derive(password,admin.salt),admin.password_hash))return login(config,mode,'Das Passwort stimmt nicht.');
      await db.prepare('UPDATE site_usage_admin SET attempts=0 WHERE id=1').run();
    }
    const token=random(32), now=Date.now();
    await db.batch([
      db.prepare('DELETE FROM site_usage_sessions WHERE expires<=?').bind(now),
      db.prepare('INSERT INTO site_usage_sessions (token_hash,expires) VALUES(?,?)').bind(await sha(token),now+28800000),
      db.prepare('DELETE FROM site_usage_daily WHERE day<?').bind(day(-365)),
      db.prepare('DELETE FROM site_usage_exchanges WHERE day<?').bind(day(-365)),
      db.prepare('DELETE FROM site_usage_device_daily WHERE day<?').bind(day(-365)),
      ...(config.features?[db.prepare('DELETE FROM site_usage_feature_daily WHERE day<?').bind(day(-365))]:[]),
      ...(config.phoneLinkTimeline?[db.prepare('DELETE FROM site_usage_phone_link_daily WHERE day<?').bind(day(-365))]:[]),
    ]);
    return redirect('/admin',cookie(token,28800));
  }catch{return denial('Statistik ist vorübergehend nicht verfügbar',503);}
}
