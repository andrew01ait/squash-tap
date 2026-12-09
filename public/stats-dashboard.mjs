import {t} from './locale.mjs';
import {tx,durationText} from './transfer-copy.mjs?v=17';
import {statistics,rowWinner} from './interchange.mjs?v=0.16.0';
import {newest} from './transfer-state.mjs?v=10';
import {item} from './insight-cards.mjs?v=1';

const copy={
  winRate:['Win rate','Siegquote','Taux de victoire','Tasa de victorias'],
  wins:['Wins','Siege','Victoires','Victorias'],
  losses:['Losses','Niederlagen','Défaites','Derrotas'],
  form:['Recent form','Formkurve','Forme récente','Forma reciente'],
  latest:['Latest {0}','Letzte {0}','{0} derniers','Últimos {0}'],
  before:['Previous {0}','Vorherige {0}','{0} précédents','{0} anteriores'],
  delta:['{0} percentage points','{0} Prozentpunkte','{0} points de pourcentage','{0} puntos porcentuales'],
  missing:['Compare after 20 matches in the same sport and mode.','Vergleich ab 20 Partien derselben Sportart und desselben Modus.','Comparaison après 20 matchs du même sport et du même mode.','Compara tras 20 partidos del mismo deporte y modalidad.'],
  winsLoss:['Wins: {0}. Losses: {1}.','Siege: {0}. Niederlagen: {1}.','Victoires : {0}. Défaites : {1}.','Victorias: {0}. Derrotas: {1}.'],
  empty:['No matches for these filters.','Keine Partien für diese Filter.','Aucun match pour ces filtres.','No hay partidos para estos filtros.'],
  allMatches:['{0} matches','{0} Partien','{0} matchs','{0} partidos'],
  oneMatch:['1 match','1 Partie','1 match','1 partido'],
  average:['Avg. match time','Ø Partiedauer','Durée moyenne','Duración media'],
  timed:['{0} of {1} timed','{0} von {1} mit Zeit','{0} sur {1} chronométrés','{0} de {1} con tiempo'],
};
const msg=(key,...args)=>t(...copy[key],...args);
const svg=(tag,attrs)=>{
  const el=document.createElementNS('http://www.w3.org/2000/svg',tag);
  for(const [name,value] of Object.entries(attrs))el.setAttribute(name,value);
  return el;
};

export function recentWindows(rows){
  const ordered=newest(rows);
  return {latest:ordered.slice(0,10),previous:ordered.slice(10,20)};
}

function winRing(share){
  const insert=item('div','','dash-ring');
  const chart=svg('svg',{viewBox:'0 0 120 120','aria-hidden':'true',focusable:'false'});
  const circle={cx:60,cy:60,r:50,pathLength:100,fill:'none','stroke-width':9};
  chart.append(svg('circle',{...circle,class:Number.isFinite(share)?'dash-ring-loss':'dash-ring-empty'}));
  if(share>0)chart.append(svg('circle',{...circle,class:'dash-ring-win',transform:'rotate(-90 60 60)','stroke-dasharray':share+' '+(100-share)}));
  const readout=item('div','','dash-rate');
  readout.append(item('strong',share===null?'—':share+'%'),item('span',msg('winRate')));
  insert.append(chart,readout);return insert;
}

function resultRow(label,rows){
  const {won,lost,winRate}=statistics(rows);
  const el=item('div','','dash-form-row');
  const labelRow=item('div','','dash-form-label');
  labelRow.append(item('span',label),item('strong',winRate+'%'));
  const tiles=item('div','','dash-tiles');
  tiles.setAttribute('role','img');tiles.setAttribute('aria-label',msg('winsLoss',won,lost));
  for(const row of [...rows].reverse()){
    const win=rowWinner(row)===0;
    const block=item('span',tx(win?'W':'L'),win?'dash-win':'dash-loss');
    block.setAttribute('aria-hidden','true');tiles.append(block);
  }
  el.append(labelRow,tiles);
  return el;
}

export function paintDashboard(container,{rows,formRows,scope,formScope,averageSeconds=null,timedCount=0}){
  const record=statistics(rows);
  const total=item('div','','dash-hero');
  total.append(winRing(record.winRate));
  const recordBody=item('div','','dash-record');
  recordBody.append(item('strong',scope,'dash-scope'));
  if(!record.played)recordBody.append(item('p',msg('empty'),'dash-context'));
  else{
    recordBody.append(item('p',record.played===1?msg('oneMatch'):msg('allMatches',record.played),'dash-context'));
    const ledger=item('dl','','dash-ledger');
    for(const [name,value,cls] of [[msg('wins'),record.won,'dash-legend-win'],[msg('losses'),record.lost,'dash-legend-loss']]){
      const cell=item('div','','dash-count '+cls);
      cell.append(item('dt',name),item('dd',String(value)));ledger.append(cell);
    }
    recordBody.append(ledger);
    const duration=item('div','','dash-average');
    duration.append(item('span',msg('average')),item('strong',averageSeconds===null?'—':durationText(averageSeconds)));
    if(timedCount<record.played)duration.append(item('small',msg('timed',timedCount,record.played),'dash-context'));
    recordBody.append(duration);
  }
  total.append(recordBody);
  container.replaceChildren(total);
  const {latest,previous}=recentWindows(formRows);
  if(!latest.length)return;
  const form=item('div','','dash-form');
  const head=item('div','','dash-form-head'),name=item('div');
  name.append(item('h3',msg('form')));
  if(formScope)name.append(item('p',formScope,'dash-context'));
  head.append(name);form.append(head);
  if(previous.length===10){
    const delta=statistics(latest).winRate-statistics(previous).winRate;
    const stamp=item('p',msg('delta',(delta>0?'+':'')+delta),'dash-delta');
    stamp.dataset.direction=delta>0?'up':delta<0?'down':'equal';
    head.append(stamp);
  }
  form.append(resultRow(msg('latest',latest.length),latest));
  if(previous.length===10)form.append(resultRow(msg('before',10),previous));
  else form.append(item('p',msg('missing'),'dash-context'));
  container.append(form);
}
