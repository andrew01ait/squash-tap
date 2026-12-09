import {language,t} from './locale.mjs';
import {durationText} from './transfer-copy.mjs?v=17';
import {rowWinner} from './interchange.mjs?v=0.16.0';

const labels={
  results:['Match record','Matchbilanz','Bilan des matchs','Balance de partidos'],
  players:['Player overview','Spielerübersicht','Vue des joueurs','Resumen de jugadores'],
  people:['Your player list','Deine Spielerliste','Votre liste de joueurs','Tu lista de jugadores'],
  scoped:['Current result filters','Aktuelle Ergebnisfilter','Filtres de résultats actifs','Filtros actuales de resultados'],
  played:['Matches','Partien','Matchs','Partidos'],
  rate:['Win rate','Siegquote','Taux de victoire','Tasa de victorias'],
  wins:['Wins','Siege','Victoires','Victorias'],
  losses:['Losses','Niederlagen','Défaites','Derrotas'],
  average:['Avg. match time','Ø Matchdauer','Durée moyenne','Duración media'],
  timed:['Based on {0} recorded match times','Basis: {0} erfasste Matchzeiten','Sur {0} durées de match enregistrées','Según {0} duraciones registradas'],
  active:['Active players','Aktive Spieler','Joueurs actifs','Jugadores activos'],
  recent:['Played in last 30 days','In den letzten 30 Tagen gespielt','Ont joué ces 30 derniers jours','Jugaron en los últimos 30 días'],
  archived:['Archived','Archiviert','Archivés','Archivados'],
};
const msg=(key,...args)=>t(...labels[key],...args);
const el=(tag,css='',value)=>{
  const node=document.createElement(tag);if(css)node.className=css;if(value!==undefined)node.textContent=value;return node;
};
const svg=(tag,attrs)=>{
  const node=document.createElementNS('http://www.w3.org/2000/svg',tag);
  for(const [name,value] of Object.entries(attrs))node.setAttribute(name,value);return node;
};
const graphic=()=>svg('svg',{viewBox:'0 0 120 120','aria-hidden':'true',focusable:'false'});
const count=value=>new Intl.NumberFormat(language()).format(value);

export function resultBannerRecord(rows=[]){
  let won=0,lost=0;
  for(const row of rows){const winner=rowWinner(row);if(winner===0)won++;else if(winner===1)lost++;}
  const recorded=won+lost;
  return {played:rows.length,won,lost,winRate:recorded?Math.round(won*100/recorded):null};
}

function winsGraphic(rate){
  const box=el('div','journal-banner__graphic');
  const chart=graphic();
  const circle={cx:60,cy:60,r:48,pathLength:100,fill:'none','stroke-width':9};
  chart.append(svg('circle',{...circle,class:rate===null?'journal-banner__ring-empty':'journal-banner__ring-loss'}));
  if(rate>0)chart.append(svg('circle',{...circle,class:'journal-banner__ring-win',transform:'rotate(-90 60 60)','stroke-dasharray':rate+' '+(100-rate)}));
  const readout=el('div','journal-banner__rate');
  readout.append(el('strong','',rate===null?'—':new Intl.NumberFormat(language(),{style:'percent'}).format(rate/100)),el('span','',msg('rate')));
  box.append(chart,readout);return box;
}

function playersGraphic(){
  const box=el('div','journal-banner__graphic journal-banner__graphic--people');
  const chart=graphic();
  chart.append(svg('circle',{cx:60,cy:60,r:48,class:'journal-banner__people-orbit'}));
  chart.append(svg('path',{d:'M48 51a11 11 0 1 0 22 0 11 11 0 1 0-22 0Zm-9 33v-3a15 15 0 0 1 15-15h10a15 15 0 0 1 15 15v3',class:'journal-banner__person-main'}));
  chart.append(svg('path',{d:'M34 43a8 8 0 0 0 0 16m-9 16v-2a11 11 0 0 1 11-11h4m45-19a8 8 0 0 1 0 16m9 16v-2a11 11 0 0 0-11-11h-4',class:'journal-banner__person-extra'}));
  box.append(chart);return box;
}

function banner(kind,title,scope,illustration){
  const card=el('div','journal-banner journal-banner--'+kind);
  const body=el('div','journal-banner__body');
  body.append(el('p','journal-banner__title',title),el('p','journal-banner__scope',scope));
  const metrics=el('dl','journal-banner__metrics');body.append(metrics);
  card.append(illustration,body);
  return {card,metrics,body};
}

function metric(metrics,label,value,tone=''){
  const group=el('div','journal-banner__metric'+(tone?' journal-banner__metric--'+tone:''));
  group.append(el('dt','',label),el('dd','',value));metrics.append(group);
}

export function renderResultsBanner(container,{rows=[],scope,averageSeconds=null,timedCount=0}={}){
  if(!container)return;
  const {played,won,lost,winRate}=resultBannerRecord(rows);
  const ui=banner('results',msg('results'),scope||msg('scoped'),winsGraphic(winRate));
  metric(ui.metrics,msg('played'),count(played));
  metric(ui.metrics,msg('wins'),count(won),'win');
  metric(ui.metrics,msg('losses'),count(lost),'loss');
  if(timedCount>0&&Number.isFinite(averageSeconds)&&averageSeconds>=0){
    metric(ui.metrics,msg('average'),durationText(Math.round(averageSeconds)),'duration');
    ui.body.append(el('p','journal-banner__note',msg('timed',count(timedCount))));
  }
  container.replaceChildren(ui.card);
}

export function renderPlayersBanner(container,{active=0,recent=0,archived=0}={}){
  if(!container)return;
  const ui=banner('players',msg('players'),msg('people'),playersGraphic());
  metric(ui.metrics,msg('active'),count(active),'active');
  metric(ui.metrics,msg('recent'),count(recent));
  metric(ui.metrics,msg('archived'),count(archived));
  container.replaceChildren(ui.card);
}
