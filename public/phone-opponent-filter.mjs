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
  const [letterLabel,initial]=makeSelect(msg('initial'),[['',msg('all')],...[...letters,'#'].filter(l=>existing.has(l)).map(l=>[l,l==='#'?msg('other'):l])],state.initial);
  const status=el('p','','phone-opponent-status');status.setAttribute('aria-live','polite');
  const results=el('div','','phone-opponent-results');
  const empty=el('p',msg('none'),'muted');
  controls.append(searchLabel,sortLabel,letterLabel);
  container.replaceChildren(controls,status,results,empty);
  for(const entry of entries)if(openIds.has(entry.id))entry.node.open=true;
  const draw=()=>{
    const shown=selectOpponentRecords(entries,state,language());
    results.replaceChildren(...shown.map(entry=>entry.node));
    empty.hidden=shown.length>0;
    status.textContent=msg('found',shown.length,entries.length);
  };
  search.addEventListener('input',()=>{state.query=search.value;draw();});
  sort.addEventListener('change',()=>{state.sort=sort.value;draw();});
  initial.addEventListener('change',()=>{state.initial=initial.value;draw();});
  draw();
}
