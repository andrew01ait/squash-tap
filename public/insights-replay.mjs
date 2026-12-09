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

export function renderReplay(container,row,replay){
  if(!replay?.games.some(Boolean))return;
  const {format,games}=replay;
  const node=(tag,message)=>{
    const el=container.ownerDocument.createElement(tag);
    if(message!==undefined)el.textContent=message;
    return el;
  };
  const names=[
    [t('You','Du','Vous','Tú'),format.doubles?row[33]:null].filter(Boolean).join(' / '),
    [row[5]||t('Opponent','Gegnerseite','Adversaire','Rival'),format.doubles?row[35]:null].filter(Boolean).join(' / '),
  ];
  const panel=node('details');
  panel.className='insight-card replay-card';
  const unit=format.nested?t('Set','Satz','Set','Set'):t('Game','Spiel','Manche','Juego');
  const label=node('label',unit+' ');
  const select=node('select');
  const sliderLabel=node('label',t('Replay position','Position im Verlauf','Position dans la lecture','Posición de la repetición')+' ');
  const slider=node('input');slider.type='range';slider.min='0';slider.step='1';
  const controls=node('div');controls.className='replay-controls';
  const previous=node('button',t('Previous','Zurück','Précédent','Anterior'));
  const next=node('button',t('Next','Weiter','Suivant','Siguiente'));
  for(const button of [previous,next]){button.type='button';button.className='secondary';}
  const caption=node('p'), score=node('p'), point=node('p');
  const status=node('div');
  status.setAttribute('role','status');
  status.setAttribute('aria-atomic','true');
  status.append(caption,score,point);
  games.forEach((value,i)=>{
    const option=node('option',unit+' '+(i+1)+(value?'':t(' · not recorded',' · nicht aufgezeichnet',' · non enregistré',' · no registrado')));
    option.value=String(i);option.disabled=!value;select.append(option);
  });
  select.value=String(games.findIndex(Boolean));
  label.append(select);sliderLabel.append(slider);controls.append(previous,next);
  panel.append(node('summary',t('Point-by-point replay','Punkt-für-Punkt-Verlauf','Lecture point par point','Repetición punto a punto')),label,status,sliderLabel,controls);
  if(games.some(value=>!value))panel.append(node('p',t('Only recorded games can be replayed.','Nur aufgezeichnete Sätze bzw. Spiele lassen sich abspielen.','Seules les manches enregistrées peuvent être rejouées.','Solo se pueden reproducir los juegos registrados.')));
  let frames=null, cursor=0;
  function show(){
    const frame=frames[cursor], last=frames.length-1;
    slider.value=String(cursor);
    caption.textContent=cursor===0?t('Start · {0} recorded rallies','Start · {0} aufgezeichnete Ballwechsel','Début · {0} échanges enregistrés','Inicio · {0} peloteos registrados',last)
      : t('Rally {0} of {1} · {2}','Ballwechsel {0} von {1} · {2}','Échange {0} sur {1} · {2}','Peloteo {0} de {1} · {2}',cursor,last,names[frame.side]);
    if(frame.noPoint)caption.textContent+=t(' won the rally; service changed, no point.',' · Aufschlagwechsel, kein Punkt.',' remporte l’échange ; changement de service, aucun point.',' gana el peloteo; cambio de saque, sin punto.');
    else if(cursor)caption.textContent+=t(' won the point.',' · Punktgewinn.',' remporte le point.',' gana el punto.');
    score.textContent=names[0]+' '+frame.score[0]+' : '+frame.score[1]+' '+names[1];
    point.hidden=!frame.points;
    point.textContent=frame.points?(frame.tieBreak?t('Tie-break','Tie-Break','Jeu décisif','Desempate'):t('Current game','Aktuelles Aufschlagspiel','Jeu en cours','Juego actual'))+' · '+frame.points.join(' : '):'';
    slider.setAttribute('aria-valuetext',caption.textContent);
    previous.disabled=cursor===0;next.disabled=cursor===last;
  }
  function load(){
    const {tie,rallies,first,other}=games[Number(select.value)];
    frames=traceRecordedGame(format,tie,rallies,first,other,true).frames;
    cursor=0;slider.max=String(frames.length-1);show();
  }
  panel.addEventListener('toggle',()=>{if(panel.open&&!frames)load();if(!panel.open)frames=null;});
  select.addEventListener('change',load);
  slider.addEventListener('input',()=>{if(frames){cursor=Number(slider.value);show();}});
  previous.addEventListener('click',()=>{if(frames&&cursor>0){cursor--;show();}});
  next.addEventListener('click',()=>{if(frames&&cursor+1<frames.length){cursor++;show();}});
  container.append(panel);
}
