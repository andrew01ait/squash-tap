import {t,language} from './locale.mjs';
import {contextHelp} from './context-help.mjs?v=1';

export const MAX_TIMELINE_MINUTES=360;
export const MAX_JOURNAL_CHARTS=12;
export const MAX_JOURNAL_CHART_BYTES=96*1024;
export const LIVE_CHART_AGE_MS=3*60_000;
const object=value=>value!==null&&typeof value==='object'&&!Array.isArray(value);
const range=(value,lo,hi,whole=false)=>Number.isFinite(value)&&value>=lo&&value<=hi&&(!whole||Number.isSafeInteger(value));

/** Reconstruct only fields used to render. Bounded, ordered minute aggregates; no raw timestamps. */
export function cleanVitalTimeline(value){
  if(!object(value)||value.schema!==1||!range(value.minutes,1,MAX_TIMELINE_MINUTES,true)
      ||!Array.isArray(value.rows)||!value.rows.length||value.rows.length>value.minutes
      ||!Array.isArray(value.ends)||value.ends.length>7)return null;
  let previous=-1;
  const rows=[];
  for(const row of value.rows){
    if(!Array.isArray(row)||row.length!==4||!range(row[0],previous+1,value.minutes-1,true))return null;
    const valid=(v,i)=>v===null||range(v,i===1?1:0,i===1?400:1000,i!==3)&&
      (i!==3||Math.abs(v*10-Math.round(v*10))<=1e-6);
    if(![1,2,3].every(i=>valid(row[i],i))||row.slice(1).every(v=>v===null))return null;
    previous=row[0];rows.push(row.slice());
  }
  previous=-1;let minute=0;
  const ends=[];
  for(const row of value.ends){
    if(!Array.isArray(row)||row.length!==2||!range(row[0],previous+1,6,true)||!range(row[1],minute,value.minutes,true))return null;
    [previous,minute]=row;ends.push(row.slice());
  }
  return {schema:1,minutes:value.minutes,rows,ends};
}
export function cleanAudienceChart(frame,now=Date.now(),allowStale=false){
  if(!['playing','paused','interval','finished'].includes(frame?.phase)||!object(frame.vitalChart)
      ||!range(frame.vitalChart.observedMinute,1,Math.floor(now/60_000),true))return null;
  const timeline=cleanVitalTimeline(frame.vitalChart.timeline);
  const observedMinute=frame.vitalChart.observedMinute;
  if(!timeline||!allowStale&&frame.phase!=='finished'&&now-observedMinute*60_000>=LIVE_CHART_AGE_MS)return null;
  return {observedMinute,timeline};
}

const copy={
 title:['Match timeline','Verlauf dieser Partie','Courbes du match','Evolución del partido'],
 audience:['Watch wearer’s shared match charts','Geteilte Vitalwerte der Person mit der Uhr','Courbes partagées par la personne qui porte la montre','Gráficos compartidos por quien lleva el reloj'],
 help:['About these charts','Über diese Charts','À propos de ces courbes','Acerca de estos gráficos'],
 endsShort:['Set / game ends','Satzenden','Fins de manche','Fines de set'],
 endShort:['{0}: {1} min','{0}: {1} Min.','{0} : {1} min','{0}: {1} min'],
 missingSteps:['No minute values for steps / distance','Keine Minutenwerte für Schritte/Distanz','Pas de valeurs minute pour les pas / la distance','Sin valores por minuto de pasos / distancia'],
 missingMetrics:['No minute values: {0}','Keine Minutenwerte: {0}','Pas de valeurs minute : {0}','Sin valores por minuto: {0}'],
 method:['Minute summaries from actual watch readings. Gaps are unmeasured; rates use verified intervals only. Older step timelines without a verified source may omit rate charts.','Minuten-Zusammenfassungen tatsächlicher Uhrmessungen. Lücken sind nicht gemessen; Raten beruhen nur auf verifizierten Intervallen. Bei älteren Schrittdaten ohne verifizierte Quelle können Raten fehlen.','Résumés à la minute des mesures réelles de la montre. Lacunes non mesurées ; taux issus d’intervalles vérifiés. Les anciens enregistrements sans source vérifiée peuvent omettre certains taux.','Resúmenes por minuto de mediciones reales del reloj. Huecos sin medir; tasas de intervalos verificados. Los registros antiguos sin una fuente verificada pueden omitir tasas.'],
 distance:['Distance is estimated at 0.70 m per step.','Distanz aus Schritten geschätzt (0,70 m pro Schritt).','Distance estimée à 0,70 m par pas.','Distancia estimada a 0,70 m por paso.'],
 pulse:['Heart rate','Puls','Pouls','Pulso'],
 steps:['Steps / min','Schritte / Min.','Pas / min','Pasos / min'],
 meters:['Estimated distance / min','Geschätzte Distanz / Min.','Distance estimée / min','Distancia estimada / min'],
 energy:['Estimated energy / min','Geschätzte Energie / Min.','Énergie estimée / min','Energía estimada / min'],
 ends:['Set / game ends (rounded to minute)','Satzenden (auf Minuten gerundet)','Fins de manche (arrondies à la minute)','Fines de set (redondeados al minuto)'],
 end:['End {0}: {1} min','Ende {0}: {1} Min.','Fin {0} : {1} min','Fin {0}: {1} min'],
 minute:['Min.','Min.','Min.','Min.'],
 elapsed:['Elapsed recording (min)','Messzeit (Min.)','Temps de mesure (min)','Tiempo de registro (min)'],
 table:['Minute values','Minutenwerte','Valeurs par minute','Valores por minuto'],
 missing:['No timed readings available for charts.','Keine Messwerte mit Zeitstempel für Charts verfügbar.','Aucune mesure horodatée pour les courbes.','Sin mediciones con tiempo para los gráficos.'],
 omitted:['Charts exceed this link’s limit. Summary retained; use a narrower result filter to share the chart.','Chart-Limit dieses Links erreicht. Zusammenfassung bleibt; wähle für den Chart eine kleinere Ergebnisauswahl.','Limite de courbes du lien atteinte. Résumé conservé ; filtre les résultats plus précisément.','Límite de gráficos del enlace. Se conserva el resumen; filtra menos resultados para compartir el gráfico.'],
 last:['Last measured around {0}','Zuletzt gemessen ca. {0}','Dernière mesure vers {0}','Última medición aprox. {0}'],
 stale:['No recent chart readings. Waiting for the watch.','Keine aktuellen Chart-Messwerte. Warte auf die Uhr.','Pas de mesures récentes. En attente de la montre.','Sin mediciones recientes. Esperando al reloj.'],
 capped:['Chart coverage is limited to the first six recording hours.','Chart-Zeitraum auf die ersten sechs Messstunden begrenzt.','Courbes limitées aux six premières heures de mesure.','Gráficos limitados a las primeras seis horas de registro.'],
 paused:['Match paused or between games; values are not extrapolated.','Partie pausiert oder Satzpause; Werte werden nicht hochgerechnet.','Match en pause ou entre les manches ; aucune extrapolation.','Partido en pausa o entre sets; sin extrapolación.'],
};
const msg=(key,...args)=>t(...copy[key],...args);
const n=(value,digits=0)=>new Intl.NumberFormat(language(),{maximumFractionDigits:digits}).format(value);
const node=(tag,text='',cls='')=>{const el=document.createElement(tag);el.textContent=text;if(cls)el.className=cls;return el;};
const svg=(tag,attrs={})=>{const el=document.createElementNS('http://www.w3.org/2000/svg',tag);for(const [k,v] of Object.entries(attrs))el.setAttribute(k,String(v));return el;};
const text=(x,y,label,extra={})=>{const el=svg('text',{x,y,...extra});el.textContent=label;return el;};
const metrics=[{key:'pulse',unit:'bpm',column:1,kind:'line',digits:0},{key:'steps',unit:'steps/min',column:2,kind:'bars',digits:0},
  {key:'meters',unit:'m/min',column:2,kind:'bars',factor:.7,digits:1},{key:'energy',unit:'kcal/min',column:3,kind:'bars',digits:1}];
function reading(row,metric){return row[metric.column]===null?null:row[metric.column]*(metric.factor??1);}
const niceMax=(value,pulse)=>{const max=Math.max(pulse?40:1,value);const step=10**Math.floor(Math.log10(max/4));return Math.ceil(max/step)*step;};
function chartCard(timeline,metric,{reference=null}={}){
  const values=timeline.rows.map(row=>({m:row[0],v:reading(row,metric)})).filter(p=>p.v!==null);
  if(!values.length)return null;
  const card=node('figure','','minute-chart-card');
  card.dataset.metric=metric.key;
  const head=node('figcaption');
  head.append(node('strong',msg(metric.key)),node('span',metric.unit,'minute-unit'));
  const box=svg('svg',{viewBox:'0 0 320 146',role:'img','aria-label':msg(metric.key)+' '+metric.unit});
  const X0=41,X1=306,Y0=8,Y1=111;
  const max=niceMax(Math.max(...values.map(p=>p.v),reference?.high??0),metric.kind==='line');
  const x=m=>X0+(X1-X0)*m/timeline.minutes;
  const y=v=>Y1-(Y1-Y0)*v/max;
  if(reference&&metric.key==='pulse')box.append(svg('rect',{x:X0,y:y(reference.high),width:X1-X0,height:y(reference.low)-y(reference.high),class:'minute-reference-band'}));
  for(const v of [0,max/2,max]){
    box.append(svg('line',{x1:X0,x2:X1,y1:y(v),y2:y(v),class:'minute-grid'}),text(X0-5,y(v)+3,n(v,1),{'text-anchor':'end',class:'minute-axis'}));
  }
  for(const [index,m] of timeline.ends){
    box.append(svg('line',{x1:x(m),x2:x(m),y1:Y0,y2:Y1,class:'minute-marker','data-end':index+1}));
  }
  if(metric.kind==='line'){
    let previous=null;
    for(const {m,v} of values){
      if(previous&&previous.m===m-1)box.append(svg('line',{x1:x(previous.m+.5),x2:x(m+.5),y1:y(previous.v),y2:y(v),class:'minute-line'}));
      box.append(svg('circle',{cx:x(m+.5),cy:y(v),r:timeline.minutes>120?1:2.5,class:'minute-point'}));
      previous={m,v};
    }
  }else{
    for(const {m,v} of values){
      const width=(X1-X0)/timeline.minutes;
      box.append(svg('rect',{x:x(m)+width*.1,y:v===0?Y1-1:y(v),width:Math.max(.3,width*.8),height:Math.max(1,Y1-y(v)),rx:Math.min(2,width*.2),class:'minute-bar'}));
    }
  }
  const ticks=timeline.minutes===1?[0,1]:[0,Math.floor(timeline.minutes/2),timeline.minutes];
  for(const [i,m] of ticks.entries())box.append(text(x(m),125,n(m),{'text-anchor':i===0?'start':i===ticks.length-1?'end':'middle',class:'minute-axis'}));
  box.append(text((X0+X1)/2,141,msg('elapsed'),{'text-anchor':'middle',class:'minute-axis'}));
  card.append(head,box);
  return card;
}
/** A single compact chart with an approximate replay-position cursor; readings remain actual minute bins. */
export function replayMetricChart(timeline,reference){
  const metric=metrics.find(m=>timeline.rows.some(row=>reading(row,m)!==null));
  if(!metric)return null;
  const card=chartCard(timeline,metric,{reference:metric.key==='pulse'?reference:null});
  const box=card.querySelector('svg');
  const cursor=svg('line',{x1:41,x2:41,y1:8,y2:111,class:'minute-replay-cursor'});
  box.append(cursor);
  return {card,move(minute){
    const position=41+265*Math.max(0,Math.min(timeline.minutes,minute))/timeline.minutes;
    cursor.setAttribute('x1',String(position));cursor.setAttribute('x2',String(position));
  }};
}
export function renderVitalTimeline(host,raw,{audience=false,observedMinute,paused=false}={}){
  const timeline=cleanVitalTimeline(raw);
  if(!timeline){host.replaceChildren(node('p',msg('missing'),'minute-note'));return;}
  const heading=node('h4',msg(audience?'audience':'title'));
  const helpWasOpen=host.querySelector('details.context-help')?.open;
  const oldTrigger=host.querySelector('details.context-help > summary');
  const focusWasHelp=Boolean(oldTrigger&&oldTrigger===document.activeElement);
  const valuesWereOpen=host.querySelector('details.minute-values')?.open;
  const notes=[msg('method'),msg('distance')];
  if(timeline.ends.length)notes.push(msg('ends')+': '+timeline.ends.map(([index,min])=>msg('end',index+1,n(min))).join(' · '));
  const helpHeader=contextHelp(heading,msg('help'),notes,{open:helpWasOpen});
  const charts=node('div','','minute-charts');
  for(const metric of metrics){const figure=chartCard(timeline,metric);if(figure)charts.append(figure);}
  host.replaceChildren(helpHeader);
  if(Number.isSafeInteger(observedMinute)){
    const when=new Intl.DateTimeFormat(language(),{hour:'2-digit',minute:'2-digit'}).format(new Date(observedMinute*60_000));
    host.append(node('p',msg('last',when)+(paused?' · '+msg('paused'):''),'minute-note'));
  }
  host.append(charts);
  const missingMetrics=metrics.filter(metric=>!timeline.rows.some(row=>reading(row,metric)!==null));
  if(missingMetrics.length){
    const stepsOnly=missingMetrics.length===2&&missingMetrics.every(metric=>metric.column===2);
    host.append(node('p',stepsOnly?msg('missingSteps'):msg('missingMetrics',missingMetrics.map(metric=>msg(metric.key)).join(' · ')),'minute-note minute-unavailable-metrics'));
  }
  if(timeline.minutes===MAX_TIMELINE_MINUTES)host.append(node('p',msg('capped'),'minute-note'));
  if(timeline.ends.length){
    const legend=node('div','','minute-end-legend');
    const label=node('span',msg('endsShort'),'minute-end-label');
    const marks=node('ul','','minute-end-marks');marks.setAttribute('aria-label',msg('ends'));
    for(const [index,min] of timeline.ends){
      const mark=node('li',msg('endShort',index+1,n(min)));
      mark.setAttribute('aria-label',msg('end',index+1,n(min)));marks.append(mark);
    }
    legend.append(label,marks);host.append(legend);
  }
  const details=node('details','','minute-values');
  details.open=Boolean(valuesWereOpen);
  details.append(node('summary',msg('table')));
  const table=node('table'),thead=node('thead'),header=node('tr');
  for(const label of [msg('minute'),...metrics.map(m=>msg(m.key)+' ('+m.unit+')')]){
    const cell=node('th',label);cell.setAttribute('scope','col');header.append(cell);
  }
  thead.append(header);table.append(thead);
  const tbody=node('tbody');
  for(const row of timeline.rows){
    const tr=node('tr');const time=node('th',n(row[0])+'–'+n(row[0]+1));time.setAttribute('scope','row');tr.append(time);
    for(const metric of metrics){const v=reading(row,metric);tr.append(node('td',v===null?'—':n(v,metric.digits)));}
    tbody.append(tr);
  }
  table.append(tbody);details.append(table);host.append(details);
  if(focusWasHelp)helpHeader.querySelector('summary').focus({preventScroll:true});
}
export function renderTimelineUnavailable(host,omitted=false,stale=false){
  host.replaceChildren(node('p',msg(stale?'stale':omitted?'omitted':'missing'),'minute-note'));
}
