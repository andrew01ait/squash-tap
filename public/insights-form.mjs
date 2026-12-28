import {chartRow,disclosure,preview} from './insight-cards.mjs?v=1';
import {contextHelp} from './context-help.mjs?v=1';
import {t,language} from './locale.mjs';
import {durationText,modeText,momentText,sportText,tx} from './transfer-copy.mjs?v=16';
import {newest,matchDuration} from './transfer-state.mjs?v=10';
import {rowWinner,statistics} from './interchange.mjs?v=0.16.0';
import {finalScore,rowMode,rowRules,rowSport,scorePairs} from './sports.mjs?v=0.16.3';

const copy={
  form:['Win rate trend','Siegquote im Vergleich','Évolution des victoires','Evolución de victorias'],
  shortForm:['Form','Formkurve','Forme','Forma'],
  shortClose:['Close games','Knappe Spiele','Jeux serrés','Juegos ajustados'],
  shortEvents:['Events','Veranstaltungen','Événements','Eventos'],
  shownMatches:['{0} matches','{0} Partien','{0} matchs','{0} partidos'],
  compared:['{0}% now · {1}% before','{0}% zuletzt · {1}% davor','{0}% récents · {1}% avant','{0}% recientes · {1}% antes'],
  oneMatch:['1 match','1 Partie','1 match','1 partido'],
  needMore:['Compare once 20 matches are available','Vergleich ab 20 Partien','Comparaison à partir de 20 matchs','Comparación desde 20 partidos'],
  cohort:['Sport and mode','Sport und Modus','Sport et mode','Deporte y modalidad'],
  latest:['Latest 10 matches','Letzte 10 Partien','10 derniers matchs','Últimos 10 partidos'],
  preceding:['Previous 10 matches','Vorherige 10 Partien','10 matchs précédents','10 partidos anteriores'],
  sample:['{0} of 10 matches','{0} von 10 Partien','{0} matchs sur 10','{0} de 10 partidos'],
  small:['The comparison is complete once both groups contain 10 matches.','Der Vergleich ist vollständig, sobald beide Gruppen 10 Partien enthalten.','La comparaison est complète lorsque chaque groupe contient 10 matchs.','La comparación está completa cuando ambos grupos contienen 10 partidos.'],
  delta:['Win rate change: {0} percentage points','Veränderung der Siegquote: {0} Prozentpunkte','Écart du taux de victoire : {0} points','Cambio de la tasa de victorias: {0} puntos porcentuales'],
  median:['Median match duration','Mittlere Partiedauer (Median)','Durée médiane des matchs','Duración mediana de los partidos'],
  timed:['{0} of {1} usable times','{0} von {1} nutzbaren Zeiten','{0} durées exploitables sur {1}','{0} de {1} duraciones utilizables'],
  coverage:['Only matches in this Phone Link are included.','Nur Partien aus diesem Phone Link werden berücksichtigt.','Seuls les matchs de ce lien sont inclus.','Solo se incluyen los partidos de este enlace.'],
  empty:['No completed matches in this selection.','Keine abgeschlossenen Partien in dieser Auswahl.','Aucun match terminé dans cette sélection.','No hay partidos terminados en esta selección.'],
  events:['Compare events','Veranstaltungen vergleichen','Comparer les événements','Comparar eventos'],
  eventCoverage:['This comparison uses all matches in the selected sport and mode. Labels with fewer than five matches have a small sample.','Dieser Vergleich nutzt alle Partien im ausgewählten Sport und Modus. Bei weniger als fünf Partien ist die Stichprobe klein.','Cette comparaison utilise tous les matchs du sport et du mode sélectionnés. Moins de cinq matchs constituent un petit échantillon.','La comparación usa todos los partidos del deporte y la modalidad seleccionados. Menos de cinco partidos forman una muestra pequeña.'],
  allEvents:['Shown across events, ignoring the event filter above.','Die Veranstaltungsauswahl oben gilt nicht für diesen Vergleich.','Cette comparaison ne tient pas compte du filtre d’événement.','Esta comparación no aplica el filtro de evento de arriba.'],
  smallSample:['Small sample','Kleine Stichprobe','Petit échantillon','Muestra pequeña'],
  closing:['Close squash games','Knappe Squash-Spiele','Jeux serrés au squash','Juegos ajustados de squash'],
  twoPoint:['{0} of {1} completed games were decided by two points.','{0} von {1} abgeschlossenen Spielen wurden mit zwei Punkten Unterschied entschieden.','{0} jeux terminés sur {1} se sont joués à deux points.','{0} de {1} juegos terminados se decidieron por dos puntos.'],
  extended:['12–10 or longer','12:10 oder länger','12–10 ou plus','12–10 o más'],
  completed:['No completed game scores in this selection.','Keine abgeschlossenen Spielstände in dieser Auswahl.','Aucun score de jeu terminé dans cette sélection.','No hay marcadores de juegos terminados en esta selección.'],
  allCompletedGames:['All completed games','Alle abgeschlossenen Spiele','Tous les jeux terminés','Todos los juegos terminados'],
  closeGames:['Close games only','Nur knappe Spiele','Jeux serrés seulement','Solo juegos ajustados'],
  noClose:['No close games in this selection.','Keine knappen Spiele in dieser Auswahl.','Aucun jeu serré dans cette sélection.','No hay juegos ajustados en esta selección.'],
  closeWon:['{0}% of close games won','{0} % der knappen Spiele gewonnen','{0} % des jeux serrés gagnés','{0} % de juegos ajustados ganados'],
  breakdown:['Matches with close games','Partien mit knappen Spielen','Matchs avec des jeux serrés','Partidos con juegos ajustados'],
  resultFilter:['Close game result','Ergebnis des knappen Spiels','Résultat du jeu serré','Resultado del juego ajustado'],
  allGames:['All close games','Alle knappen Spiele','Tous les jeux serrés','Todos los juegos ajustados'],
  wonGames:['Won games','Gewonnene Spiele','Jeux gagnés','Juegos ganados'],
  lostGames:['Lost games','Verlorene Spiele','Jeux perdus','Juegos perdidos'],
  gameWin:['Won','Gewonnen','Gagné','Ganado'],
  gameLoss:['Lost','Verloren','Perdu','Perdido'],
  noneFiltered:['No games for this result.','Keine Spiele mit diesem Ergebnis.','Aucun jeu pour ce résultat.','No hay juegos con este resultado.'],
  showingMatches:['Showing {0} of {1} matching matches','{0} von {1} passenden Partien angezeigt','{0} matchs correspondants sur {1}','{0} de {1} partidos coincidentes'],
  opponent:['Opponent','Gegner','Adversaire','Rival'],
  bo5:['Games played in best-of-five squash','Satzanzahl bei Squash (Best of 5)','Jeux disputés au squash (meilleur des cinq)','Juegos disputados en squash (al mejor de cinco)'],
  shortBo5:['Match length','Partielänge','Longueur des matchs','Duración en juegos'],
  completedBo5:['Completed best-of-five matches: {0}','Abgeschlossene Best-of-5-Partien: {0}','Matchs au meilleur des cinq jeux terminés : {0}','Partidos al mejor de cinco completados: {0}'],
  bo5Summary:['3 games: {0} · 4 games: {1} · 5 games: {2}','3 Spiele: {0} · 4 Spiele: {1} · 5 Spiele: {2}','3 jeux : {0} · 4 jeux : {1} · 5 jeux : {2}','3 juegos: {0} · 4 juegos: {1} · 5 juegos: {2}'],
  bo5Games:['{0} games','{0} Spiele','{0} jeux','{0} juegos'],
  bo5Share:['{0} of {1} completed matches','{0} von {1} abgeschlossenen Partien','{0} matchs terminés sur {1}','{0} de {1} partidos completados'],
  bo5Explain:['Percentages use only completed best-of-five squash matches with verifiable game scores. Best-of-three matches are not included.','Die Prozentwerte beziehen sich nur auf abgeschlossene Best-of-5-Partien mit nachvollziehbaren Spielständen. Best-of-3-Partien zählen nicht mit.','Les pourcentages utilisent seulement les matchs au meilleur des cinq jeux terminés dont les scores sont vérifiables. Les matchs au meilleur des trois sont exclus.','Los porcentajes solo usan partidos al mejor de cinco completados con marcadores verificables. Los partidos al mejor de tres no se incluyen.'],
  bo5Retired:['Retirements excluded: {0}','Aufgaben nicht mitgezählt: {0}','Abandons exclus : {0}','Abandonos excluidos: {0}'],
  bo5Unknown:['Unknown format or incomplete scores excluded: {0}','Unbekanntes Format oder unvollständige Spielstände nicht mitgezählt: {0}','Format inconnu ou scores incomplets exclus : {0}','Formato desconocido o marcadores incompletos excluidos: {0}'],
  bo5Heading:['Match length distribution','Verteilung nach Satzanzahl','Répartition par nombre de manches','Distribución por duración'],
  bo5Distribution:['Share of matches by length, not win rate.','Anteil nach Satzanzahl, nicht die Siegquote.','Répartition par nombre de jeux, pas le taux de victoire.','Proporción por número de juegos, no tasa de victorias.'],
  more:['Show more matches','Weitere Partien anzeigen','Afficher plus de matchs','Mostrar más partidos'],
};
const msg=(key,...values)=>t(...copy[key],...values);
const el=(tag,content,cls)=>{
  const element=document.createElement(tag);
  if(content!==undefined)element.textContent=content;
  if(cls)element.className=cls;
  return element;
};
const modeKey=(sport,mode)=>sport+':'+mode;
const selectedScopes=new WeakMap();

export function formScopes(rows,sport='all',mode='all') {
  const groups=new Map();
  for(const row of newest(rows)){
    const rowS=rowSport(row),rowM=rowMode(row);
    if((sport==='all'||sport===rowS)&&(mode==='all'||mode===rowM)){
      const key=modeKey(rowS,rowM);
      if(!groups.has(key))groups.set(key,{key,sport:rowS,mode:rowM,rows:[]});
      groups.get(key).rows.push(row);
    }
  }
  return [...groups.values()];
}

export function formPeriod(rows) {
  const durations=[];
  for(const row of rows){
    const duration=matchDuration(row);
    if(duration&&!duration.outlier)durations.push(duration.milliseconds);
  }
  durations.sort((a,b)=>a-b);
  const mid=Math.floor(durations.length/2);
  const median=durations.length?(durations.length%2?durations[mid]:(durations[mid-1]+durations[mid])/2):null;
  return {...statistics(rows),usableTimes:durations.length,medianSeconds:median===null?null:Math.round(median/1000)};
}

export function compareForm(rows) {
  const ordered=newest(rows);
  const latest=formPeriod(ordered.slice(0,10));
  const previous=formPeriod(ordered.slice(10,20));
  return {latest,previous,complete:latest.played===10&&previous.played===10};
}

export function compareEvents(rows,eventFor=()=>'',locale='en') {
  const groups=new Map();
  for(const row of rows){
    const label=eventFor(row)||'';
    if(!groups.has(label))groups.set(label,[]);
    groups.get(label).push(row);
  }
  return [...groups].map(([label,group])=>{
    const played=group.length,wins=group.filter(row=>rowWinner(row)===0).length;
    return {label,played,wins,losses:played-wins,winRate:Math.round(100*wins/played),small:played<5};
  }).sort((a,b)=>a.label&&b.label?b.played-a.played||a.label.localeCompare(b.label,locale):a.label?-1:b.label?1:0);
}

export function closeSquashGames(rows) {
  let total=0,totalWon=0,close=0,extended=0,won=0;
  const matches=[];
  for(const row of newest(rows)){
    if(rowSport(row)!=='squash')continue;
    const rules=rowRules(row);
    const games=scorePairs(row).map(pair=>{
      if(!pair)return {kind:'missing'};
      const [a,b]=pair;
      if(!finalScore(rules,false,a,b))return {kind:'unfinished',a,b};
      total++;
      if(a>b)totalWon++;
      const high=Math.max(a,b),low=Math.min(a,b);
      if(high-low===2){
        if(a>b)won++;
        if(high===rules.target){close++;return {kind:'close',a,b};}
        extended++;return {kind:'extended',a,b};
      }
      return {kind:'ordinary',a,b};
    });
    const tight=games.filter(game=>game.kind==='close'||game.kind==='extended');
    if(tight.length)matches.push({row,games:tight});
  }
  return {total,totalWon,totalLost:total-totalWon,close,extended,twoPoint:close+extended,won,lost:close+extended-won,matches};
}

function periodCard(period,heading,kind){
  const time=period.medianSeconds===null?'—':durationText(period.medianSeconds);
  const card=chartRow(heading,period.winRate,period.played?tx('{0} won · {1} lost',period.won,period.lost):msg('empty'),kind);
  if(period.played){
    card.append(el('div',msg('median')+': '+time,'stats-time'));
    if(period.usableTimes<period.played)card.append(el('small',msg('timed',period.usableTimes,period.played),'stats-subline'));
  }
  return card;
}

function eventPanel(rows,eventFor,activeEvent){
  const {card,summary,content}=disclosure('stats-events',msg('events'),msg('shortEvents'));
  const events=compareEvents(rows,eventFor,language());
  const top=events.find(event=>event.label);
  preview(summary,top?top.label+' · '+top.winRate+'%':events.length?tx('No event'):msg('empty'),top?.winRate);
  if(activeEvent!==null&&activeEvent!==undefined) content.append(el('p',msg('allEvents'),'stats-subline'));
  for(const event of events){
    const sample=tx('{0} won · {1} lost',event.wins,event.losses);
    content.append(chartRow(event.label||tx('No event'),event.winRate,sample+(event.small?' · '+msg('smallSample'):'')));
  }
  if(!events.length)content.append(el('p',msg('empty'),'stats-subline'));
  return card;
}

export function bestOfFiveSquash(rows){
  const counts={3:0,4:0,5:0}, winsByLength={3:0,4:0,5:0};
  let retired=0,unknown=0,completed=0;
  for(const row of rows){
    if(rowSport(row)!=='squash'||Number(row[6])===3)continue;
    if(Number(row[6])!==5){unknown++;continue;}
    if(row[23]){retired++;continue;}
    const rules=rowRules(row), pairs=scorePairs(row);
    let won=0,lost=0,ended=false,invalid=false;
    for(const pair of pairs){
      if(!pair){ended=true;continue;}
      const [a,b]=pair;
      if(ended||Math.max(won,lost)===3||!Number.isInteger(a)||!Number.isInteger(b)||!finalScore(rules,false,a,b)){
        invalid=true;break;
      }
      if(a>b)won++;else lost++;
    }
    if(invalid||Math.max(won,lost)!==3||won!==Number(row[11])||lost!==Number(row[12])){
      unknown++;continue;
    }
    counts[won+lost]++;if(won>lost)winsByLength[won+lost]++;completed++;
  }
  return {counts,winsByLength,retired,unknown,completed};
}

function bo5Panel(rows){
  const {card,summary,content}=disclosure('stats-bo5',msg('bo5'),msg('shortBo5'));
  const {counts,winsByLength,retired,unknown,completed}=bestOfFiveSquash(rows);
  preview(summary,completed?msg('bo5Summary',counts[3],counts[4],counts[5]):msg('completedBo5',0));
  const notes=[msg('bo5Distribution'),msg('bo5Explain')];
  if(retired)notes.push(msg('bo5Retired',retired));
  if(unknown)notes.push(msg('bo5Unknown',unknown));
  content.append(contextHelp(el('h4',msg('bo5Heading')),t('What counts?','Was zählt mit?','Quels matchs sont inclus ?','¿Qué partidos cuentan?'),notes));
  for(const k of [3,4,5]){
    const row=chartRow(msg('bo5Games',k),completed?100*counts[k]/completed:null,msg('bo5Share',counts[k],completed));
    row.classList.add('phone-bo5-row');
    const bar=el('div',undefined,'phone-bo5-track');
    bar.setAttribute('aria-hidden','true');
    const won=el('span',undefined,'phone-bo5-won'),lost=el('span',undefined,'phone-bo5-lost');
    if(completed){won.style.width=100*winsByLength[k]/completed+'%';lost.style.width=100*(counts[k]-winsByLength[k])/completed+'%';}
    bar.append(won,lost);
    const outcome=el('small',tx('{0} won · {1} lost',winsByLength[k],counts[k]-winsByLength[k]),'stats-subline');
    row.append(bar,outcome);content.append(row);
  }
  return card;
}

function gameTile(game){
  const cell=el('li',undefined,'stats-game-tile insight-game-cell');
  const won=game.a>game.b;
  cell.dataset.kind=game.kind;
  cell.dataset.outcome=won?'won':'lost';
  cell.append(el('strong',game.a+'–'+game.b),el('span',msg(won?'gameWin':'gameLoss'),'stats-game-status'));
  if(game.kind==='extended')cell.setAttribute('title',msg('extended'));
  return cell;
}

function closePanel(rows,onMatch,catalog){
  const {card,summary,content}=disclosure('stats-close',msg('closing'),msg('shortClose'));
  const result=closeSquashGames(rows);
  if(!result.total){
    preview(summary,msg('completed'));
    content.append(el('p',msg('completed'),'stats-subline'));return card;
  }
  const share=result.twoPoint?100*result.won/result.twoPoint:null;
  preview(summary,share===null?msg('noClose'):msg('closeWon',Math.round(share)),share);
  const comparison=el('div',undefined,'stats-comparison-bars');
  comparison.append(chartRow(msg('allCompletedGames'),100*result.totalWon/result.total,tx('{0} won · {1} lost',result.totalWon,result.totalLost)),
    chartRow(msg('closeGames'),share,share===null?msg('noClose'):tx('{0} won · {1} lost',result.won,result.lost),'previous'));
  content.append(comparison,el('p',msg('twoPoint',result.twoPoint,result.total),'stats-subline'));
  if(!result.twoPoint)return card;
  const details=el('details',undefined,'insight-disclosure');
  details.append(el('summary',msg('breakdown')));
  const label=el('label',msg('resultFilter'),'insight-cohort'), filter=el('select');
  for(const [key,name] of [['all','allGames'],['won','wonGames'],['lost','lostGames']]){
    const option=el('option',msg(name));option.value=key;filter.append(option);
  }
  filter.value='all';label.append(filter);details.append(label);
  const scope=el('p',undefined,'stats-subline'),list=el('ul',undefined,'stats-game-matches');
  details.append(scope,list);
  const more=el('button',msg('more'),'secondary');
  more.type='button';
  let shown=0, matches=[];
  const showBatch=()=>{
    for(const {row,games} of matches.slice(shown,shown+12)){
      const match=el('li',undefined,'stats-game-match');
      const date=momentText(row,7,false),label=(catalog?.get(row[4])?.name||row[5]||msg('opponent'))+' · '+date;
      if(onMatch){
        const button=el('button',label,'quiet stats-game-heading');button.type='button';
        button.addEventListener('click',()=>onMatch(row[1]));match.append(button);
      }else match.append(el('strong',label,'stats-game-heading'));
      const tiles=el('ul',undefined,'stats-game-tiles');
      games.forEach(game=>tiles.append(gameTile(game)));
      match.append(tiles);list.append(match);
    }
    shown=Math.min(shown+12,matches.length);
    scope.textContent=matches.length?msg('showingMatches',shown,matches.length):msg('noneFiltered');
    more.hidden=shown>=matches.length;
  };
  const reset=()=>{
    shown=0;list.replaceChildren();
    matches=result.matches.map(({row,games})=>({row,games:games.filter(game=>
      filter.value==='all'||(filter.value==='won')===(game.a>game.b))})).filter(match=>match.games.length);
    showBatch();
  };
  more.addEventListener('click',showBatch);
  filter.addEventListener('change',reset);
  details.addEventListener('toggle',()=>{if(details.open&&!matches.length&&!shown)reset();});
  more.hidden=true;details.append(more);content.append(details);return card;
}

export function renderFormInsights(container,{rows,sport='all',mode='all',eventFor,eventRows=rows,activeEvent=null,onMatch,catalog,partial=false,selection,onCardsChanged}){
  const groups=formScopes(eventRows,sport,mode);
  function show(scope){
    const open=new Set([...container.querySelectorAll('details[open]')].map(node=>node.id).filter(Boolean));
    const {card,summary,content}=disclosure('stats-form',msg('form'),msg('shortForm'));
    const selected=scope?rows.filter(row=>rowSport(row)===scope.sport&&rowMode(row)===scope.mode):[];
    const period=compareForm(selected);
    if(!selected.length)preview(summary,msg('empty'));
    else if(period.complete){
      const delta=period.latest.winRate-period.previous.winRate;
      preview(summary,msg('compared',period.latest.winRate,period.previous.winRate),period.latest.winRate,period.previous.winRate);
      content.append(el('p',msg('delta',(delta>0?'+':'')+delta),'stats-subline'));
    }else preview(summary,period.latest.winRate+'% · '+(period.latest.played===1?msg('oneMatch'):msg('shownMatches',period.latest.played)),period.latest.winRate);
    if(groups.length>1){
      const label=el('label',msg('cohort'),'insight-cohort'), select=el('select');
      for(const group of groups){
        const option=el('option',sportText(group.sport)+' · '+modeText(group.mode));option.value=group.key;select.append(option);
      }
      select.value=scope.key;
      select.addEventListener('change',()=>{
        if(selection)selection.cohort=select.value;
        selectedScopes.set(container,select.value);
        show(groups.find(group=>group.key===select.value)||groups[0]);
        container.querySelector('select')?.focus({preventScroll:true});
      });
      label.append(select);content.append(label);
    }else if(scope)content.append(el('p',sportText(scope.sport)+' · '+modeText(scope.mode),'stats-subline'));
    if(selected.length){
      content.append(periodCard(period.latest,msg('latest'),'positive'),periodCard(period.previous,msg('preceding'),'previous'));
      if(!period.complete)content.append(el('p',msg('needMore'),'stats-subline'));
    }else content.append(el('p',msg('empty'),'stats-subline'));
    if(partial)content.append(el('p',msg('coverage'),'stats-subline'));
    const events=eventPanel(scope?.rows||[],eventFor,activeEvent);
    if(scope)events.querySelector('.stats-disclosure-body').prepend(el('p',sportText(scope.sport)+' · '+modeText(scope.mode),'stats-subline'));
    container.replaceChildren(card,events);
    const squash=scope?.sport==='squash'?scope:groups.find(g=>g.sport==='squash');
    if(squash||sport==='squash'){
      const scopedRows=rows.filter(row=>rowSport(row)==='squash'&&(!squash||rowMode(row)===squash.mode));
      const close=closePanel(scopedRows,onMatch,catalog), bo5=bo5Panel(scopedRows);
      if(squash)for(const card of [close,bo5])card.querySelector('.stats-disclosure-body').prepend(el('p',sportText(squash.sport)+' · '+modeText(squash.mode),'stats-subline'));
      container.append(close,bo5);
    }
    for(const detail of container.querySelectorAll('.stats-disclosure'))detail.open=open.has(detail.id);
    onCardsChanged?.();
  }
  show(groups.find(group=>group.key===(selection?.cohort||selectedScopes.get(container)))||groups[0]);
}
