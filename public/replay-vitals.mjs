import {t,language} from './locale.mjs';
import {cleanVitalTimeline,replayMetricChart} from './vital-charts.mjs?v=3';
import {contextHelp} from './context-help.mjs?v=1';

/** Interpolate position only, never readings or point timestamps. End markers are rounded minutes. */
export function approximateReplayMinute(timeline,gameCount,gameIndex,progress){
  if(!timeline||!Number.isSafeInteger(gameCount)||gameCount<1||!Number.isSafeInteger(gameIndex)||gameIndex<0||gameIndex>=gameCount||!Number.isFinite(progress))return null;
  const position=gameIndex+Math.min(1,Math.max(0,progress));
  const anchors=new Map([[0,0],[gameCount,timeline.minutes]]);
  for(const [index,minute] of timeline.ends)if(index<gameCount)anchors.set(index+1,minute);
  const pairs=[...anchors].sort((a,b)=>a[0]-b[0]);
  for(let i=1;i<pairs.length;i++){
    const [a,start]=pairs[i-1],[b,end]=pairs[i];
    if(position<=b)return start+(end-start)*(position-a)/(b-a);
  }
  return timeline.minutes;
}
export function replayMinuteReading(timeline,position){
  const minute=Math.max(0,Math.min(timeline.minutes-1,Math.floor(position)));
  return {minute,row:timeline.rows.find(row=>row[0]===minute)||null};
}
export function replayPulseLevel(bpm,range){
  if(!Number.isFinite(bpm)||!range||range.count<5||!Number.isFinite(range.low)||!Number.isFinite(range.high))return null;
  return bpm<range.low?'below':bpm>range.high?'above':'typical';
}
const copy={
 title:['Vitals replay','Vitalwerte im Replay','Replay des données vitales','Repetición de datos vitales'],
 help:['About approximate synchronization','Über die ungefähre Synchronisierung','À propos de la synchronisation approximative','Acerca de la sincronización aproximada'],
 approximate:['Timing approx. · set ends','Zeitabgleich ca. · Satzenden','Temps approx. · fins de manche','Tiempo aprox. · finales de set'],
 fallback:['Timing approx. · recording','Zeitabgleich ca. · Messverlauf','Temps approx. · mesure','Tiempo aprox. · medición'],
 method:['Point timestamps were not recorded. The cursor follows rally progress between available rounded set endings, or across the measured timeline where timing is missing. This is not the measured time of a point. Only recorded minute readings are shown; gaps stay empty.','Punktzeiten wurden nicht aufgezeichnet. Der Cursor folgt dem Ballwechselfortschritt zwischen verfügbaren gerundeten Satzenden; bei fehlenden Zeiten dem Messverlauf. Dies ist nicht der gemessene Zeitpunkt eines Punkts. Nur gemessene Minutenwerte werden angezeigt; Lücken bleiben leer.','Les heures des points n’ont pas été enregistrées. Le curseur suit la progression des échanges entre les fins de manche arrondies disponibles, ou le déroulement des mesures si ces repères manquent. Ce n’est pas l’heure mesurée d’un point. Seules les mesures par minute sont affichées ; les lacunes restent vides.','No se registraron los tiempos de los puntos. El cursor sigue el progreso de los peloteos entre los finales de set redondeados disponibles o el registro de mediciones cuando faltan referencias. No es el momento medido de un punto. Solo se muestran mediciones por minuto; los huecos quedan vacíos.'],
 comparison:['Pulse is compared with your usual range of earlier same-sport and same-mode match averages (at least five). This is not a medical assessment or an exact point intensity.','Der Puls wird mit deinem üblichen Bereich früherer Partiedurchschnittswerte derselben Sportart und Spielart verglichen (mindestens fünf). Keine medizinische Bewertung oder punktgenaue Intensität.','Le pouls est comparé à la plage habituelle des moyennes de matchs antérieurs de même sport et mode (au moins cinq). Ce n’est ni une évaluation médicale ni une intensité point par point.','El pulso se compara con el intervalo habitual de promedios de partidos previos del mismo deporte y modalidad (al menos cinco). No es una evaluación médica ni una intensidad exacta por punto.'],
 distance:['Distance is estimated at 0.70 m per step.','Distanz aus Schritten geschätzt (0,70 m pro Schritt).','Distance estimée à 0,70 m par pas.','Distancia estimada a 0,70 m por paso.'],
 minute:['Measurement minute {0}–{1}','Messminute {0}–{1}','Minute de mesure {0}–{1}','Minuto de medición {0}–{1}'],
 pulse:['Heart rate','Puls','Pouls','Pulso'],
 steps:['Steps / min','Schritte / Min.','Pas / min','Pasos / min'],
 meters:['Est. distance / min','Gesch. Distanz / Min.','Distance est. / min','Distancia est. / min'],
 energy:['Est. energy / min','Gesch. Energie / Min.','Énergie est. / min','Energía est. / min'],
 below:['Pulse below usual','Puls unter üblich','Pouls inférieur à l’habitude','Pulso por debajo de lo habitual'],
 typical:['Pulse in usual range','Puls im üblichen Bereich','Pouls dans la plage habituelle','Pulso en el intervalo habitual'],
 above:['Pulse above usual','Puls über üblich','Pouls supérieur à l’habitude','Pulso por encima de lo habitual'],
 range:['Usual pulse range {0}–{1} bpm · {2} matches','Üblicher Pulsbereich {0}–{1} bpm · {2} Partien','Plage habituelle {0}–{1} bpm · {2} matchs','Intervalo habitual {0}–{1} bpm · {2} partidos'],
 noRange:['Not enough comparable matches for usual pulse range','Zu wenige vergleichbare Partien für üblichen Pulsbereich','Trop peu de matchs comparables pour la plage habituelle','Faltan partidos comparables para el intervalo habitual'],
 noPulse:['No pulse reading in this minute','Kein Pulswert in dieser Minute','Pas de mesure du pouls à cette minute','Sin medición de pulso en este minuto'],
};
const msg=(key,...args)=>t(...copy[key],...args);
const n=(x,digits=0)=>new Intl.NumberFormat(language(),{maximumFractionDigits:digits}).format(x);
export function mountReplayVitals(panel,raw,gameCount,reference){
  const timeline=cleanVitalTimeline(raw);if(!timeline||!gameCount)return null;
  const doc=panel.ownerDocument||document;
  const node=(tag,text='',cls='')=>{const el=doc.createElement(tag);el.textContent=text;if(cls)el.className=cls;return el;};
  const section=node('section','','replay-vitals');
  section.append(contextHelp(node('h4',msg('title')),msg('help'),[msg('method'),msg('comparison'),msg('distance')]));
  section.append(node('p',msg(timeline.ends.length?'approximate':'fallback'),'replay-vitals-approximation'));
  const current=node('p','','replay-vitals-minute'),chart=replayMetricChart(timeline,reference);
  section.append(current);if(chart)section.append(chart.card);
  const grid=node('dl','','replay-vitals-grid'),fields=new Map();
  const available=[['pulse',1,0,'bpm'],['steps',2,1,''],['meters',2,2,'m'],['energy',3,3,'kcal']]
    .filter(([,column])=>timeline.rows.some(row=>row[column]!==null));
  for(const [key,,index] of available){
    const tile=node('div','','replay-vitals-value'),reading=node('dd','—');
    tile.append(node('dt',msg(key)),reading);grid.append(tile);fields.set(index,reading);
  }
  section.append(grid);
  const level=node('p','','replay-vitals-level');
  const rangeLabel=node('p',reference?.count>=5?msg('range',n(reference.low,1),n(reference.high,1),n(reference.count)):msg('noRange'),'replay-vitals-range');
  // Do not fill the replay with placeholders for metrics never measured in this recording.
  if(fields.has(0))section.append(level,rangeLabel);
  panel.append(section);
  let previous=-1;
  return {show(game,progress){
    const position=approximateReplayMinute(timeline,gameCount,game,progress);if(position===null)return;
    chart?.move(position);
    const {minute,row}=replayMinuteReading(timeline,position);
    if(minute===previous)return;previous=minute;
    current.textContent=msg('minute',n(minute),n(minute+1));
    const bpm=row?.[1]??null,steps=row?.[2]??null,energy=row?.[3]??null;
    const values=[bpm,steps,steps===null?null:steps*.7,energy];
    for(const [,,i,unit] of available)fields.get(i).textContent=values[i]===null?'—':n(values[i],i>=2?1:0)+(unit?' '+unit:'');
    const rating=replayPulseLevel(bpm,reference);
    level.dataset.level=rating||'unknown';level.textContent=rating?msg(rating):bpm===null?msg('noPulse'):msg('noRange');
    if(rating===null&&bpm!==null)level.hidden=true;else level.hidden=false;
  }};
}
