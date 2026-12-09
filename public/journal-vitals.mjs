import {t,language} from './locale.mjs';
import {localDate} from './interchange.mjs?v=0.16.0';
import {newest} from './transfer-state.mjs?v=10';
import {durationText} from './transfer-copy.mjs?v=17';
import {chartRow,disclosure,item,preview} from './insight-cards.mjs?v=1';
import {intensityLevels} from './vitals-data.mjs?v=1';

const copy = {
  title:['Vitals','Vitalwerte','Données vitales','Datos vitales'],
  match:['Match vitals','Vitalwerte dieser Partie','Données vitales du match','Datos vitales del partido'],
  noData:['No vitals in this selection.','Keine Vitalwerte in dieser Auswahl.','Aucune donnée vitale dans cette sélection.','No hay datos vitales en esta selección.'],
  scope:['{0} of {1} matches with vitals','{0} von {1} Partien mit Vitalwerten','Données vitales pour {0} matchs sur {1}','Datos vitales en {0} de {1} partidos'],
  count:['{0} of {1} matches','{0} von {1} Partien','{0} matchs sur {1}','{0} de {1} partidos'],
  explain:['Only measurements included in this phone transfer. Averages give each measured match equal weight. Missing readings do not count as zero.','Nur Messwerte aus dieser Übertragung. In den Durchschnitten zählt jede gemessene Partie gleich viel. Fehlende Werte zählen nicht als null.','Uniquement les mesures de ce transfert. Chaque match mesuré a le même poids dans la moyenne. Les valeurs manquantes ne valent pas zéro.','Solo mediciones de esta transferencia. Cada partido medido pesa lo mismo en las medias. Los valores ausentes no cuentan como cero.'],
  avPulse:['Avg. heart rate','Ø Puls','Fréquence cardiaque moy.','Frecuencia cardíaca media'],
  range:['Heart rate range','Pulsbereich','Plage de fréquence cardiaque','Rango de frecuencia cardíaca'],
  steps:['Steps','Schritte','Pas','Pasos'],
  avSteps:['Avg. steps','Ø Schritte','Pas moyens','Pasos medios'],
  kcal:['Estimated energy','Geschätzter Energieverbrauch','Énergie estimée','Energía estimada'],
  avKcal:['Avg. estimated energy','Ø geschätzter Energieverbrauch','Énergie estimée moyenne','Energía estimada media'],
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
const n=value=>new Intl.NumberFormat(language(),{maximumFractionDigits:0}).format(value);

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
  return {measured,avgBpm:excludeMissing('avgBpm'),steps:excludeMissing('steps'),
    kcal:excludeMissing('kcal'),intensity};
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
  if (report.steps!==undefined) parts.push(n(report.steps)+' '+msg('steps'));
  if (report.kcal!==undefined) parts.push('≈ '+n(report.kcal)+' kcal');
  if (report.intensity) parts.push(msg(report.intensity));
  if (!parts.length) parts.push(msg('range'));
  return parts.join(' · ');
}
export function renderMatchVitals(host,report) {
  const title=item('h4',msg('match'));
  const tiles=item('dl','','vitals-tiles');
  if (report.avgBpm!==undefined) tiles.append(tile(msg('avPulse'),n(report.avgBpm)+' bpm'));
  if (report.minBpm!==undefined || report.maxBpm!==undefined) {
    const low=report.minBpm===undefined?'—':n(report.minBpm);
    const high=report.maxBpm===undefined?'—':n(report.maxBpm);
    tiles.append(tile(msg('range'),low+'–'+high+' bpm'));
  }
  if (report.steps!==undefined) tiles.append(tile(msg('steps'),n(report.steps)));
  if (report.kcal!==undefined) tiles.append(tile(msg('kcal'),'≈ '+n(report.kcal)+' kcal'));
  if (report.activeSeconds!==undefined) tiles.append(tile(msg('active'),durationText(Math.round(report.activeSeconds))));
  if (report.intensity) tiles.append(tile(msg('intensity'),msg(report.intensity),msg('explainIntensity')));
  host.replaceChildren(title,tiles);
}
export function renderVitalsInsights(host,{rows,reports,onMatch,opponents}){
  if (!reports.size) {host.replaceChildren();return;}
  const state=host.querySelector('details')?.open;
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
  content.append(item('p',msg('explain'),'stats-subline'));
  const tiles=item('dl','','vitals-tiles');
  for (const [key,label,unit] of [['avgBpm','avPulse',' bpm'],['steps','avSteps',''],['kcal','avKcal',' kcal']]){
    const {average,count}=stats[key];
    if (count) tiles.append(tile(msg(label),(key==='kcal'?'≈ ':'')+n(average)+unit,msg('count',count,rows.length)));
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
    content.append(levels,item('p',msg('explainIntensity'),'stats-subline'));
  }
  content.append(item('h4',msg('recent')));
  const list=item('ul','','vitals-matches');
  for (const row of newest(stats.measured).slice(0,10)) {
    const date=new Intl.DateTimeFormat(language(),{dateStyle:'medium',timeZone:'UTC'}).format(new Date(localDate(row)+'T12:00:00Z'));
    const line=item('li'), link=item('button','','vitals-match secondary');
    link.type='button';
    const details=[date,msg('result',row[3]),opponents?.(row)].filter(Boolean);
    link.append(item('strong',details.join(' · ')),item('span',strip(reports.get(row[1]))));
    link.addEventListener('click',()=>onMatch?.(row[1]));
    line.append(link);list.append(line);
  }
  content.append(list);
  host.replaceChildren(card);
}
