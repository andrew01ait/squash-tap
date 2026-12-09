import {chartRow,disclosure,preview} from './insight-cards.mjs?v=1';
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
  pointsCoverage:['{0} of {1} games','{0} von {1} Spielen','{0} jeux sur {1}','{0} de {1} juegos'],
  shownMatches:['{0} matches','{0} Partien','{0} matchs','{0} partidos'],
  compared:['{0}% now · {1}% before','{0}% zuletzt · {1}% davor','{0}% récents · {1}% avant','{0}% recientes · {1}% antes'],
  oneMatch:['1 match','1 Partie','1 match','1 partido'],
  needMore:['Compare once 20 matches are available','Vergleich ab 20 Partien','Comparaison à partir de 20 matchs','Comparación desde 20 partidos'],
  closeChip:['Close','Knapp','Serré','Ajustado'],
  extendedChip:['Extended','Verlängert','Prolongé','Prórroga'],
  unfinished:['Unfinished','Nicht beendet','Inachevé','Sin terminar'],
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
  heatmapLimit:['Showing the latest {0} of {1} matches with recorded game scores. The totals above cover the entire selection.','Die Aufschlüsselung zeigt die letzten {0} von {1} Partien mit erfassten Spielständen. Die Gesamtzahlen oben gelten für die gesamte Auswahl.','La carte montre les {0} derniers matchs sur {1} avec des scores. Les totaux couvrent toute la sélection.','El mapa muestra los últimos {0} de {1} partidos con marcadores. Los totales cubren toda la selección.'],
  smallSample:['Small sample','Kleine Stichprobe','Petit échantillon','Muestra pequeña'],
  closing:['Close squash games','Knappe Squash-Spiele','Jeux serrés au squash','Juegos ajustados de squash'],
  twoPoint:['{0} of {1} completed games were decided by two points.','{0} von {1} abgeschlossenen Spielen wurden mit zwei Punkten Unterschied entschieden.','{0} jeux terminés sur {1} se sont joués à deux points.','{0} de {1} juegos terminados se decidieron por dos puntos.'],
  normalClose:['11–9 at regulation','11:9 ohne Verlängerung','11–9 sans prolongation','11–9 sin prórroga'],
  extended:['12–10 or longer','12:10 oder länger','12–10 ou plus','12–10 o más'],
  completed:['No completed game scores in this selection.','Keine abgeschlossenen Spielstände in dieser Auswahl.','Aucun score de jeu terminé dans cette sélection.','No hay marcadores de juegos terminados en esta selección.'],
  breakdown:['Game-by-game scores','Einzelne Spielstände','Scores par jeu','Marcadores por juego'],
  legend:['C = 11–9 close · E = 12–10 or longer · … = unfinished · — = not played','K = 11:9 knapp · V = 12:10 oder länger · … = nicht beendet · — = nicht gespielt','S = 11–9 serré · P = 12–10 ou plus · … = inachevé · — = non joué','A = 11–9 ajustado · P = 12–10 o más · … = sin terminar · — = sin jugar'],
  closeMark:['C','K','S','A'],extendedMark:['E','V','P','P'],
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
  let total=0,close=0,extended=0;
  const matches=[];
  for(const row of newest(rows)){
    if(rowSport(row)!=='squash')continue;
    const rules=rowRules(row);
    const games=scorePairs(row).map(pair=>{
      if(!pair)return {kind:'missing'};
      const [a,b]=pair;
      if(!finalScore(rules,false,a,b))return {kind:'unfinished',a,b};
      total++;
      const high=Math.max(a,b),low=Math.min(a,b);
      if(high-low===2){
        if(high===rules.target){close++;return {kind:'close',a,b};}
        extended++;return {kind:'extended',a,b};
      }
      return {kind:'ordinary',a,b};
    });
    if(games.some(game=>game.kind!=='missing'))matches.push({row,games});
  }
  return {total,close,extended,twoPoint:close+extended,matches};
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

function gameTile(game,index){
  const cell=el('li',undefined,'stats-game-tile insight-game-cell');
  cell.dataset.kind=game.kind;
  cell.append(el('small',tx('Game {0}',index+1)),el('strong',game.a+'–'+game.b));
  const status=game.kind==='close'?msg('closeChip'):game.kind==='extended'?msg('extendedChip'):game.kind==='unfinished'?msg('unfinished'):'';
  if(status)cell.append(el('span',status,'stats-game-status'));
  return cell;
}

function closePanel(rows,onMatch){
  const {card,summary,content}=disclosure('stats-close',msg('closing'),msg('shortClose'));
  const result=closeSquashGames(rows);
  if(!result.total){
    preview(summary,msg('completed'));
    content.append(el('p',msg('completed'),'stats-subline'));return card;
  }
  const share=100*result.twoPoint/result.total;
  preview(summary,Math.round(share)+'% · '+msg('pointsCoverage',result.twoPoint,result.total),share);
  content.append(chartRow(msg('normalClose'),100*result.close/result.total,msg('pointsCoverage',result.close,result.total)),
    chartRow(msg('extended'),100*result.extended/result.total,msg('pointsCoverage',result.extended,result.total),'previous'));
  const details=el('details',undefined,'insight-disclosure');
  details.append(el('summary',msg('breakdown')));
  const recent=result.matches.slice(0,120), list=el('ul',undefined,'stats-game-matches');
  if(result.matches.length>recent.length) details.append(el('p',msg('heatmapLimit',recent.length,result.matches.length),'stats-subline'));
  details.append(list);
  const more=el('button',msg('more'),'secondary');
  more.type='button';
  let shown=0;
  const showBatch=()=>{
    for(const {row,games} of recent.slice(shown,shown+12)){
      const match=el('li',undefined,'stats-game-match');
      const date=momentText(row,7,false),label=date+' · '+tx('Match {0}',row[3]);
      if(onMatch){
        const button=el('button',label,'quiet stats-game-heading');button.type='button';
        button.addEventListener('click',()=>onMatch(row[1]));match.append(button);
      }else match.append(el('strong',label,'stats-game-heading'));
      const tiles=el('ol',undefined,'stats-game-tiles');
      games.forEach((game,index)=>{if(game.kind!=='missing')tiles.append(gameTile(game,index));});
      match.append(tiles);list.append(match);
    }
    shown+=12;
    more.hidden=shown>=recent.length;
  };
  more.addEventListener('click',showBatch);
  details.addEventListener('toggle',()=>{if(details.open&&!shown)showBatch();});
  more.hidden=true;details.append(more);content.append(details);return card;
}

export function renderFormInsights(container,{rows,sport='all',mode='all',eventFor,eventRows=rows,activeEvent=null,onMatch,partial=false,selection,onCardsChanged}){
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
      const close=closePanel(rows.filter(row=>rowSport(row)==='squash'&&(!squash||rowMode(row)===squash.mode)),onMatch);
      if(squash)close.querySelector('.stats-disclosure-body').prepend(el('p',sportText(squash.sport)+' · '+modeText(squash.mode),'stats-subline'));
      container.append(close);
    }
    for(const detail of container.querySelectorAll('.stats-disclosure'))detail.open=open.has(detail.id);
    onCardsChanged?.();
  }
  show(groups.find(group=>group.key===(selection?.cohort||selectedScopes.get(container)))||groups[0]);
}
