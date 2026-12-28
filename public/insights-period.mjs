import {chartRow,disclosure,item,preview} from './insight-cards.mjs?v=1';
import {language,t} from './locale.mjs';
import {localDate,rowWinner} from './interchange.mjs?v=0.16.0';

const labels={
  help:['About this comparison','Über diesen Vergleich','À propos de cette comparaison','Acerca de esta comparación'],
  title:['Compare periods','Zeiträume vergleichen','Comparer les périodes','Comparar períodos'],
  current:['This month','Dieser Monat','Ce mois-ci','Este mes'],
  last3:['Last 3 calendar months','Letzte 3 Kalendermonate','3 derniers mois calendaires','Últimos 3 meses naturales'],
  last6:['Last 6 calendar months','Letzte 6 Kalendermonate','6 derniers mois calendaires','Últimos 6 meses naturales'],
  previous3:['Previous 3 full months','Vorherige 3 volle Monate','3 mois complets précédents','3 meses completos anteriores'],
  previous6:['Previous 6 full months','Vorherige 6 volle Monate','6 mois complets précédents','6 meses completos anteriores'],
  previous1:['Previous month','Voriger Monat','Mois précédent','Mes anterior'],
  all:['All time','Gesamter Zeitraum','Depuis le début','Todo el historial'],
  first:['A · Period to evaluate','A · Zeitraum im Fokus','A · Période à évaluer','A · Período a evaluar'],
  second:['B · Comparison period','B · Vergleichszeitraum','B · Période de référence','B · Período de comparación'],
  windows:['Dates are inclusive. “Last” includes this month through today; “previous” uses full months and excludes this month.','Die angegebenen Tage zählen mit. „Letzte“ schließt den laufenden Monat bis heute ein; „vorherige“ zählt nur abgeschlossene Monate.','Les dates sont incluses. « Derniers » inclut le mois en cours jusqu’à aujourd’hui ; « précédents » ne compte que les mois complets.','Las fechas son inclusivas. «Últimos» incluye el mes en curso hasta hoy; «anteriores» solo cuenta meses completos.'],
  filters:['These two date selectors replace the main date filter here. Sport, mode and event filters still apply.','Hier gelten diese zwei Zeiträume statt des allgemeinen Datumsfilters. Sport, Modus und Veranstaltung bleiben gefiltert.','Ces deux périodes remplacent le filtre de date principal ici. Les filtres de sport, de mode et d’événement restent actifs.','Aquí estos dos selectores sustituyen al filtro de fecha general. Se mantienen los filtros de deporte, modalidad y evento.'],
  portable:['Only matches in this Phone Link are included.','Nur Partien aus diesem Phone Link werden berücksichtigt.','Seuls les matchs de ce lien sont inclus.','Solo se incluyen los partidos de este enlace.'],
  overlap:['These periods overlap, so the same match can count in A and B.','Die Zeiträume überschneiden sich. Eine Partie kann in A und B zählen.','Les périodes se chevauchent : un match peut compter dans A et B.','Los períodos se solapan: un partido puede contar tanto en A como en B.'],
  identical:['Same timeframe in A and B. Choose another period to compare.','A und B haben denselben Zeitraum. Wähle zum Vergleich einen anderen Zeitraum.','A et B couvrent la même période. Choisissez une autre période à comparer.','A y B cubren el mismo período. Elige otro período para comparar.'],
  delta:['{0} percentage points · A vs B','{0} Prozentpunkte · A gegenüber B','{0} points de pourcentage · A par rapport à B','{0} puntos porcentuales · A frente a B'],
  compactDelta:['{0} pp','{0} Pkt.','{0} pts','{0} pp'],
  tied:['0 percentage points · Same win rate','0 Prozentpunkte · Gleiche Siegquote','0 point · Même taux de victoire','0 puntos · Misma tasa de victorias'],
  wins:['{0} won · {1} lost','{0} gewonnen · {1} verloren','{0} gagnés · {1} perdus','{0} ganados · {1} perdidos'],
  empty:['No matches in this period','Keine Partien in diesem Zeitraum','Aucun match sur cette période','No hay partidos en este período'],
  compact:['A: {0} · B: {1}','A: {0} · B: {1}','A : {0} · B : {1}','A: {0} · B: {1}'],
  recorded:['Saved dates: {0}','Gespeicherte Spieltage: {0}','Dates enregistrées : {0}','Fechas guardadas: {0}'],
};
const msg=(key,...values)=>t(...labels[key],...values);
const choices=['current','last3','last6','previous1','previous3','previous6','all'];
const pad=x=>String(x).padStart(2,'0');
const civil=(y,m,d)=>String(y).padStart(4,'0')+'-'+pad(m+1)+'-'+pad(d);
const localCivil=now=>civil(now.getFullYear(),now.getMonth(),now.getDate());
const monthEdge=(y,m,day)=>{
  const date=new Date(Date.UTC(y,m,day));
  return civil(date.getUTCFullYear(),date.getUTCMonth(),date.getUTCDate());
};

export function periodBounds(key,now=new Date()){
  if(key==='all')return {from:null,to:null};
  const y=now.getFullYear(),m=now.getMonth();
  const previous={previous1:1,previous3:3,previous6:6}[key];
  if(previous)return {from:monthEdge(y,m-previous,1),to:monthEdge(y,m,0)};
  const span={last3:3,last6:6}[key]||1;
  return {from:monthEdge(y,m-span+1,1),to:localCivil(now)};
}

const within=(date,{from,to})=>(!from||date>=from)&&(!to||date<=to);
const isoDate=/^\d{4}-\d{2}-\d{2}$/;
function countPeriod(entries,range){
  let won=0,lost=0,first=null,last=null;
  for(const entry of entries){
    if(!within(entry.date,range))continue;
    if(entry.won)won++;else lost++;
    if(!first||entry.date<first)first=entry.date;
    if(!last||entry.date>last)last=entry.date;
  }
  return {...range,first,last,won,lost,total:won+lost,rate:won+lost?100*won/(won+lost):null};
}

export function comparePeriods(rows,aKey='current',bKey='all',now=new Date()){
  const aBound=periodBounds(aKey,now), bBound=periodBounds(bKey,now), entries=[];
  for(const row of rows){
    let date;
    try{date=localDate(row);}catch{continue;}
    if(isoDate.test(date))entries.push({date,won:rowWinner(row)===0});
  }
  const a=countPeriod(entries,aBound),b=countPeriod(entries,bBound);
  const same=a.from===b.from&&a.to===b.to;
  const overlap=!same&&(!a.to||!b.from||a.to>=b.from)&&(!b.to||!a.from||b.to>=a.from);
  const delta=!same&&a.total&&b.total?Math.round(a.rate)-Math.round(b.rate):null;
  return {a,b,same,overlap,delta};
}

const rangeText=(from,to)=>{
  const fmt=new Intl.DateTimeFormat(language(),{dateStyle:'medium',timeZone:'UTC'});
  const render=date=>fmt.format(new Date(date+'T12:00:00Z'));
  return from===to?render(from):render(from)+' – '+render(to);
};

function selector(title,value){
  const label=item('label',title,'insight-cohort'), select=item('select');
  for(const key of choices){
    const option=item('option',msg(key));option.value=key;select.append(option);
  }
  select.value=value;
  label.append(select);
  return {label,select};
}

export function renderPeriodInsights(container,{rows=[],selection,onCardsChanged,partial=false,now=new Date()}={}){
  const wasOpen=[...container.querySelectorAll('details[open]')].some(card=>card.id==='stats-period-comparison');
  const {card,summary,content}=disclosure('stats-period-comparison',msg('title'));
  const a=selector(msg('first'),choices.includes(selection?.periodA)?selection.periodA:'current');
  const b=selector(msg('second'),choices.includes(selection?.periodB)?selection.periodB:'all');
  const controls=item('div','','stats-insight-controls');
  controls.append(a.label,b.label);
  const comparison=item('div','','stats-comparison-bars');
  const header=item('div','','phone-comparison-header');
  const help=item('details','','phone-period-help'), trigger=item('summary','?');
  trigger.setAttribute('aria-label',msg('help'));
  trigger.setAttribute('title',msg('help'));
  const helpBody=item('div','','phone-period-help-body');
  help.append(trigger,helpBody);
  header.append(controls,help);content.append(header,comparison);
  help.open=Boolean(selection?.periodHelpOpen);
  help.addEventListener('toggle',()=>{if(selection)selection.periodHelpOpen=help.open;});
  const winText=rate=>rate===null?'—':Math.round(rate)+'%';
  function update(){
    if(selection){selection.periodA=a.select.value;selection.periodB=b.select.value;}
    const result=comparePeriods(rows,a.select.value,b.select.value,now);
    const arrow=result.delta>0?'↑ +':result.delta<0?'↓ −':'';
    const signed=arrow?arrow+Math.abs(result.delta):null;
    const caption=msg('compact',winText(result.a.rate),winText(result.b.rate));
    preview(summary,[caption,signed?msg('compactDelta',signed):null].filter(Boolean).join(' · '),result.a.rate,result.b.rate);
    const list=[];
    for(const [letter,option,period,kind] of [['A',a.select.value,result.a,'positive'],['B',b.select.value,result.b,'previous']]){
      const numbers=period.total?msg('wins',period.won,period.lost):msg('empty');
      list.push(chartRow(letter+' · '+msg(option),period.rate,numbers,kind));
    }
    const status=result.same?msg('identical'):result.delta===null?'':result.delta===0?msg('tied'):
      msg('delta',signed);
    if(status){
      const trend=item('p',status,result.same?'stats-subline':'stats-time');
      if(signed)trend.dataset.direction=result.delta>0?'up':'down';
      list.push(trend);
    }
    const notes=[['A',result.a],['B',result.b]].map(([letter,period])=>{
      const dates=period.from?rangeText(period.from,period.to):period.first?msg('recorded',rangeText(period.first,period.last)):'';
      return dates?letter+' · '+dates:'';
    }).filter(Boolean);
    if(result.overlap)notes.push(msg('overlap'));
    notes.push(msg('filters'),msg('windows'));
    if(partial)notes.push(msg('portable'));
    helpBody.replaceChildren(...notes.map(line=>item('p',line,'stats-subline')));
    comparison.replaceChildren(...list);
  }
  a.select.addEventListener('change',update);
  b.select.addEventListener('change',update);
  update();card.open=Boolean(wasOpen);container.replaceChildren(card);onCardsChanged?.();
}
