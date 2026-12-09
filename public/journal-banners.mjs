import {language,t} from './locale.mjs';
import {durationText,tx,momentText,outcomeText} from './transfer-copy.mjs?v=17';
import {rowWinner} from './interchange.mjs?v=0.16.0';

const labels={
  latest:['Latest matching result','Letztes passendes Ergebnis','Dernier résultat correspondant','Último resultado coincidente'],
  results:['Match history','Partieverlauf','Historique des matchs','Historial de partidos'],
  players:['Player overview','Spielerübersicht','Vue des joueurs','Resumen de jugadores'],
  people:['Your player list','Deine Spielerliste','Votre liste de joueurs','Tu lista de jugadores'],
  noResults:['No matches fit these filters.','Keine Partien für diese Filter.','Aucun match ne correspond à ces filtres.','Ningún partido coincide con estos filtros.'],
  open:['View match','Partie ansehen','Voir le match','Ver partido'],
  against:['vs. {0}','gegen {0}','contre {0}','contra {0}'],
  score:['Your side {0}, opponent {1}','Deine Seite {0}, Gegner {1}','Votre côté {0}, adversaire {1}','Tu lado {0}, rival {1}'],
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

export function renderResultsBanner(container,{row=null,scope,durationSeconds=null,onMatch}={}){
  if(!container)return;
  const card=el('div','journal-banner journal-banner--results');
  const body=el('div','journal-banner__body');
  body.append(el('p','journal-banner__title',msg(row?'latest':'results')));
  if(!row){
    card.className+=' journal-banner--empty';
    body.append(el('p','journal-banner__scope',msg('noResults')));
    card.append(body);container.replaceChildren(card);return;
  }
  const won=rowWinner(row)===0;
  card.dataset.outcome=won?'won':'lost';
  const score=el('div','journal-banner__score');
  const a=count(Number(row[11])), b=count(Number(row[12]));
  const outcome=outcomeText(row);
  score.setAttribute('role','img');score.setAttribute('aria-label',msg('score',a,b)+'. '+outcome);
  const digits=el('strong','journal-banner__digits',a+'–'+b);
  digits.setAttribute('aria-hidden','true');
  score.append(digits,el('span','journal-banner__outcome',outcome));
  const opponent=[row[5]||tx('Opponent'),row[0]==='3'&&row[25]==='doubles'?row[35]:''].filter(Boolean).join(' + ');
  body.append(el('p','journal-banner__opponent',msg('against',opponent)));
  const context=[momentText(row,7,false),scope,Number.isFinite(durationSeconds)?durationText(durationSeconds):''].filter(Boolean).join(' · ');
  body.append(el('p','journal-banner__scope',context));
  if(onMatch){
    const button=el('button','quiet journal-banner__open',msg('open'));
    button.type='button';button.addEventListener('click',()=>onMatch(row[1]));
    body.append(button);
  }
  card.append(score,body);container.replaceChildren(card);
}

export function renderPlayersBanner(container,{active=0,recent=0,archived=0}={}){
  if(!container)return;
  const ui=banner('players',msg('players'),msg('people'),playersGraphic());
  metric(ui.metrics,msg('active'),count(active),'active');
  metric(ui.metrics,msg('recent'),count(recent));
  metric(ui.metrics,msg('archived'),count(archived));
  container.replaceChildren(ui.card);
}
