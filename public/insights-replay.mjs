import {mountReplayVitals} from './replay-vitals.mjs?v=1';
import {details, rowRules, scorePairs} from './sports.mjs';
import {traceRecordedGame} from './referee-scoring.mjs?v=insights1';
import {t} from './locale.mjs';

const record=value=>value!==null&&typeof value==='object'&&!Array.isArray(value);
const matchId=id=>typeof id==='string'&&/^[a-zA-Z0-9-]{1,80}$/.test(id);

// Treat replay data as optional and independent of the essential journal CSV.
export function replaysFromSnapshot(value,matches){
  const out=new Map();
  if(!record(value)||value.schema!==1||!record(value.matches)||!Array.isArray(matches))return out;
  let budget=64*1024, examined=0;
  for(const row of matches){
    const id=row?.[1];
    if(!matchId(id)||!Object.hasOwn(value.matches,id)||out.has(id))continue;
    if(++examined>128||budget<=0)break;
    const games=value.matches[id];
    if(!Array.isArray(games)||games.length>7)continue;
    try{
      const scores=scorePairs(row).filter(Boolean), format=rowRules(row), saved=details(row);
      if(games.length!==scores.length)continue;
      const verified=Array.from(games,(item,i)=>{
        if(!record(item)||typeof item.rallies!=='string'||item.rallies.length>10000||item.rallies.length>budget)return null;
        budget-=item.rallies.length;
        const {rallies,first,other}=item, tie=format.finalTie&&i===Number(row[6])-1;
        const trace=traceRecordedGame(format,tie,rallies,first,other);
        if(!trace||scores[i].some((n,j)=>trace.score[j]!==n))return null;
        const expected=[...trace.totals,...trace.tiePoints,...trace.unfinished];
        if(row[0]==='3'&&(!saved[i]||saved[i].some((n,j)=>n>=0&&expected[j]!==n)))return null;
        return {rallies,first,other,tie};
      });
      if(verified.some(Boolean))out.set(id,{format,games:verified});
    }catch{ /* Invalid optional records must not hide a match. */ }
  }
  return out;
}

// A tennis set's games and tennis points are different units. For the chart
// count actual points won in the set; the scoreboard still shows games.
export function replayPointGaps(frames){
  let gap=0;
  return frames.map((frame,index)=>{
    if(index&&!frame.noPoint && (frame.side===0||frame.side===1))gap+=frame.side===0?1:-1;
    return gap;
  });
}

const SVG_NS='http://www.w3.org/2000/svg';
const STEP_MS=660, GAME_BREAK_MS=1050;
const CHART={left:34,right:390,top:14,bottom:112,zero:63};

export function renderReplay(container,row,replay,vitals){
  if(!replay?.games.some(Boolean))return;
  const {format,games}=replay;
  const doc=container.ownerDocument;
  const node=(tag,message,cls)=>{
    const el=doc.createElement(tag);
    if(message!==undefined)el.textContent=message;
    if(cls)el.className=cls;
    return el;
  };
  const svgNode=(tag,attrs={})=>{
    const el=doc.createElementNS(SVG_NS,tag);
    setAttrs(el,attrs);return el;
  };
  const setAttrs=(el,attrs)=>Object.entries(attrs).forEach(([k,v])=>el.setAttribute(k,String(v)));
  const names=[
    [t('You','Du','Vous','Tú'),format.doubles?row[33]:null].filter(Boolean).join(' / '),
    [row[5]||t('Opponent','Gegnerseite','Adversaire','Rival'),format.doubles?row[35]:null].filter(Boolean).join(' / '),
  ];
  const panel=node('details',undefined,'insight-card replay-card');
  const summary=node('summary',t('Match replay','Spielverlauf abspielen','Rejouer le match','Repetir el partido'));
  const unit=format.nested?t('Set','Satz','Set','Set'):t('Game','Satz','Manche','Juego');
  const label=node('label',unit+' ','replay-game-picker');
  const select=node('select');
  const sliderLabel=node('label',t('Go to rally','Zum Ballwechsel','Aller à l’échange','Ir al peloteo')+' ','replay-slider');
  const slider=node('input');slider.type='range';slider.min='0';slider.step='1';
  const controls=node('div',undefined,'replay-controls');
  const previous=node('button','‹','secondary replay-step');
  const next=node('button','›','secondary replay-step');
  previous.setAttribute('aria-label',t('Previous rally','Voriger Ballwechsel','Échange précédent','Peloteo anterior'));
  next.setAttribute('aria-label',t('Next rally','Nächster Ballwechsel','Échange suivant','Peloteo siguiente'));
  const play=node('button',undefined,'replay-play');
  for(const button of [previous,play,next])button.type='button';
  const caption=node('p',undefined,'replay-caption');
  const now=node('div',undefined,'replay-scoreboard');
  const aScore=node('span',undefined,'replay-score-number replay-side-a');
  const bScore=node('span',undefined,'replay-score-number replay-side-b');
  const aName=node('span',names[0],'replay-score-name replay-side-a');
  const bName=node('span',names[1],'replay-score-name replay-side-b');
  const scoreSeparator=node('span',':','replay-score-separator');
  scoreSeparator.setAttribute('aria-hidden','true');
  now.append(aName,aScore,scoreSeparator,bScore,bName);
  const status=node('p',undefined,'replay-announcement');
  status.setAttribute('role','status');
  status.setAttribute('aria-atomic','true');
  const gamePoint=node('p',undefined,'replay-game-point');
  games.forEach((value,i)=>{
    const option=node('option',unit+' '+(i+1)+(value?'':t(' · not recorded',' · nicht aufgezeichnet',' · non enregistré',' · no registrado')));
    option.value=String(i);option.disabled=!value;select.append(option);
  });
  const firstGame=games.findIndex(Boolean);
  select.value=String(firstGame);
  label.append(select);sliderLabel.append(slider);controls.append(previous,play,next);

  const chart=node('figure',undefined,'replay-chart');
  const chartHead=node('figcaption',undefined,'replay-chart-heading');
  const lead=node('span',undefined,'replay-lead');
  chartHead.append(node('span',t('Point gap','Punktabstand','Écart de points','Diferencia de puntos')),lead);
  const svg=svgNode('svg',{viewBox:'0 0 400 126','aria-hidden':'true',focusable:'false'});
  const graphWidth=CHART.right-CHART.left;
  const upper=svgNode('rect',{x:CHART.left,y:CHART.top,width:graphWidth,height:CHART.zero-CHART.top,class:'replay-zone-a'});
  const lower=svgNode('rect',{x:CHART.left,y:CHART.zero,width:graphWidth,height:CHART.bottom-CHART.zero,class:'replay-zone-b'});
  const track=svgNode('line',{x1:CHART.left,y1:CHART.zero,x2:CHART.right,y2:CHART.zero,class:'replay-zero'});
  const ticks=[CHART.top,CHART.zero,CHART.bottom].map(y=>svgNode('text',{x:CHART.left-5,y:y+4,'text-anchor':'end',class:'replay-tick'}));
  const trace=svgNode('path',{class:'replay-trace'});
  const playhead=svgNode('line',{y1:CHART.top,y2:CHART.bottom,class:'replay-cursor'});
  const marker=svgNode('circle',{r:5,class:'replay-marker'});
  svg.append(upper,lower,track,...ticks,trace,playhead,marker);
  const axis=node('div',undefined,'replay-axis');
  const axisEnd=node('span');
  axis.append(node('span','0'),node('span',t('Rallies →','Ballwechsel →','Échanges →','Peloteos →')),axisEnd);
  chart.append(chartHead,svg,axis);
  const form=node('div',undefined,'replay-form');
  form.setAttribute('role','group');
  const chips=node('span',undefined,'replay-form-chips');chips.setAttribute('aria-hidden','true');
  const formLabel=node('span',undefined,'replay-form-label');
  const formTitle=t('Last {0} points','Letzte {0} Punkte','{0} derniers points','Últimos {0} puntos',5);
  form.append(formLabel,chips);
  panel.append(summary,label,now,gamePoint,chart,form,caption,controls,sliderLabel,status);
  const replayVitals=vitals?.timeline?mountReplayVitals(panel,vitals.timeline,games.length,vitals.pulseRange):null;
  if(games.some(value=>!value))panel.append(node('p',t('Games without a recording are skipped.','Sätze ohne Aufzeichnung werden übersprungen.','Les manches non enregistrées sont ignorées.','Se omiten los juegos no registrados.'),'replay-muted'));

  let frames=null,gaps=[],recent=[],cursor=0,timer=null,playing=false,gameIndex=firstGame,scale=1;
  const nextGame=()=>games.findIndex((value,i)=>value&&i>gameIndex);
  const prevGame=()=>games.findLastIndex((value,i)=>value&&i<gameIndex);
  const x=i=>CHART.left+graphWidth*i/Math.max(1,frames.length-1);
  const y=gap=>CHART.zero-(CHART.zero-CHART.top)*gap/scale;
  const signed=n=>n>0?'+'+n:String(n);
  function paintChart(){
    // Display only played rallies; cap plot work for exceptionally long files.
    const stride=Math.max(1,Math.ceil(cursor/180));
    let path='M'+x(0).toFixed(2)+' '+y(gaps[0]).toFixed(2);
    for(let i=stride;i<cursor;i+=stride)path+='H'+x(i).toFixed(2)+'V'+y(gaps[i]).toFixed(2);
    if(cursor)path+='H'+x(cursor).toFixed(2)+'V'+y(gaps[cursor]).toFixed(2);
    setAttrs(trace,{d:path});setAttrs(playhead,{x1:x(cursor),x2:x(cursor)});
    const gap=gaps[cursor];setAttrs(marker,{cx:x(cursor),cy:y(gap),'data-side':gap>0?'a':gap<0?'b':'tie'});
    lead.dataset.side=gap>0?'a':gap<0?'b':'tie';
    lead.textContent=gap
      ? t('{0} +{1}','{0} +{1}','{0} +{1}','{0} +{1}',names[gap>0?0:1],Math.abs(gap))
      : t('Level','Gleichstand','Égalité','Empate');
  }
  function show(announce=true){
    const frame=frames[cursor],last=frames.length-1;
    slider.value=String(cursor);
    caption.textContent=cursor===0?t('Start · {0} recorded rallies','Start · {0} aufgezeichnete Ballwechsel','Début · {0} échanges enregistrés','Inicio · {0} peloteos registrados',last)
      : t('Rally {0}/{1} · {2}','Ballwechsel {0}/{1} · {2}','Échange {0}/{1} · {2}','Peloteo {0}/{1} · {2}',cursor,last,names[frame.side]);
    if(frame.noPoint)caption.textContent+=t(' · service change, no point',' · Aufschlagwechsel, kein Punkt',' · changement de service, aucun point',' · cambio de saque, sin punto');
    else if(cursor)caption.textContent+=t(' · won the point',' · Punktgewinn',' · point gagné',' · punto ganado');
    caption.dataset.side=cursor&&!frame.noPoint?(frame.side===0?'a':'b'):'tie';
    aScore.textContent=String(frame.score[0]);bScore.textContent=String(frame.score[1]);
    gamePoint.hidden=!frame.points;
    gamePoint.textContent=frame.points?(frame.tieBreak?t('Tie-break','Tie-Break','Jeu décisif','Desempate'):t('Current game','Aktuelles Aufschlagspiel','Jeu en cours','Juego actual'))+' · '+frame.points.join(' : '):'';
    const available=recent[cursor];
    const totals=[available.filter(side=>side===0).length,available.filter(side=>side===1).length];
    formLabel.textContent=t('Last {0} points','Letzte {0} Punkte','{0} derniers points','Últimos {0} puntos',5);
    form.setAttribute('aria-label',formTitle+': '+names[0]+' '+totals[0]+' · '+names[1]+' '+totals[1]);
    chips.replaceChildren(...Array.from({length:5},(_,i)=>{
      const side=available[i];
      const chip=node('span',side===0?'●':side===1?'◆':'·','replay-chip');
      chip.dataset.side=side===0?'a':side===1?'b':'tie';return chip;
    }));
    slider.setAttribute('aria-valuetext',caption.textContent);
    previous.disabled=cursor===0&&prevGame()<0;next.disabled=cursor===last&&nextGame()<0;
    paintChart();
    replayVitals?.show(gameIndex,last?cursor/last:0);
    if(announce)status.textContent=caption.textContent+' · '+names[0]+' '+frame.score[0]+' : '+frame.score[1]+' '+names[1]+' · '+lead.textContent;
    refreshPlay();
  }
  function refreshPlay(){
    const atEnd=frames&&cursor===frames.length-1&&nextGame()<0;
    const label=playing?t('Pause','Pause','Pause','Pausa')
      :atEnd?t('Replay','Neu abspielen','Rejouer','Repetir'):t('Play','Abspielen','Lire','Reproducir');
    play.textContent=(playing?'Ⅱ  ':'▶  ')+label;
    play.setAttribute('aria-label',label);
  }
  function load(index,startAtEnd=false,announce=true){
    const game=games[index];if(!game)return;
    const {tie,rallies,first,other}=game;
    frames=traceRecordedGame(format,tie,rallies,first,other,true).frames;
    gaps=replayPointGaps(frames);
    let lastFive=[];
    recent=frames.map((frame,i)=>{
      if(i&&!frame.noPoint)lastFive=[...lastFive,frame.side].slice(-5);
      return lastFive;
    });
    gameIndex=index;select.value=String(index);
    scale=Math.max(1,...gaps.map(Math.abs));
    const max=frames.length-1;
    ticks.forEach((tick,i)=>{tick.textContent=signed([scale,0,-scale][i]);});
    axisEnd.textContent=String(max);
    cursor=startAtEnd?max:0;slider.max=String(max);show(announce);
  }
  function stop(){
    playing=false;
    if(timer!==null)globalThis.clearTimeout(timer);
    timer=null;refreshPlay();
  }
  function move(direction,announce=true){
    if(!frames)return false;
    const step=cursor+direction;
    if(step>=0&&step<frames.length){cursor=step;show(announce);return true;}
    const jump=direction>0?nextGame():prevGame();
    if(jump<0)return false;
    load(jump,direction<0,announce);return true;
  }
  function tick(){
    timer=null;
    if(!panel.open||panel.isConnected===false||panel.closest?.('[hidden]')||doc.hidden||!playing){stop();return;}
    if(!move(1,false)){stop();show();return;}
    if(cursor===frames.length-1&&nextGame()<0){stop();show();return;}
    queueTick();
  }
  function queueTick(){
    timer=globalThis.setTimeout(tick,cursor===frames.length-1?GAME_BREAK_MS:STEP_MS);
  }
  panel.addEventListener('toggle',()=>{
    if(panel.open){if(!frames)load(gameIndex);}
    else stop();
  });
  select.addEventListener('change',()=>{stop();load(Number(select.value));});
  slider.addEventListener('input',()=>{
    if(frames){stop();cursor=Math.min(frames.length-1,Math.max(0,Number(slider.value)||0));show();}
  });
  previous.addEventListener('click',()=>{stop();move(-1);});
  next.addEventListener('click',()=>{stop();move(1);});
  play.addEventListener('click',()=>{
    if(playing){stop();show();return;}
    if(!frames)load(gameIndex);
    if(cursor===frames.length-1&&nextGame()<0)load(firstGame);
    playing=true;refreshPlay();queueTick();
  });
  container.append(panel);
}
