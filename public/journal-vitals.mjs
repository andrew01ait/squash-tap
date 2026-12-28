import {t,language} from './locale.mjs';
import {localDate} from './interchange.mjs?v=0.16.0';
import {rowMode,rowSport} from './sports.mjs?v=0.16.3';
import {newest} from './transfer-state.mjs?v=10';
import {durationText} from './transfer-copy.mjs?v=17';
import {chartRow,disclosure,item,preview,shareBar} from './insight-cards.mjs?v=1';
import {intensityLevels} from './vitals-data.mjs?v=2';
import {renderVitalTimeline,renderTimelineUnavailable} from './vital-charts.mjs?v=3';
import {contextHelp} from './context-help.mjs?v=1';

const copy = {
  title:['Vitals','Vitalwerte','Données vitales','Datos vitales'],
  match:['Match vitals','Vitalwerte dieser Partie','Données vitales du match','Datos vitales del partido'],
  noData:['No vitals in this selection.','Keine Vitalwerte in dieser Auswahl.','Aucune donnée vitale dans cette sélection.','No hay datos vitales en esta selección.'],
  scope:['{0} of {1} matches with vitals','{0} von {1} Partien mit Vitalwerten','Données vitales pour {0} matchs sur {1}','Datos vitales en {0} de {1} partidos'],
  count:['{0} of {1} matches','{0} von {1} Partien','{0} matchs sur {1}','{0} de {1} partidos'],
  averages:['Measurements','Messwerte','Mesures','Mediciones'],
  explain:['Only measurements included in this phone transfer. Averages give each measured match equal weight. Missing readings do not count as zero.','Nur Messwerte aus dieser Übertragung. In den Durchschnitten zählt jede gemessene Partie gleich viel. Fehlende Werte zählen nicht als null.','Uniquement les mesures de ce transfert. Chaque match mesuré a le même poids dans la moyenne. Les valeurs manquantes ne valent pas zéro.','Solo mediciones de esta transferencia. Cada partido medido pesa lo mismo en las medias. Los valores ausentes no cuentan como cero.'],
  avPulse:['Avg. heart rate','Ø Puls','Fréquence cardiaque moy.','Frecuencia cardíaca media'],
  range:['Heart rate range','Pulsbereich','Plage de fréquence cardiaque','Rango de frecuencia cardíaca'],
  steps:['Steps','Schritte','Pas','Pasos'],
  avSteps:['Avg. steps','Ø Schritte','Pas moyens','Pasos medios'],
  kcal:['Estimated energy','Geschätzter Energieverbrauch','Énergie estimée','Energía estimada'],
  avKcal:['Avg. estimated energy','Ø geschätzter Energieverbrauch','Énergie estimée moyenne','Energía estimada media'],
  distance:['Estimated distance','Geschätzte Distanz','Distance estimée','Distancia estimada'],
  avDistance:['Avg. estimated distance','Ø geschätzte Distanz','Distance estimée moyenne','Distancia estimada media'],
  distanceMethod:['Estimated from steps (0.70 m per step).','Aus Schritten geschätzt (0,70 m pro Schritt).','Estimée d’après les pas (0,70 m par pas).','Estimada a partir de los pasos (0,70 m por paso).'],
  matchValue:['This match','Diese Partie','Ce match','Este partido'],
  myAverage:['Your avg.','Dein Ø','Votre moy.','Tu media'],
  referenceCount:['{0} prior','{0} davor','{0} avant','{0} anteriores'],
  baselineDetails:['About this comparison','Zum Vergleich','À propos de la comparaison','Sobre la comparación'],
  baselineHelp:['Your reference uses up to 10 earlier measured matches in this journal, in the same sport and play mode. Each available match counts once per metric. Step, distance and energy totals also depend on match length.','Dein Vergleich nutzt bis zu 10 frühere gemessene Partien aus diesem Journal, in derselben Sportart und Spielart. Pro Wert zählt jede Partie mit einer Messung gleich. Schritte, Distanz und Energie hängen auch von der Spieldauer ab.','La référence utilise jusqu’à 10 matchs antérieurs mesurés de ce journal, du même sport et du même mode. Chaque match mesuré compte une fois par indicateur. Les totaux de pas, de distance et d’énergie dépendent aussi de la durée.','La referencia usa hasta 10 partidos anteriores medidos de este diario, del mismo deporte y modo. Cada partido medido cuenta una vez por indicador. Los totales de pasos, distancia y energía también dependen de la duración.'],
  noReference:['No earlier match with this reading.','Keine frühere Partie mit diesem Messwert.','Aucun match antérieur avec cette mesure.','Ningún partido anterior con esta medición.'],
  intensityMissing:['Not enough comparable pulse readings','Zu wenige vergleichbare Pulswerte','Trop peu de mesures de pouls comparables','Faltan mediciones de pulso comparables'],
  intensityHow:['Calculated from average heart rate, using at least five earlier matches with pulse data.','Berechnet aus dem Durchschnittspuls und mindestens fünf früheren Partien mit Pulsmessung.','Calculée d’après le pouls moyen et au moins cinq matchs antérieurs avec mesure du pouls.','Calculada con el pulso medio y al menos cinco partidos anteriores con datos de pulso.'],
  onWatch:['Watch rating','Einstufung der Uhr','Évaluation de la montre','Valoración del reloj'],
  fromJournal:['Journal estimate','Schätzung aus dem Journal','Estimation du journal','Estimación del diario'],
  recentCount:['{0} shown','{0} angezeigt','{0} affichés','{0} mostrados'],
  lowShort:['Below','Darunter','En dessous','Por debajo'],
  usualShort:['Usual','Üblich','Habituel','Habitual'],
  highShort:['Above','Darüber','Au-dessus','Por encima'],
  active:['Recorded active time','Erfasste aktive Zeit','Temps actif enregistré','Tiempo activo registrado'],
  intensity:['Personal intensity','Persönliche Intensität','Intensité personnelle','Intensidad personal'],
  explainIntensity:['Compared with your own match history, not a medical assessment.','Vergleich mit deiner eigenen Partienhistorie, keine medizinische Bewertung.','Par rapport à vos matchs précédents, sans avis médical.','En comparación con tus partidos anteriores; no es una evaluación médica.'],
  below:['Below usual','Unter dem üblichen Niveau','Sous le niveau habituel','Por debajo de lo habitual'],
  typical:['Usual','Im üblichen Bereich','Dans la plage habituelle','En el rango habitual'],
  above:['Above usual','Über dem üblichen Niveau','Au-dessus du niveau habituel','Por encima de lo habitual'],
  recent:['Recent matches with vitals','Letzte Partien mit Vitalwerten','Derniers matchs avec données vitales','Últimos partidos con datos vitales'],
  result:['Match {0}','Partie {0}','Match {0}','Partido {0}'],
};
const msg=(key,...args)=>t(...copy[key],...args);
const n=(value,digits=0)=>new Intl.NumberFormat(language(),{minimumFractionDigits:digits,maximumFractionDigits:digits}).format(value);
// Match the watch's 0.70 m/step estimate; the phone never assumes GPS distance.
export const estimatedKm=steps=>Number.isFinite(steps)&&steps>=0?steps*0.70/1000:null;

function earlierThan(candidate,row){
  const day=localDate(candidate), matchDay=localDate(row);
  if(day!==matchDay)return day<matchDay;
  // Within a day don't guess ordering of legacy rows that have no start time.
  const a=Date.parse(candidate[7]),b=Date.parse(row[7]);
  return Number.isFinite(a)&&Number.isFinite(b)&&a<b;
}
function quantile(sorted,q){
  const i=(sorted.length-1)*q,lo=Math.floor(i),hi=Math.ceil(i);
  return sorted[lo]+(sorted[hi]-sorted[lo])*(i-lo);
}
export function matchVitalsBaseline(row,report,rows=[],reports=new Map()){
  const eligible=row?newest(rows.filter(candidate=>candidate[1]!==row[1] && reports.has(candidate[1])
    && rowSport(candidate)===rowSport(row) && rowMode(candidate)===rowMode(row)
    && earlierThan(candidate,row))).slice(0,10):[];
  const result=summarizeVitals(eligible,reports);
  const pulses=eligible.map(candidate=>reports.get(candidate[1])?.avgBpm)
    .filter(Number.isFinite).sort((a,b)=>a-b);
  if(pulses.length>=5){
    const median=quantile(pulses,.5);
    result.pulseRange={low:Math.min(quantile(pulses,.2),median-3),high:Math.max(quantile(pulses,.8),median+3),count:pulses.length};
  }else result.pulseRange=null;
  if(intensityLevels.includes(report.intensity))result.rating={level:report.intensity,source:'onWatch'};
  else if(Number.isFinite(report.avgBpm)&&result.pulseRange){
    const {low,high,count}=result.pulseRange;
    result.rating={level:report.avgBpm<low?'below':report.avgBpm>high?'above':'typical',source:'fromJournal',count};
  }else result.rating=null;
  return result;
}

export function summarizeVitals(rows, reports) {
  const excludeMissing=key=>{
    const values=rows.map(row=>reports.get(row[1])?.[key]).filter(Number.isFinite);
    return {count:values.length, average:values.length
      ?values.reduce((sum,value)=>sum+value,0)/values.length:null};
  };
  const intensity={below:0,typical:0,above:0};
  const measured=rows.filter(row=>reports.has(row[1]));
  for (const row of measured) {
    const level=reports.get(row[1]).intensity;
    if (intensityLevels.includes(level)) intensity[level]++;
  }
  const steps=excludeMissing('steps');
  return {measured,avgBpm:excludeMissing('avgBpm'),steps,
    distance:{count:steps.count,average:estimatedKm(steps.average)},kcal:excludeMissing('kcal'),intensity};
}
function tile(label,value,detail){
  const cell=item('div','','vitals-tile');
  cell.append(item('dt',label),item('dd',value));
  if (detail) cell.append(item('small',detail));
  return cell;
}
function strip(report){
  const parts=[];
  if (report.avgBpm!==undefined) parts.push(n(report.avgBpm)+' bpm');
  if (report.steps!==undefined) parts.push(n(report.steps)+' '+msg('steps'),'≈ '+n(estimatedKm(report.steps),2)+' km');
  if (report.kcal!==undefined) parts.push('≈ '+n(report.kcal)+' kcal');
  if (report.intensity) parts.push(msg(report.intensity));
  if (!parts.length) parts.push(msg('range'));
  return parts.join(' · ');
}
function formatMetric(key,value){
  if(key==='avgBpm')return n(value)+' bpm';
  if(key==='distance')return '≈ '+n(value,2)+' km';
  if(key==='kcal')return '≈ '+n(value)+' kcal';
  return n(value);
}
function comparisonMetric(key,label,value,base){
  const block=item('div','','vitals-compare-metric');
  block.append(item('h5',msg(label)));
  const scale=Math.max(value,base.average??0);
  const makeRow=(caption,v,kind)=>{
    const row=item('div','','vitals-compare-row');
    const bar=shareBar(scale?100*v/scale:0,kind);
    row.append(item('span',caption),item('strong',formatMetric(key,v)),bar);
    return row;
  };
  block.append(makeRow(msg('matchValue'),value,'positive'));
  if(base.count){
    block.append(makeRow(msg('myAverage')+' · '+msg('referenceCount',base.count),base.average,'previous'));
  }else block.append(item('small',msg('noReference'),'vitals-note'));
  return block;
}
function intensityCard(rating){
  const block=item('div','','vitals-rating');
  const head=item('div','','vitals-rating-title');
  head.append(item('h5',msg('intensity')));
  if(!rating){
    block.append(head,item('p',msg('intensityMissing'),'vitals-note'));
    return block;
  }
  block.dataset.level=rating.level;
  head.append(item('strong',msg(rating.level)));
  const scale=item('div','','vitals-rating-scale');
  scale.setAttribute('aria-hidden','true');
  const captions={below:'lowShort',typical:'usualShort',above:'highShort'};
  for(const key of intensityLevels){
    const segment=item('span',msg(captions[key]));
    segment.dataset.level=key;
    if(key===rating.level)segment.dataset.active='true';
    scale.append(segment);
  }
  const source=msg(rating.source)+(rating.count?' · '+msg('referenceCount',rating.count):'');
  block.append(head,scale,item('small',source,'vitals-note'));
  return block;
}
export function renderMatchVitals(host,report,{row,rows,reports}={}) {
  const title=item('h4',msg('match'));
  const baseline=matchVitalsBaseline(row,report,rows,reports);
  const visual=item('div','','vitals-compare');
  const metrics=[
    ['avgBpm','avPulse',report.avgBpm],['steps','steps',report.steps],
    ['distance','distance',estimatedKm(report.steps)],['kcal','kcal',report.kcal],
  ];
  for(const [key,label,value] of metrics)if(Number.isFinite(value))visual.append(comparisonMetric(key,label,value,baseline[key]));
  const extras=item('dl','','vitals-tiles vitals-extras');
  if (report.minBpm!==undefined || report.maxBpm!==undefined) {
    const low=report.minBpm===undefined?'—':n(report.minBpm);
    const high=report.maxBpm===undefined?'—':n(report.maxBpm);
    extras.append(tile(msg('range'),low+'–'+high+' bpm'));
  }
  if (report.activeSeconds!==undefined) extras.append(tile(msg('active'),durationText(Math.round(report.activeSeconds))));
  const header=contextHelp(title,msg('baselineDetails'),[msg('baselineHelp'),msg('distanceMethod'),msg('intensityHow')+' '+msg('explainIntensity')]);
  host.replaceChildren(header,intensityCard(baseline.rating));
  if(report.timeline||report.timelineOmitted||report.timelineUnavailable){
    const charts=item('section','','minute-timeline');
    if(report.timeline)renderVitalTimeline(charts,report.timeline);
    else renderTimelineUnavailable(charts,report.timelineOmitted);
    host.append(charts);
  }
  if(visual.children.length)host.append(visual);
  if(extras.children.length)host.append(extras);
}
export function renderVitalsInsights(host,{rows,reports,onMatch,opponents}){
  if (!reports.size) {host.replaceChildren();return;}
  const state=host.querySelector('details')?.open;
  const recentOpen=host.querySelector('details.vitals-recent')?.open;
  const helpOpen=host.querySelector('details.context-help')?.open;
  const stats=summarizeVitals(rows,reports);
  const {card,summary,content}=disclosure('stats-vitals',msg('title'));
  card.open=Boolean(state);
  if (!stats.measured.length){
    preview(summary,msg('noData'));
    content.append(item('p',msg('noData'),'stats-subline'));
    host.replaceChildren(card);
    return;
  }
  preview(summary,msg('scope',stats.measured.length,rows.length),100*stats.measured.length/rows.length);
  const notes=[msg('explain'),msg('distanceMethod'),msg('explainIntensity')];
  content.append(contextHelp(item('h4',msg('averages')),msg('baselineDetails'),notes,{open:helpOpen}));
  const tiles=item('dl','','vitals-tiles');
  for (const [key,label] of [['avgBpm','avPulse'],['steps','avSteps'],['distance','avDistance'],['kcal','avKcal']]){
    const {average,count}=stats[key];
    if (count) tiles.append(tile(msg(label),formatMetric(key,average),msg('count',count,rows.length)));
  }
  if (tiles.children.length) content.append(tiles);
  const intensityTotal=Object.values(stats.intensity).reduce((a,b)=>a+b,0);
  if (intensityTotal) {
    content.append(item('h4',msg('intensity')));
    const levels=item('div','','vitals-intensity');
    for (const level of intensityLevels) {
      const count=stats.intensity[level];
      levels.append(chartRow(msg(level),100*count/intensityTotal,msg('count',count,intensityTotal),level==='typical'?'positive':'previous'));
    }
    content.append(levels);
  }
  const recent=item('details','','vitals-recent');
  recent.open=Boolean(recentOpen);
  const recentRows=newest(stats.measured).slice(0,10);
  const recentSummary=item('summary');
  recentSummary.append(item('strong',msg('recent')),item('small',msg('recentCount',recentRows.length)));
  recent.append(recentSummary);
  const list=item('ul','','vitals-matches');
  for (const row of recentRows) {
    const date=new Intl.DateTimeFormat(language(),{dateStyle:'medium',timeZone:'UTC'}).format(new Date(localDate(row)+'T12:00:00Z'));
    const line=item('li'), link=item('button','','vitals-match secondary');
    link.type='button';
    const details=[date,msg('result',row[3]),opponents?.(row)].filter(Boolean);
    link.append(item('strong',details.join(' · ')),item('span',strip(reports.get(row[1]))));
    link.addEventListener('click',()=>onMatch?.(row[1]));
    line.append(link);list.append(line);
  }
  recent.append(list);content.append(recent);
  host.replaceChildren(card);
}
