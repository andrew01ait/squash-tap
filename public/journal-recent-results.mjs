import {item} from './insight-cards.mjs?v=1';
import {language,t} from './locale.mjs';
import {localDate} from './interchange.mjs?v=0.16.0';

const labels={
  activity:['Match activity','Spielaktivität','Activité des matchs','Actividad de partidos'],
  recent:['Last 28 days','Letzte 28 Tage','28 derniers jours','Últimos 28 días'],
  current:['Last 7 days','Letzte 7 Tage','7 derniers jours','Últimos 7 días'],
  previous:['Previous 7 days','7 Tage davor','7 jours précédents','7 días anteriores'],
  one:['1 match','1 Partie','1 match','1 partido'],
  count:['{0} matches','{0} Partien','{0} matchs','{0} partidos'],
  more:['↑ {0} more','↑ {0} mehr','↑ {0} de plus','↑ {0} más'],
  fewer:['↓ {0} fewer','↓ {0} weniger','↓ {0} de moins','↓ {0} menos'],
  same:['Same number of matches','Gleich viele Partien','Même nombre de matchs','Mismo número de partidos'],
  empty:['No matches in the last 28 days with these filters.','Mit diesen Filtern gibt es keine Partien in den letzten 28 Tagen.','Aucun match sur les 28 derniers jours avec ces filtres.','No hay partidos en los últimos 28 días con estos filtros.'],
  filters:['Includes today. Uses all matches that fit the current filters.','Einschließlich heute. Berücksichtigt alle Partien, die zu den aktuellen Filtern passen.','Aujourd’hui inclus. Tous les matchs correspondant aux filtres actuels sont comptés.','Incluye hoy. Se cuentan todos los partidos que coinciden con los filtros actuales.'],
};
const msg=(key,...values)=>t(...labels[key],...values);
const countText=n=>n===1?msg('one'):msg('count',n);
const dayFrom=(now,offset)=>new Date(Date.UTC(now.getFullYear(),now.getMonth(),now.getDate()+offset)).toISOString().slice(0,10);

export function recentResultActivity(rows=[],now=new Date()){
  const blocks=Array.from({length:4},(_,i)=>({from:dayFrom(now,-7*i-6),to:dayFrom(now,-7*i),count:0}));
  for(const row of rows){
    let date;
    try{date=localDate(row);}catch{continue;}
    const block=blocks.find(b=>date>=b.from&&date<=b.to);
    if(block)block.count++;
  }
  const total=blocks.reduce((sum,b)=>sum+b.count,0);
  return {blocks,total,delta:blocks[0].count-blocks[1].count};
}

function dateRange({from,to}){
  const format=new Intl.DateTimeFormat(language(),{month:'short',day:'numeric',timeZone:'UTC'});
  const dates=[from,to].map(day=>new Date(day+'T12:00:00Z'));
  return format.formatRange(...dates);
}

export function renderRecentResults(container,{rows=[],now=new Date()}={}){
  const {blocks,total,delta}=recentResultActivity(rows,now);
  const card=item('section','','recent-results');
  card.setAttribute('aria-label',msg('activity'));
  const header=item('header','','recent-results-header');
  header.append(item('h3',msg('activity')),item('span',msg('recent'),'recent-results-window'));
  card.append(header);
  if(!total){
    card.append(item('p',msg('empty'),'recent-results-note'));
  }else{
    const summary=item('div','','recent-results-summary');
    for(const [index,key] of ['current','previous'].entries()){
      const stat=item('div','','recent-results-stat');
      stat.append(item('span',msg(key)),item('strong',countText(blocks[index].count)));
      summary.append(stat);
    }
    const change=item('p',delta>0?msg('more',delta):delta<0?msg('fewer',-delta):msg('same'),'recent-results-delta');
    change.dataset.direction=delta>0?'up':delta<0?'down':'same';
    card.append(summary,change);
    const chart=item('ol','','recent-results-chart'),max=Math.max(...blocks.map(b=>b.count));
    for(const block of [...blocks].reverse()){
      const row=item('li','','recent-results-block');
      const caption=item('div','','recent-results-caption');
      caption.append(item('span',dateRange(block)),item('strong',countText(block.count)));
      const bar=item('progress','','recent-results-bar');bar.max=max;bar.value=block.count;
      bar.setAttribute('aria-hidden','true');
      row.append(caption,bar);chart.append(row);
    }
    card.append(chart);
  }
  card.append(item('p',msg('filters'),'recent-results-note'));
  container.replaceChildren(card);
}
