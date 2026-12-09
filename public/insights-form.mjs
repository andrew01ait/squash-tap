import {t,language} from './locale.mjs';
import {durationText,modeText,momentText,sportText,tx} from './transfer-copy.mjs?v=16';
import {newest,matchDuration} from './transfer-state.mjs?v=10';
import {rowWinner,statistics} from './interchange.mjs?v=0.16.0';
import {finalScore,rowMode,rowRules,rowSport,scorePairs} from './sports.mjs?v=0.16.3';

const copy={
  form:['Form','Formkurve','Forme','Forma'],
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
  heatmapLimit:['Showing the latest {0} of {1} matches with recorded game scores. The totals above cover the entire selection.','Die Heatmap zeigt die letzten {0} von {1} Partien mit erfassten Spielständen. Die Gesamtzahlen oben gelten für die gesamte Auswahl.','La carte montre les {0} derniers matchs sur {1} avec des scores. Les totaux couvrent toute la sélection.','El mapa muestra los últimos {0} de {1} partidos con marcadores. Los totales cubren toda la selección.'],
  smallSample:['Small sample','Kleine Stichprobe','Petit échantillon','Muestra pequeña'],
  closing:['Close squash games','Knappe Squash-Spiele','Jeux serrés au squash','Juegos ajustados de squash'],
  twoPoint:['{0} of {1} completed games were decided by two points.','{0} von {1} abgeschlossenen Spielen wurden mit zwei Punkten Unterschied entschieden.','{0} jeux terminés sur {1} se sont joués à deux points.','{0} de {1} juegos terminados se decidieron por dos puntos.'],
  normalClose:['11–9 at regulation','11:9 ohne Verlängerung','11–9 sans prolongation','11–9 sin prórroga'],
  extended:['12–10 or longer','12:10 oder länger','12–10 ou plus','12–10 o más'],
  completed:['No completed game scores in this selection.','Keine abgeschlossenen Spielstände in dieser Auswahl.','Aucun score de jeu terminé dans cette sélection.','No hay marcadores de juegos terminados en esta selección.'],
  breakdown:['Show game-by-game heatmap','Heatmap nach einzelnen Spielen anzeigen','Voir la carte par jeu','Ver el mapa por juego'],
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

function periodCard(period,heading){
  const card=el('div',undefined,'insight-metric');
  const rate=period.winRate===null?'—':period.winRate+'%';
  card.append(el('h4',heading),el('strong',rate),
    el('p',tx('{0} won · {1} lost',period.won,period.lost),'insight-note'),
    el('p',msg('sample',period.played),'insight-note'));
  const time=period.medianSeconds===null?'—':durationText(period.medianSeconds);
  card.append(el('p',msg('median')+': '+time),el('p',msg('timed',period.usableTimes,period.played),'insight-note'));
  return card;
}

function headingRow(table,labels){
  const head=table.createTHead().insertRow();
  for(const label of labels){const cell=el('th',label);cell.scope='col';head.append(cell);}
}

function eventPanel(rows,eventFor,activeEvent){
  const panel=el('details',undefined,'insight-disclosure');
  panel.append(el('summary',msg('events')),el('p',msg('eventCoverage'),'insight-note'));
  if(activeEvent!==null&&activeEvent!==undefined) panel.append(el('p',msg('allEvents'),'insight-note'));
  const table=el('table',undefined,'insight-table insight-events');
  headingRow(table,[tx('Event'),tx('Matches'),tx('Win rate')]);
  const body=table.createTBody();
  for(const event of compareEvents(rows,eventFor,language())){
    const line=body.insertRow(),title=el('th',event.label||tx('No event'));title.scope='row';
    if(event.small)title.append(el('small',msg('smallSample'),'insight-note insight-sample'));
    const record=tx('{0} won · {1} lost',event.wins,event.losses);
    line.append(title,el('td',String(event.played)),el('td',event.winRate+'%'));
    line.lastElementChild.title=record;
  }
  panel.append(table);return panel;
}

function gameCell(game){
  const cell=el('td',undefined,'insight-game-cell');
  cell.dataset.kind=game.kind;
  if(game.kind==='missing'){cell.textContent='—';return cell;}
  const marks={close:msg('closeMark'),extended:msg('extendedMark'),unfinished:'…'};
  if(marks[game.kind])cell.append(el('b',marks[game.kind],'insight-game-mark'));
  cell.append(el('span',game.a+'–'+game.b));
  return cell;
}

function closePanel(rows,onMatch){
  const panel=el('div',undefined,'insight-card');
  panel.append(el('h4',msg('closing')));
  const result=closeSquashGames(rows);
  if(!result.total){
    panel.append(el('p',msg('completed'),'insight-note'));return panel;
  }
  panel.append(el('p',msg('twoPoint',result.twoPoint,result.total)));
  const split=el('div',undefined,'insight-grid');
  for(const [key,value] of [['normalClose',result.close],['extended',result.extended]]){
    const metric=el('div',undefined,'insight-metric');
    metric.append(el('strong',String(value)),el('p',msg(key)));split.append(metric);
  }
  panel.append(split);
  const details=el('details',undefined,'insight-disclosure');
  details.append(el('summary',msg('breakdown')),el('p',msg('legend'),'insight-note'));
  const scroll=el('div',undefined,'insight-heatmap-scroll');
  const table=el('table',undefined,'insight-table insight-heatmap');
  const recent=result.matches.slice(0,120);
  if(result.matches.length>recent.length) details.append(el('p',msg('heatmapLimit',recent.length,result.matches.length),'insight-note'));
  const columns=recent.reduce((max,{games})=>games.reduce((last,g,i)=>g.kind==='missing'?last:Math.max(last,i+1),max),1);
  headingRow(table,[tx('Match'),...Array.from({length:columns},(_,index)=>tx('Game {0}',index+1))]);
  const body=table.createTBody();
  scroll.append(table);details.append(scroll);
  const more=el('button',msg('more'),'secondary');
  more.type='button';
  let shown=0;
  const showBatch=()=>{
    for(const {row,games} of recent.slice(shown,shown+12)){
      const line=body.insertRow(),head=el('th');head.scope='row';
      const date=momentText(row,7,false),label=date+' · '+tx('Match {0}',row[3]);
      if(onMatch){
        const link=el('button',label,'quiet');link.type='button';
        link.addEventListener('click',()=>onMatch(row[1]));head.append(link);
      }else head.textContent=label;
      line.append(head,...games.slice(0,columns).map(gameCell));
    }
    shown+=12;
    more.hidden=shown>=recent.length;
  };
  more.addEventListener('click',showBatch);
  details.addEventListener('toggle',()=>{if(details.open&&!shown)showBatch();});
  more.hidden=true;details.append(more);panel.append(details);return panel;
}

export function renderFormInsights(container,{rows,sport='all',mode='all',eventFor,eventRows=rows,activeEvent=null,onMatch,partial=false,selection}){
  const card=el('section',undefined,'insight-card');
  card.append(el('h3',msg('form')));
  container.replaceChildren(card);
  const groups=formScopes(eventRows,sport,mode);
  if(!groups.length){
    card.append(el('p',msg('empty'),'insight-note'));return;
  }
  if(partial)card.append(el('p',msg('coverage'),'insight-note'));
  const body=el('div');
  const show=scope=>{
    const selected=rows.filter(row=>rowSport(row)===scope.sport&&rowMode(row)===scope.mode);
    const period=compareForm(selected),grid=el('div',undefined,'insight-grid');
    grid.append(periodCard(period.latest,msg('latest')),periodCard(period.previous,msg('preceding')));
    body.replaceChildren(selected.length?grid:el('p',msg('empty'),'insight-note'));
    if(period.complete){
      const delta=period.latest.winRate-period.previous.winRate;
      body.append(el('p',msg('delta',(delta>0?'+':'')+delta),'insight-note'));
    }else if(selected.length) body.append(el('p',msg('small'),'insight-note'));
    body.append(eventPanel(scope.rows,eventFor,activeEvent));
    if(scope.sport==='squash'&&selected.length)body.append(closePanel(selected,onMatch));
  };
  if(groups.length>1){
    const label=el('label',msg('cohort'),'insight-cohort');
    const select=el('select');
    for(const group of groups){
      const option=el('option',sportText(group.sport)+' · '+modeText(group.mode));option.value=group.key;select.append(option);
    }
    select.value=groups.find(group=>group.key===(selection?.cohort||selectedScopes.get(container)))?.key||groups[0].key;
    select.addEventListener('change',()=>{
      if(selection)selection.cohort=select.value;
      selectedScopes.set(container,select.value);
      show(groups.find(group=>group.key===select.value)||groups[0]);
    });
    label.append(select);card.append(label);
    show(groups.find(group=>group.key===select.value)||groups[0]);
  }else{
    card.append(el('p',sportText(groups[0].sport)+' · '+modeText(groups[0].mode),'insight-note'));
    show(groups[0]);
  }
  card.append(body);
}
