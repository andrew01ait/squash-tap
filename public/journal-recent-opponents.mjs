import {language,t} from './locale.mjs';
import {localDate,rowWinner} from './interchange.mjs?v=0.16.0';
import {last30Days} from './transfer-state.mjs?v=10';

const labels={
  title:['Recent opponents','Letzte Gegner','Adversaires récents','Rivales recientes'],
  scope:['Most played against · Last 30 days · All sports','Häufigste Gegner · Letzte 30 Tage · Alle Sportarten','Les plus rencontrés · 30 derniers jours · Tous les sports','Rivales más frecuentes · Últimos 30 días · Todos los deportes'],
  empty:['No matches against active named opponents in this period.','In diesem Zeitraum keine Partien gegen aktive Gegner mit Namen.','Aucun match contre un adversaire actif et nommé durant cette période.','No hay partidos contra rivales activos con nombre durante este periodo.'],
  one:['1 meeting','1 Begegnung','1 rencontre','1 enfrentamiento'],
  meetings:['{0} meetings','{0} Begegnungen','{0} rencontres','{0} enfrentamientos'],
  record:['{0} W · {1} L','{0} S · {1} N','{0} V · {1} D','{0} V · {1} D'],
  open:['Show results against {0} in the last 30 days','Ergebnisse gegen {0} der letzten 30 Tage anzeigen','Voir les matchs contre {0} des 30 derniers jours','Ver partidos contra {0} de los últimos 30 días'],
  rate:['Win rate: {0}','Siegquote: {0}','Taux de victoire : {0}','Tasa de victorias: {0}'],
  highest:['Highest win rate','Höchste Siegquote','Meilleur taux de victoire','Mayor tasa de victorias'],
  lowest:['Lowest win rate','Niedrigste Siegquote','Plus faible taux de victoire','Menor tasa de victorias'],
  eligible:['Win-rate comparison includes opponents with at least 3 meetings.','Für den Siegquotenvergleich zählen Gegner mit mindestens 3 Begegnungen.','Seuls les adversaires rencontrés au moins 3 fois sont comparés.','La comparación incluye rivales con al menos 3 enfrentamientos.'],
};
const msg=(key,...args)=>t(...labels[key],...args);
const el=(tag,css='',value)=>{
  const node=document.createElement(tag);if(css)node.className=css;if(value!==undefined)node.textContent=value;return node;
};
const exactRate=(a,b)=>a.won*b.meetings-b.won*a.meetings;

export function recentOpponentSummary(rows=[],catalog=new Map(),now=new Date(),locale=language()){
  const bounds=last30Days(now), opponents=new Map();
  for(const row of rows){
    const day=localDate(row);
    if(!day||day<bounds.from||day>bounds.to)continue;
    const ids=new Set([row[4],row[0]==='3'?row[34]:null]);
    for(const id of ids){
      if(!id)continue;
      const player=catalog.get(id), name=player?.name?.trim();
      if(!name||player.archived)continue;
      if(!opponents.has(id))opponents.set(id,{id,name,meetings:0,won:0,lost:0});
      const stats=opponents.get(id);
      stats.meetings++;
      stats[rowWinner(row)===0?'won':'lost']++;
    }
  }
  const alphabetical=(a,b)=>a.name.localeCompare(b.name,locale)||String(a.id).localeCompare(String(b.id),'en');
  const ranked=[...opponents.values()].sort((a,b)=>b.meetings-a.meetings||alphabetical(a,b));
  const qualified=ranked.filter(x=>x.meetings>=3).sort((a,b)=>exactRate(a,b)||alphabetical(a,b));
  let lowest=null,highest=null;
  if(qualified.length>=2){
    if(exactRate(qualified[0],qualified[1])!==0)lowest=qualified[0];
    if(exactRate(qualified.at(-1),qualified.at(-2))!==0)highest=qualified.at(-1);
  }
  return {top:ranked.slice(0,3),lowest,highest,bounds};
}

export function renderRecentOpponents(container,{rows=[],catalog=new Map(),onOpponent,now=new Date()}={}){
  if(!container)return;
  const {top,lowest,highest,bounds}=recentOpponentSummary(rows,catalog,now);
  const number=new Intl.NumberFormat(language());
  const percent=new Intl.NumberFormat(language(),{style:'percent'});
  const header=el('div','recent-opponents__header');
  header.append(el('h3','recent-opponents__title',msg('title')),el('p','recent-opponents__scope',msg('scope')));
  const content=[header];
  const opponentName=(entry,css)=>{
    if(!onOpponent)return el('span',css,entry.name);
    const button=el('button',css,entry.name);
    button.type='button';
    button.setAttribute('aria-label',msg('open',entry.name));
    button.onclick=()=>onOpponent(entry.id,bounds);
    return button;
  };
  const brief=(entry)=>msg('record',number.format(entry.won),number.format(entry.lost));
  if(!top.length)content.push(el('p','recent-opponents__empty',msg('empty')));
  else{
    const list=el('ol','recent-opponents__list');
    for(const [index,entry] of top.entries()){
      const row=el('li','recent-opponents__row');
      const place=el('span','recent-opponents__rank',String(index+1));
      place.setAttribute('aria-hidden','true');
      const info=el('div','recent-opponents__info');
      const meetings=entry.meetings===1?msg('one'):msg('meetings',number.format(entry.meetings));
      info.append(opponentName(entry,'recent-opponents__name'),el('span','recent-opponents__record',meetings+' · '+brief(entry)));
      const rateText=percent.format(entry.won/entry.meetings);
      const rate=el('span','recent-opponents__rate',rateText);
      rate.setAttribute('aria-label',msg('rate',rateText));
      row.append(place,info,rate);list.append(row);
    }
    content.push(list);
    if(highest||lowest){
      const highlights=el('div','recent-opponents__highlights');
      for(const [kind,entry] of [['highest',highest],['lowest',lowest]]){
        if(!entry)continue;
        const highlight=el('div','recent-opponents__highlight recent-opponents__highlight--'+kind);
        highlight.append(el('span','recent-opponents__label',msg(kind)),opponentName(entry,'recent-opponents__name'),
          el('span','recent-opponents__record',percent.format(entry.won/entry.meetings)+' · '+brief(entry)));
        highlights.append(highlight);
      }
      content.push(highlights,el('p','recent-opponents__note',msg('eligible')));
    }
  }
  container.replaceChildren(...content);
}
