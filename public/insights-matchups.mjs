import {chartRow,disclosure,preview} from './insight-cards.mjs?v=1';
import {statistics,rowWinner,localDate} from './interchange.mjs?v=0.16.0';
import {rowMode,rowSport,rowRules} from './sports.mjs?v=0.16.3';
import {newest} from './transfer-state.mjs?v=10';
import {language,t} from './locale.mjs';
import {tx,sportText,modeText,momentText} from './transfer-copy.mjs?v=16';

const copy={
  shortOpp:['Head-to-head','Direkter Vergleich','Face-à-face','Cara a cara'],
  shortDoubles:['Doubles','Doppel','Double','Dobles'],
  opponents:['Against a specific opponent','Gegneranalyse','Analyse des adversaires','Análisis de oponentes'],
  opponent:['Opponent','Gegner','Adversaire','Oponente'],
  pairs:['Doubles partners and pairings','Doppelpaarungen','Équipes en double','Parejas de dobles'],
  partner:['Partner','Partner','Partenaire','Pareja'],
  scope:['Sport and mode','Sport und Modus','Sport et mode','Deporte y modalidad'],
  covered:['Based on the matches in this link. Other saved matches are not included.','Nur Partien aus diesem Link. Andere gespeicherte Partien sind nicht einbezogen.','Seuls les matchs de ce lien sont inclus.','Solo se incluyen los partidos de este enlace.'],
  min:['At least six meetings are needed to compare two equal periods.','Für zwei gleich große Zeitfenster sind mindestens sechs Duelle nötig.','Il faut au moins six rencontres pour comparer deux périodes égales.','Se necesitan al menos seis encuentros para comparar dos períodos iguales.'],
  empty:['No named opponents in this selection.','Keine benannten Gegner in dieser Auswahl.','Aucun adversaire nommé dans cette sélection.','No hay oponentes con nombre en esta selección.'],
  emptyDoubles:['No doubles matches in this selection.','Keine Doppelpartien in dieser Auswahl.','Aucun match en double dans cette sélection.','No hay partidos de dobles en esta selección.'],
  earlier:['Previous {0}','Vorherige {0}','{0} précédentes','{0} anteriores'],
  moreRecent:['Latest {0} matches against {1}','Letzte {0} Partien gegen {1}','{0} derniers matchs contre {1}','Últimos {0} partidos contra {1}'],
  latest:['Latest {0}','Letzte {0}','{0} dernières','Últimas {0}'],
  change:['Change','Veränderung','Variation','Cambio'],
  wins:['Win rate','Siegquote','Taux de victoire','Porcentaje de victorias'],
  pointMargin:['Point margin per match','Punktedifferenz pro Partie','Écart de points par match','Margen de puntos por partido'],
  gameMargin:['Game margin per match','Spieldifferenz pro Partie','Écart de jeux par match','Margen de juegos por partido'],
  setMargin:['Set margin per match','Satzdifferenz pro Partie','Écart de sets par match','Margen de sets por partido'],
  pointsCovered:['Recorded points (matches)','Erfasste Punkte (Partien)','Points saisis (matchs)','Puntos registrados (partidos)'],
  improving:['Point margin improved even though the win rate stayed the same.','Die Punktedifferenz wurde besser, obwohl die Siegquote gleich blieb.','L’écart de points s’est amélioré sans changement du taux de victoire.','Mejoró el margen de puntos aunque no cambió el porcentaje de victorias.'],
  recordedOnly:['Point margins use only matches with complete point totals.','Die Punktedifferenz beruht nur auf Partien mit vollständigen Punktzahlen.','L’écart de points est calculé uniquement sur les matchs dont tous les points sont disponibles.','El margen de puntos solo usa partidos con todos los puntos registrados.'],
  gamesRecordedOnly:['A game margin needs recorded game scores.','Eine Spieldifferenz benötigt erfasste Spielstände.','L’écart de jeux nécessite des scores de jeux.','El margen de juegos requiere marcadores de juegos.'],
  more:['Matches against {0}','Partien gegen {0}','Matchs contre {0}','Partidos contra {0}'],
  pairing:['Opponent pair','Gegnerpaar','Duo adverse','Pareja rival'],
  unknownPartner:['Unnamed partner','Partner ohne Namen','Partenaire sans nom','Pareja sin nombre'],
  unknownOpponent:['Unnamed opponent','Gegner ohne Namen','Adversaire sans nom','Oponente sin nombre'],
  record:['Record','Bilanz','Bilan','Balance'],
  unknown:['An unnamed or unidentified player is shown separately for each match.','Personen ohne eindeutige Zuordnung werden pro Partie getrennt angezeigt.','Un joueur non identifié est affiché séparément pour chaque match.','Los jugadores no identificados se muestran por separado en cada partido.'],
  partnerPage:['Partner {0}–{1} of {2}','Partner {0}–{1} von {2}','Partenaires {0}–{1} sur {2}','Parejas {0}–{1} de {2}'],
  pairPage:['Opponent pairs {0}–{1} of {2}','Gegnerpaare {0}–{1} von {2}','Duos adverses {0}–{1} sur {2}','Parejas rivales {0}–{1} de {2}'],
  previous:['Previous','Zurück','Précédent','Anterior'],
  next:['Next','Weiter','Suivant','Siguiente'],
  count:['{0} W · {1} L · n={2}','{0} S · {1} N · n={2}','{0} V · {1} D · n={2}','{0} G · {1} P · n={2}'],
};
const msg=(key,...args)=>t(...copy[key],...args);
const setKey=(sport,mode)=>JSON.stringify([sport,mode]);
const pairKey=ids=>JSON.stringify([...ids].sort());
const mean=(sum,n)=>n?sum/n:null;

function positiveNumber(value){return Number.isFinite(value)&&value>=0;}
function recordedScores(row){
  // A retirement before the first finished game does not imply 0 recorded games or points.
  if(![13,15,17,19,21,...(row[0]==='3'?[27,29]:[])].some(i=>row[i]!==''&&row[i]!=null))return null;
  return statistics([row]);
}

function trendTotals(rows){
  const stats=statistics(rows);
  let games=0,gameCount=0,points=0,pointCount=0;
  for(const row of rows){
    const recorded=recordedScores(row);
    if(!recorded) continue;
    const rules=rowRules(row);
    if(!rules.nested || recorded.gamesFor+recorded.gamesAgainst>0){
      games+=rules.nested?recorded.gamesFor-recorded.gamesAgainst:recorded.setsFor-recorded.setsAgainst;
      gameCount++;
    }
    if(recorded.unknownPointMatches===0&&positiveNumber(recorded.pointsFor)&&positiveNumber(recorded.pointsAgainst)&&recorded.pointsFor+recorded.pointsAgainst>0){
      points+=recorded.pointsFor-recorded.pointsAgainst;
      pointCount++;
    }
  }
  return {...stats,gameMargin:mean(games,gameCount),gameCount,
    setMargin:mean(stats.setsFor-stats.setsAgainst,stats.played),
    pointMargin:mean(points,pointCount),pointCount};
}

export function matchupWindows(rows){
  const first=rows[0];
  if(first&&rows.some(r=>rowSport(r)!==rowSport(first)||rowMode(r)!==rowMode(first)))throw new RangeError('Matchup windows require one sport and mode');
  const ordered=newest(rows);
  const size=Math.min(5,Math.floor(ordered.length/2));
  if(size<3)return null;
  const recent=trendTotals(ordered.slice(0,size)),previous=trendTotals(ordered.slice(size,2*size));
  return {size,recent,previous,pointsImprovedDespiteFlatWins:
    recent.won===previous.won&&recent.pointCount>=3&&previous.pointCount>=3&&recent.pointMargin>previous.pointMargin};
}

export function groupedOpponents(rows){
  const scopes=new Map();
  for(const row of rows){
    const sport=rowSport(row),mode=rowMode(row);
    for(const id of new Set([row[4],row[0]==='3'?row[34]:null].filter(Boolean))){
      const key=setKey(sport,mode);
      if(!scopes.has(key))scopes.set(key,{key,sport,mode,opponents:new Map()});
      const {opponents}=scopes.get(key);
      const fallback=(id===row[4]?row[5]:row[35])||id;
      if(!opponents.has(id))opponents.set(id,{id,fallback,rows:[]});
      opponents.get(id).rows.push(row);
    }
  }
  return scopes;
}

export function groupedDoubles(rows){
  const sports=new Map();
  for(const row of newest(rows.filter(r=>r[0]==='3'&&rowMode(r)==='doubles'))){
    const sport=rowSport(row);
    if(!sports.has(sport))sports.set(sport,{sport,partners:new Map(),pairs:new Map(),unidentified:0});
    const {partners,pairs}=sports.get(sport),match=row[1];
    const makePlayer=(id,fallback,role)=>({key:id?JSON.stringify(['player',id]):JSON.stringify(['unidentified',match,role]),
      id:id||null,fallback:fallback||'',role,match,date:localDate(row),reference:row[3]});
    const partner=makePlayer(row[32],row[33],'partner');
    const opponent=makePlayer(row[4],row[5],'opponent'),second=makePlayer(row[34],row[35],'opponent2');
    if([partner,opponent,second].some(p=>!p.id))sports.get(sport).unidentified++;
    const key=pairKey([opponent.key,second.key]);
    if(!pairs.has(key))pairs.set(key,{key,people:[opponent,second],count:0});
    pairs.get(key).count++;
    if(!partners.has(partner.key))partners.set(partner.key,{...partner,rows:[],matchups:new Map()});
    const person=partners.get(partner.key);
    person.rows.push(row);
    if(!person.matchups.has(key))person.matchups.set(key,[]);
    person.matchups.get(key).push(row);
  }
  return sports;
}

const element=(tag,label='',cls='')=>{
  const e=document.createElement(tag);if(cls)e.className=cls;if(label)e.textContent=label;return e;
};
const labelFor=(catalog,id,fallback)=>catalog?.get?.(id)?.name||fallback;
const note=label=>element('p',label,'insight-note');
const recordFromTotals=({won,lost,played})=>msg('count',won,lost,played);
const record=rows=>{
  let wins=0;for(const row of rows)if(rowWinner(row)===0)wins++;
  return msg('count',wins,rows.length-wins,rows.length);
};
function scopedLabel(o){return sportText(o.sport)+' · '+modeText(o.mode);}
function optionControl(label,options,selected,change){
  const wrap=element('label','', 'insight-control');
  const select=element('select');
  for(const [value,name] of options){const option=element('option',name);option.value=value;select.append(option);}
  select.value=selected;
  select.addEventListener('change',()=>change(select.value));
  wrap.append(element('span',label),select);return wrap;
}
function tableHeader(table,labels){
  const thead=element('thead'),row=element('tr');
  for(const label of labels){const cell=element('th',label);cell.scope='col';row.append(cell);}
  thead.append(row);table.append(thead);
}
function rowOf(tbody,name,values){
  const row=element('tr'),heading=element('th',name);heading.scope='row';row.append(heading);
  for(const value of values)row.append(element('td',value));
  tbody.append(row);
}
const signed=val=>val===null?'—':new Intl.NumberFormat(language(),{signDisplay:'exceptZero',maximumFractionDigits:1}).format(Math.round(val*10)/10);
const pct=value=>new Intl.NumberFormat(language(),{style:'percent',maximumFractionDigits:0}).format(value/100);
const delta=(a,b)=>a===null||b===null?null:a-b;

function recentList(rows,onMatch,caption){
  const details=element('details','','insight-disclosure');
  details.append(element('summary',caption));
  const list=element('ul','','insight-match-list');
  for(const row of newest(rows).slice(0,10)){
    const item=element('li'),text=momentText(row)+' · '+tx(rowWinner(row)===0?'Won':'Lost')+' '+row[11]+'–'+row[12];
    if(onMatch){
      const button=element('button',text,'secondary');button.type='button';
      button.addEventListener('click',()=>onMatch(row[1]));item.append(button);
    }else item.append(element('span',text));
    list.append(item);
  }
  details.append(list);return details;
}

function renderOpponent(card,scopes,catalog,selection,onMatch,partial,summary){
  card.replaceChildren();
  if(partial)card.append(note(msg('covered')));
  const available=[...scopes.values()].sort((a,b)=>scopedLabel(a).localeCompare(scopedLabel(b),language()));
  if(!available.length){preview(summary,msg('empty'));card.append(note(msg('empty')));return;}
  const scope=scopes.get(selection.opponentScope)||available[0];
  const options=[...scope.opponents.values()].sort((a,b)=>b.rows.length-a.rows.length||labelFor(catalog,a.id,a.fallback).localeCompare(labelFor(catalog,b.id,b.fallback),language()));
  const active=scope.opponents.get(selection.opponent)||options[0];
  const name=labelFor(catalog,active.id,active.fallback);
  const total=statistics(active.rows);
  preview(summary,name+' · '+tx('{0} won · {1} lost',total.won,total.lost),total.winRate);
  const controls=element('div','','insight-grid stats-insight-controls');
  function rerender(index){renderOpponent(card,scopes,catalog,selection,onMatch,partial,summary);card.querySelectorAll('select')[index]?.focus();}
  if(available.length>1) controls.append(optionControl(msg('scope'),available.map(o=>[o.key,scopedLabel(o)]),scope.key,v=>{selection.opponentScope=v;rerender(0);}));
  else controls.append(note(scopedLabel(scope)));
  controls.append(optionControl(msg('opponent'),options.map(o=>[o.id,labelFor(catalog,o.id,o.fallback)]),active.id,v=>{selection.opponent=v;rerender(available.length>1?1:0);}));
  card.append(controls,element('p',record(active.rows),'insight-metric'));
  const comparison=matchupWindows(active.rows);
  if(!comparison)card.append(note(msg('min')));
  else{
    const {previous,recent,size,pointsImprovedDespiteFlatWins}=comparison;
    const bars=element('div','','stats-comparison-bars');
    bars.append(chartRow(msg('earlier',size),previous.winRate,recordFromTotals(previous),'previous'),
      chartRow(msg('latest',size),recent.winRate,recordFromTotals(recent)));
    card.append(bars);
    const table=element('table','','insight-table stats-detail-table');
    tableHeader(table,['',msg('earlier',size),msg('latest',size),msg('change')]);
    const body=element('tbody');
    rowOf(body,msg('wins'),[pct(previous.winRate),pct(recent.winRate),signed(100*(recent.won-previous.won)/size)+' pp']);
    if(['tennis','padel'].includes(scope.sport))rowOf(body,msg('setMargin'),[signed(previous.setMargin),signed(recent.setMargin),signed(delta(recent.setMargin,previous.setMargin))]);
    rowOf(body,msg('gameMargin'),[signed(previous.gameMargin),signed(recent.gameMargin),signed(delta(recent.gameMargin,previous.gameMargin))]);
    rowOf(body,msg('pointMargin'),[signed(previous.pointMargin),signed(recent.pointMargin),signed(delta(recent.pointMargin,previous.pointMargin))]);
    rowOf(body,msg('pointsCovered'),[previous.pointCount+'/'+size,recent.pointCount+'/'+size,'—']);
    table.append(body);card.append(table);
    if(pointsImprovedDespiteFlatWins)card.append(element('p',msg('improving'),'insight-note insight-positive'));
    if(previous.pointCount<size||recent.pointCount<size)card.append(note(msg('recordedOnly')));
    if(previous.gameCount<size||recent.gameCount<size)card.append(note(msg('gamesRecordedOnly')));
  }
  card.append(recentList(active.rows,onMatch,active.rows.length>10?msg('moreRecent',10,name):msg('more',name)));
}

function personLabel(person,catalog){
  if(person.id)return labelFor(catalog,person.id,person.fallback);
  return (person.fallback||msg(person.role==='partner'?'unknownPartner':'unknownOpponent'))+' · '+person.date+' · '+person.reference;
}

function pagedMatrix(parent,partners,pairs,catalog,selection){
  const perPartners=10,perPairs=5;
  const maxPartners=Math.max(0,Math.ceil(partners.length/perPartners)-1),maxPairs=Math.max(0,Math.ceil(pairs.length/perPairs)-1);
  let pagePartners=Math.min(maxPartners,Math.max(0,selection.partnerPage||0));
  let pagePairs=Math.min(maxPairs,Math.max(0,selection.pairPage||0));
  const table=element('table','','insight-table insight-doubles-table');
  const scroller=element('div','','insight-matrix-scroll');
  scroller.append(table);parent.append(scroller);
  const pager=element('div','','insight-grid');
  function label(pair){return pair.people.map(p=>personLabel(p,catalog)).join(' + ');}
  const pagers=[];
  function makePager(kind){
    const wrapper=element('div','','insight-matrix-pager');
    const before=element('button',msg('previous'),'secondary'),after=element('button',msg('next'),'secondary');
    const caption=note('');caption.setAttribute('aria-live','polite');
    before.type=after.type='button';
    before.setAttribute('aria-label',msg('previous')+' · '+msg(kind==='partner'?'partner':'pairing'));
    after.setAttribute('aria-label',msg('next')+' · '+msg(kind==='partner'?'partner':'pairing'));
    before.addEventListener('click',()=>move(kind,-1));after.addEventListener('click',()=>move(kind,1));
    wrapper.append(caption,before,after);pager.append(wrapper);
    pagers.push({kind,before,after,caption});
  }
  function move(kind,direction){
    if(kind==='partner'){
      pagePartners=Math.min(maxPartners,Math.max(0,pagePartners+direction));selection.partnerPage=pagePartners;
    }else{
      pagePairs=Math.min(maxPairs,Math.max(0,pagePairs+direction));selection.pairPage=pagePairs;
    }
    draw();
  }
  if(maxPartners)makePager('partner');
  if(maxPairs)makePager('pair');
  if(pagers.length)parent.append(pager);
  function draw(){
    const a=pagePartners*perPartners,b=pagePairs*perPairs;
    const visiblePartners=partners.slice(a,a+perPartners),visiblePairs=pairs.slice(b,b+perPairs);
    table.replaceChildren();
    tableHeader(table,[msg('partner'),...visiblePairs.map(label)]);
    const body=element('tbody');
    for(const partner of visiblePartners)rowOf(body,personLabel(partner,catalog),visiblePairs.map(pair=>{
      const meetings=partner.matchups.get(pair.key);return meetings?record(meetings):'—';
    }));
    table.append(body);
    for(const item of pagers){
      const isPartner=item.kind==='partner',page=isPartner?pagePartners:pagePairs,max=isPartner?maxPartners:maxPairs;
      const start=isPartner?a:b,count=isPartner?visiblePartners.length:visiblePairs.length,total=isPartner?partners.length:pairs.length;
      item.caption.textContent=msg(isPartner?'partnerPage':'pairPage',start+1,start+count,total);
      item.before.disabled=page===0;item.after.disabled=page===max;
    }
  }
  draw();
}

function renderDoubles(card,sports,catalog,selection,partial,summary){
  card.replaceChildren();
  if(partial)card.append(note(msg('covered')));
  const available=[...sports.values()].sort((a,b)=>sportText(a.sport).localeCompare(sportText(b.sport),language()));
  if(!available.length){preview(summary,msg('emptyDoubles'));card.append(note(msg('emptyDoubles')));return;}
  const scope=sports.get(selection.doublesSport)||available[0];
  const controls=element('div','','insight-grid');
  if(available.length>1)controls.append(optionControl(msg('scope'),available.map(o=>[o.sport,sportText(o.sport)]),scope.sport,v=>{
    selection.doublesSport=v;selection.partnerPage=selection.pairPage=0;
    renderDoubles(card,sports,catalog,selection,partial,summary);
    card.querySelector('select')?.focus();
  }));
  else controls.append(note(sportText(scope.sport)));
  card.append(controls);
  if(scope.unidentified)card.append(note(msg('unknown')));
  const partners=[...scope.partners.values()].sort((a,b)=>b.rows.length-a.rows.length||personLabel(a,catalog).localeCompare(personLabel(b,catalog),language()));
  const partnersRows=partners.flatMap(p=>p.rows);
  const total=statistics(partnersRows);
  preview(summary,tx('{0} won · {1} lost',total.won,total.lost),total.winRate);
  const showPair=pair=>pair.people.map(p=>personLabel(p,catalog)).join(' + ');
  const pairs=[...scope.pairs.values()].sort((a,b)=>b.count-a.count||showPair(a).localeCompare(showPair(b),language()));
  const matrix=element('div','','insight-matrix');
  pagedMatrix(matrix,partners,pairs,catalog,selection);
  const mobile=element('div','','insight-partner-picker');
  const result=element('div');
  const active=scope.partners.get(selection.partner)||partners[0];
  const picker=optionControl(msg('partner'),partners.map(p=>[p.key,personLabel(p,catalog)]),active.key,v=>{
    selection.partner=v;drawPartner(scope.partners.get(v));
  });
  function drawPartner(partner){
    const table=element('table','','insight-table insight-partner-table');
    tableHeader(table,[msg('pairing'),msg('record')]);
    const body=element('tbody');
    for(const pair of pairs){
      const meetings=partner.matchups.get(pair.key);
      if(!meetings)continue;
      rowOf(body,showPair(pair),[record(meetings)]);
    }
    table.append(body);
    result.replaceChildren(element('p',record(partner.rows),'insight-metric'),table);
  }
  mobile.append(picker,result);card.append(matrix,mobile);drawPartner(active);
}

export function renderMatchupInsights(container,{rows=[],sport='all',mode='all',catalog=new Map(),onMatch,partial=false,selection={}}={}){
  const scoped=rows.filter(r=>(sport==='all'||sport===rowSport(r))&&(mode==='all'||mode===rowMode(r)));
  const open=new Set([...container.querySelectorAll('details.stats-disclosure[open]')].map(node=>node.id));
  const opp=disclosure('stats-opponent',msg('opponents'),msg('shortOpp'));
  opp.card.classList.add('insight-opponent-lab');
  renderOpponent(opp.content,groupedOpponents(scoped),catalog,selection,onMatch,partial,opp.summary);
  container.replaceChildren(opp.card);
  if(mode!=='singles'&&(sport!=='squash'||scoped.some(r=>rowMode(r)==='doubles'))){
    const pairs=disclosure('stats-doubles',msg('pairs'),msg('shortDoubles'));
    pairs.card.classList.add('insight-doubles');
    renderDoubles(pairs.content,groupedDoubles(scoped),catalog,selection,partial,pairs.summary);
    container.append(pairs.card);
  }
  for(const detail of container.querySelectorAll('.stats-disclosure'))detail.open=open.has(detail.id);
}
