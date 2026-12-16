import {language,t} from './locale.mjs';

const labels={
  search:['Find an opponent','Gegner suchen','Rechercher un adversaire','Buscar oponente'],
  placeholder:['Search name','Name suchen','Rechercher un nom','Buscar nombre'],
  sort:['Sort by','Sortieren nach','Trier par','Ordenar por'],
  played:['Most matches','Meiste Partien','Plus de matchs','Más partidos'],
  name:['Name A–Z','Name A–Z','Nom A–Z','Nombre A–Z'],
  high:['Highest win rate','Höchste Siegquote','Meilleur taux de victoire','Mayor tasa de victorias'],
  low:['Lowest win rate','Niedrigste Siegquote','Taux de victoire le plus bas','Menor tasa de victorias'],
  initial:['Initial (A–Z)','Anfangsbuchstabe (A–Z)','Initiale (A–Z)','Inicial (A–Z)'],
  all:['All letters','Alle Buchstaben','Toutes les lettres','Todas las letras'],
  choose:['Filter by initial','Nach Anfangsbuchstaben filtern','Filtrer par initiale','Filtrar por inicial'],
  close:['Close','Schließen','Fermer','Cerrar'],
  other:['Other (#)','Andere (#)','Autres (#)','Otros (#)'],
  found:['{0} of {1} opponents','{0} von {1} Gegnern','{0} adversaires sur {1}','{0} de {1} oponentes'],
  none:['No opponents match these filters.','Keine Gegner passen zu diesen Filtern.','Aucun adversaire ne correspond aux filtres.','Ningún oponente coincide con los filtros.'],
};
const msg=(key,...args)=>t(...labels[key],...args);
const letters='ABCDEFGHIJKLMNOPQRSTUVWXYZ'.split('');
const stateByContainer=new WeakMap();
const normalized=x=>String(x??'').normalize('NFKD').replace(/\p{M}/gu,'').toLowerCase().replace(/ß/g,'ss').trim();
const firstLetter=name=>normalized(name)[0]?.toUpperCase()||'#';
export const opponentInitial=name=>letters.includes(firstLetter(name))?firstLetter(name):'#';

export function selectOpponentRecords(entries,{query='',initial='',sort='played'}={},locale='en'){
  const terms=normalized(query).split(/\s+/).filter(Boolean);
  const alphabetic=new Intl.Collator(locale,{sensitivity:'base',numeric:true});
  const byName=(a,b)=>alphabetic.compare(a.name,b.name);
  const byRate=(a,b,ascending)=>a.winRate==null?(b.winRate==null?0:1):b.winRate==null?-1:
    (ascending?a.winRate-b.winRate:b.winRate-a.winRate);
  return entries.filter(o=>(!initial||opponentInitial(o.name)===initial)&&terms.every(term=>normalized(o.name).includes(term))).sort((a,b)=>{
    if(sort==='name')return byName(a,b)||b.played-a.played;
    if(sort==='high'||sort==='low')return byRate(a,b,sort==='low')||b.played-a.played||byName(a,b);
    return b.played-a.played||byName(a,b);
  });
}

const el=(tag,label='',cls='')=>{
  const node=document.createElement(tag);node.textContent=label;if(cls)node.className=cls;return node;
};
export function mountOpponentFilter(container,entries,openIds=new Set()){
  const state=stateByContainer.get(container)||{query:'',sort:'played',initial:''};
  stateByContainer.set(container,state);
  const controls=el('div','','phone-opponent-controls'), search=el('input');
  search.type='search';search.value=state.query;search.placeholder=msg('placeholder');search.autocomplete='off';
  const searchLabel=el('label',msg('search'),'phone-opponent-search');searchLabel.append(search);
  const makeSelect=(caption,options,value)=>{
    const label=el('label',caption), select=el('select');
    for(const [v,txt] of options){const option=el('option',txt);option.value=v;select.append(option);}
    select.value=value;label.append(select);return [label,select];
  };
  const existing=new Set(entries.map(o=>opponentInitial(o.name)));
  if(state.initial&&!existing.has(state.initial))state.initial='';
  const [sortLabel,sort]=makeSelect(msg('sort'),['played','name','high','low'].map(key=>[key,msg(key)]),state.sort);
  const initialField=el('div','','phone-opponent-initial');
  const initialCaption=el('span',msg('initial'));initialCaption.id='phone-initial-caption';
  const initial=el('button','','phone-initial-trigger');initial.type='button';
  const initialValue=el('span');initialValue.id='phone-initial-value';initial.append(initialValue);
  initial.setAttribute('aria-haspopup','dialog');
  initial.setAttribute('aria-controls','phone-initial-picker');
  initial.setAttribute('aria-labelledby',initialCaption.id+' '+initialValue.id);
  const picker=el('dialog','','phone-initial-picker');picker.id='phone-initial-picker';
  const title=el('h3',msg('choose'));title.id='phone-initial-heading';
  picker.setAttribute('aria-labelledby',title.id);
  const close=el('button',msg('close'),'secondary');close.type='button';
  const top=el('div','','phone-initial-heading');top.append(title,close);
  const choices=el('div','','phone-initial-choices');
  const options=new Map([['',msg('all')],...[...letters,'#'].filter(l=>existing.has(l)).map(l=>[l,l==='#'?msg('other'):l])]);
  const buttons=new Map();
  picker.append(top,choices);initialField.append(initialCaption,initial);
  const status=el('p','','phone-opponent-status');status.setAttribute('aria-live','polite');
  const results=el('div','','phone-opponent-results');
  const empty=el('p',msg('none'),'muted');
  controls.append(searchLabel,sortLabel,initialField);
  container.replaceChildren(controls,status,results,empty,picker);
  for(const entry of entries)if(openIds.has(entry.id))entry.node.open=true;
  const draw=()=>{
    const shown=selectOpponentRecords(entries,state,language());
    const visible=new Set(shown.map(entry=>entry.node));
    // A row hidden by a filter should not expand on its own when the filter is cleared.
    for(const entry of entries)if(entry.node.open&&!visible.has(entry.node))entry.node.open=false;
    results.replaceChildren(...shown.map(entry=>entry.node));
    empty.hidden=shown.length>0;
    status.textContent=msg('found',shown.length,entries.length);
  };
  search.addEventListener('input',()=>{state.query=search.value;draw();});
  sort.addEventListener('change',()=>{state.sort=sort.value;draw();});
  const syncInitial=()=>{
    initialValue.textContent=options.get(state.initial);
    for(const [letter,option] of buttons)option.setAttribute('aria-pressed',String(letter===state.initial));
  };
  initial.addEventListener('click',()=>{
    if(!picker.open){picker.showModal();buttons.get(state.initial)?.focus();}
  });
  close.addEventListener('click',()=>picker.close());
  picker.addEventListener('close',()=>{if(initial.isConnected)initial.focus({preventScroll:true});});
  for(const [letter,caption] of options){
    const button=el('button',caption,'phone-initial-option');button.type='button';
    if(!letter)button.classList.add('phone-initial-all');
    buttons.set(letter,button);choices.append(button);
    button.addEventListener('click',()=>{
      const changed=letter!==state.initial;
      state.initial=letter;
      syncInitial();
      if(changed)draw();
      picker.close();
    });
  }
  syncInitial();draw();
}
