import {renderMatchVitals,renderVitalsInsights,matchVitalsBaseline} from './journal-vitals.mjs?v=5';
import {confirmPhoneLinkOpen} from './phone-link-open.mjs?v=1';
import {vitalsFromSnapshot} from './vitals-data.mjs?v=2';
import {renderRecentResults} from './journal-recent-results.mjs?v=2';
import {renderRecentOpponents} from './journal-recent-opponents.mjs?v=1';
import {renderPeriodInsights} from './insights-period.mjs?v=2';
import {paintDashboard} from './stats-dashboard.mjs?v=2';
import {renderResultsBanner,renderPlayersBanner} from './journal-banners.mjs?v=2';
import {preview} from './insight-cards.mjs?v=1';
import {replaysFromSnapshot,renderReplay} from './insights-replay.mjs?v=3';
import {formScopes,renderFormInsights} from './insights-form.mjs?v=6';
import {renderMatchupInsights} from './insights-matchups.mjs?v=2';
import {journalAction,journalIconFor} from './journal-icons.mjs?v=1';
import {scoreValue} from './match-sheet.mjs?v=2';
import {mountResultEditor} from './result-editor.mjs?v=3';
import {entryChanges} from './result-entry.mjs?v=2';
import {mountLanguage,language,t} from './locale.mjs';
import {validateBackup,datedFile} from './backup.mjs?v=0.16.0';
import {SPORTS,sportMarkup,rowSport,rowMode} from './sports.mjs?v=0.16.3';
import {open,seal,name,parseCsv,writeCsv,HEADER,statistics,localDate,rowWinner} from './interchange.mjs?v=0.16.0';
import {addName,incomingPayload,checkRetirementSupport,initialView,filteredRows,sportsByPlayer,inScope,filterPlayers,recentPlayerRanks,playersInLast30Days,matchCountsByPlayer,sortPlayers,EMPTY_MATCH_NOTES,normalizeMatchNotes,sameMatchNotes,notesFromSnapshot,matchNoteEdits,eventLabels,sortResults,last30Days,recordedTime,matchDuration,newest,monthlyStatistics,opponentStatistics,matchesPerson} from './transfer-state.mjs?v=10';
import {resultCard,shortRecord,renderStatistics,renderSquashTime,renderMonthChart,orderedSports,node,playerHeadToHead} from './transfer-view.mjs?v=20';
import {tx,errorText,sportText,modeText,momentText} from './transfer-copy.mjs?v=18';

const $=id=>document.getElementById(id);
const PAGE_SIZE=25;
const pageTitles={
  results:['Match journal','Browse history and scores'], statistics:['Match insights','Compare sports and players'],
  opponents:['Player directory','Manage names on your watch'],import:['Import CSV','Bring saved results to your watch'],
  backup:['Backup','Save or restore your watch data'],
};
let link=null, snapshot=null, expiry=0, tabId='results', resultPage=0, catalog=[], directory=new Map(), sportsIndex=new Map(), rows=[];
let importCsv='', importRows=[], restoreBackup='', restoreDate=null, sent=false, sending=false;
let myName='', invalidOwnName=false, current='', changeCurrent=false, editPerson=null, editValue='';
const ownerName=()=>myName||tx('Me');
let notice=['On your watch, open Results → Options → View results on phone, or Players → Edit names on phone. Scan the QR code.'], error=false;
const originals=new Map(),pendingResults=new Map();
let originalNotes=new Map(),pointReplays=new Map(),matchVitals=new Map(),noteMatchId=null;
const pendingNotes=new Map(),noteDialog=$('notes-editor');
const noteText=$('notes-text'),noteEvent=$('notes-event'),eventName=$('notes-event-name');
let recentRanks=new Map();
let matchCounts=new Map();
let opponentIndex=new Map();
let chartData=null, monthPage=0;
const formSelection={},matchupSelection={},periodSelection={};
function updateStatsJump(){
  const nav=$('stats-jump');
  const short={
    'stats-record':tx('Your record'),
    'stats-time':t('Playing time','Spielzeit','Temps de jeu','Tiempo de juego'),
    'stats-months':t('Months','Monate','Mois','Meses'),
    'stats-recent':t('Recent matches','Letzte Partien','Matchs récents','Partidos recientes'),
    'stats-sports':tx('By sport'),
    'stats-opponents':t('Opponent records','Gegnerbilanzen','Bilans adversaires','Balances por rival'),
    'stats-partners':t('Partner records','Partnerbilanzen','Bilans partenaires','Balances por pareja'),
  };
  const first=node('option',tx('Jump to analysis'));first.value='';
  nav.replaceChildren(first);
  for(const card of document.querySelectorAll('#statistics .stats-disclosure')){
    if(card.hidden)continue;
    const summary=card.querySelector('summary');
    const label=card.dataset.statsShort|| (short[card.id]||summary.querySelector('.stats-card-title').textContent);
    const option=node('option',label);
    option.value=card.id;nav.append(option);
  }
  nav.onchange=()=>{
    const card=$(nav.value);
    nav.selectedIndex=0;
    if(!card)return;
    card.open=true;
    card.querySelector('summary').focus({preventScroll:true});
    card.scrollIntoView({block:'start'});
  };
}

function staticStatPreview(id,caption,...shares){
  preview($(id).querySelector('summary'),caption,...shares);
}
function renderInsight(container, render, options){
  const element=$(container);
  try {render(element,options);}
  catch {element.replaceChildren(node('p',tx('This analysis could not be displayed.'),'insight-note'));}
}
const editor=mountResultEditor($('result-editor'),row=>{
  if(!link||!snapshot||Date.now()>=expiry||sent||sending)throw Error('This transfer has expired. Scan a new QR code on your watch.');
  const id=row[1],base=originals.get(id);
  if(!base&&!pendingResults.has(id)) {
    row[3]=String(rows.reduce((n,r)=>r[2]===row[2]?Math.max(n,Number(r[3])):n,0)+1);
  }
  if(base&&writeCsv([row])===writeCsv([exportNames(base)]))pendingResults.delete(id);
  else pendingResults.set(id,row);
  refreshEntries();
  // A newly entered match is immediately reachable even when earlier filters hid it.
  if(!base){$('sport-select').value=rowSport(row);$('mode-select').value='all';renderStats();showMatches('*','all',id);}
});
function refreshEntries(){
  rows=[...originals.values()].map(row=>pendingResults.get(row[1])||row);
  for(const [id,row] of pendingResults)if(!originals.has(id))rows.push(row);
  refreshPlayerIndexes();fillPlayers();renderResults(false);renderPeople();renderStats();renderDraft();
}
function refreshPlayerIndexes() {
  sportsIndex=sportsByPlayer(rows);
  recentRanks=recentPlayerRanks(rows);
  matchCounts=matchCountsByPlayer(rows);
  opponentIndex=new Map(opponentStatistics(rows).map(record=>[record.id,record]));
}
function openEntry(row=null){
  if(!snapshot||sent||sending||row&&originals.has(row[1])&&!snapshot.supportsResultEdits)return;
  const supported=snapshot.supportsMultisport?SPORTS.filter(s=>s!=='pickleball'||snapshot.supportsPickleball):['squash'];
  const selected=$('sport-select').value;
  editor.open({row,baseline:row&&originals.get(row[1]),id:row?.[1]||crypto.randomUUID(),sport:supported.includes(selected)?selected:'squash',sports:supported,
    mode:$('mode-select').value,catalog:filterPlayers(catalog,rows),myName,retirement:snapshot.supportsRetirement});
}
function setNotice(message='',isError=false) {
  notice=message?[message]:[];error=isError;renderNotice();
}
function renderNotice() {
  const element=$('status');
  element.hidden=!notice.length;element.classList.toggle('error',error);
  element.textContent=notice.length?(error?errorText(notice[0]):tx(...notice)):'';
}
function report(err) {setNotice(err,true);}
function tryAction(fn) {try{return fn();}catch(err){report(err);}}
function option(select,value,label){const entry=node('option',label);entry.value=value;select.append(entry);}
const byName=(a,b)=>a.name.localeCompare(b.name,language());
const playerName=(id,fallback='')=>directory.get(id)?.name||fallback;
function roleName(entry){return entry.archived?tx('{0} (archived)',entry.name):entry.name;}
function initials(value){return value.trim().split(/\s+/u).slice(0,2).map(s=>[...s][0]||'').join('').toLocaleUpperCase(language());}
function fillPlayers() {
  directory=new Map(catalog.map(e=>[e.id,e]));
  const filter=$('opponent-filter'),previous=filter.value,sorted=[...catalog].sort(byName);
  filter.replaceChildren();option(filter,'*',tx('All players'));option(filter,'',tx('Unnamed'));
  const candidates=filterPlayers(catalog,rows).sort(byName);
  for(const e of candidates) option(filter,e.id,roleName(e));
  filter.value=candidates.some(e=>e.id===previous)||previous===''?previous:'*';
  const picker=$('current-opponent');picker.replaceChildren();option(picker,'',tx('No name'));
  for(const e of sorted) if(!e.archived||e.id===current) option(picker,e.id,roleName(e));
  picker.value=current;picker.disabled=sent||sending||!changeCurrent;
}
function contextRows() {return inScope(rows,$('sport-select').value,$('mode-select').value);}
const eventFor=row=>notesForMatch(row[1]).event;
const eventOption=event=>'label:'+event;
const byEvent=()=>$('result-sort').value==='event';
function fillEventSelect(select,context) {
  const selected=select.value;
  select.replaceChildren();
  option(select,'all',tx('All events'));option(select,'none',tx('No event'));
  for(const event of eventLabels(context,eventFor,language())) option(select,eventOption(event),event);
  select.value=[...select.options].some(o=>o.value===selected)?selected:'all';
}
function selectedEvent(id) {
  const selected=$(id).value;
  return selected.startsWith('label:')?selected.slice(6):selected==='none'?'':null;
}
function filters() {
  return {id:$('opponent-filter').value,role:$('role-filter').value,outcome:$('outcome-filter').value,from:$('from').value,to:$('to').value,event:selectedEvent('event-filter'),eventFor};
}
function visibleResults(context,f) {
  return sortResults(filteredRows(context,f),eventFor,byEvent(),language());
}
function exportNames(row) {
  const copy=[...row];
  for(const index of row[0]==='3'?[4,32,34]:[4]) if(copy[index]) copy[index+1]=playerName(copy[index],copy[index+1]);
  return copy;
}
function notesForMatch(id) {
  return pendingNotes.get(id)||originalNotes.get(id)||EMPTY_MATCH_NOTES;
}
function refreshNoteResult(id) {
  renderResults(false);
  const detail=[...document.querySelectorAll('details.result')].find(card=>card.dataset.matchId===id);
  if(detail) detail.open=true;
  (detail?.querySelector('.note-action')||$('history-heading')).focus({preventScroll:true});
  renderStats();renderDraft();
}
function openNotesEditor(id) {
  const notes=notesForMatch(id);
  noteMatchId=id;
  noteText.value=notes.text;eventName.value='';
  noteEvent.replaceChildren();
  option(noteEvent,'',tx('No event'));
  for(const label of eventLabels(rows,eventFor,language())) option(noteEvent,eventOption(label),label);
  option(noteEvent,'new',tx('New event'));
  noteEvent.value=notes.event?eventOption(notes.event):'';
  showEventName();
  $('notes-error').hidden=true;
  noteDialog.showModal();$('notes-title').focus();
}
function showEventName() {
  const create=noteEvent.value==='new';
  $('notes-event-name-field').hidden=!create;eventName.required=create;
}
function renderMatchNotes(card,actions,id) {
  const notes=notesForMatch(id);
  const present=Boolean(notes.text||notes.event);
  const editable=!sent&&!sending&&snapshot.matchNotes!==undefined&&originals.has(id);
  if(notes.event) card.querySelector('.match-meta').append(node('span',notes.event,'match-event'));
  if(notes.text){
    const note=node('div',undefined,'match-note-panel');
    note.append(node('h4',tx('Note')),node('p',notes.text));
    actions.before(note);
  }
  if(editable){
    const edit=journalAction(node('button',undefined,'secondary note-action'),tx(present?'Edit match notes':'Add match notes'),'note');
    edit.type='button';edit.onclick=()=>openNotesEditor(id);actions.append(edit);
    if(pendingNotes.has(id)){
      const discard=journalAction(node('button',undefined,'journal-discard'),tx('Discard note edit'),'close');discard.type='button';
      discard.onclick=()=>{pendingNotes.delete(id);refreshNoteResult(id);};
      actions.append(discard);
    }
  }
}
function renderResults(reset=true) {
  const list=$('result-list'),context=contextRows();
  const hasNotes=snapshot.matchNotes!==undefined;
  $('event-filter-field').hidden=!hasNotes;$('result-sort-field').hidden=!hasNotes;
  fillEventSelect($('event-filter'),context);
  const f=filters(),active=[f.id!=='*',Boolean(f.id!=='*'&&f.role!=='all'),f.outcome!=='all',f.event!==null,!!f.from,!!f.to,$('mode-select').value!=='all'].filter(Boolean).length;
  $('role-field').hidden=f.id==='*';
  $('filters-applied').textContent=active?tx('{0} selected',active):'';
  let selected;
  try {selected=visibleResults(context,f);} catch(err) {
    $('results-banner').replaceChildren();$('recent-results').replaceChildren();
    list.replaceChildren();$('filtered-summary').textContent=errorText(err);$('count').hidden=true;
    $('result-pages').hidden=true;$('download').disabled=true;return;
  }
  $('download').disabled=!selected.length;
  const mode=$('mode-select').value;
  const resultScope=[sportText($('sport-select').value),mode==='all'?null:modeText(mode)].filter(Boolean).join(' · ');
  const latest=(byEvent()?newest(selected):selected)[0];
  const timing=latest?matchDuration(latest):null;
  renderResultsBanner($('results-banner'),{row:latest?exportNames(latest):null,scope:resultScope,
    durationSeconds:timing&&!timing.outlier?Math.round(timing.milliseconds/1000):null,onMatch:id=>{
      const index=selected.findIndex(row=>row[1]===id);
      if(index<0)return;
      resultPage=Math.floor(index/PAGE_SIZE);renderResults(false);focusResult(id);
    }});
  renderRecentResults($('recent-results'),{rows:selected});
  if(reset) resultPage=0;
  const pages=Math.max(1,Math.ceil(selected.length/PAGE_SIZE));
  resultPage=Math.max(0,Math.min(resultPage,pages-1));
  $('count').hidden=selected.length===context.length;
  $('count').textContent=tx('{0} of {1} matches',selected.length,context.length);
  $('filtered-summary').textContent=shortRecord(statistics(selected));
  list.replaceChildren();
  const monthFormat=new Intl.DateTimeFormat(language(),{month:'long',year:'numeric',timeZone:'UTC'});
  const eventSort=byEvent();
  let groupKey,group;
  const referenceRows=matchVitals.size?[...originals.values()]:[];
  for(const row of selected.slice(resultPage*PAGE_SIZE,(resultPage+1)*PAGE_SIZE)) {
    const key=eventSort?eventFor(row):localDate(row).slice(0,7);
    if(key!==groupKey) {
      group=node('div',undefined,'ledger-group');
      const heading=eventSort?(key||tx('No event')):monthFormat.format(new Date(key+'-01T12:00:00Z'));
      list.append(node('h3',heading,'ledger-period'),group);
      groupKey=key;
    }
    const r=exportNames(row),card=resultCard(r,r[5]||tx('Opponent'),ownerName());
    const actions=card.querySelector('.result-actions'),id=row[1];
    if(!sent&&!sending&&(snapshot.supportsResultEdits||!originals.has(id))){
      const edit=journalAction(node('button',undefined,'secondary'),tx('Edit result'),'edit');edit.type='button';edit.onclick=()=>openEntry(row);actions.append(edit);
      if(pendingResults.has(id)){
        const undo=journalAction(node('button',undefined,'journal-discard'),tx('Discard change'),'close');undo.type='button';
        undo.onclick=()=>{pendingResults.delete(id);refreshEntries();};actions.append(undo);
      }
    }
    const replay=pendingResults.has(id)?null:pointReplays.get(id);
    const vitals=pendingResults.has(id)?null:matchVitals.get(id);
    if(replay){
      const section=node('div',undefined,'replay-slot');
      card.querySelector('.score-sheet')?.after(section);
      if(!section.parentNode)actions.before(section);
      try {renderReplay(section,r,replay,vitals?.timeline?{timeline:vitals.timeline,pulseRange:matchVitalsBaseline(row,vitals,referenceRows,matchVitals).pulseRange}:undefined);} catch {section.remove();}
    }
    if(vitals){
      const section=node('section',undefined,'vitals-slot');
      renderMatchVitals(section,vitals,{row,rows:referenceRows,reports:matchVitals});
      actions.before(section);
    }
    renderMatchNotes(card,actions,id);
    if((pendingResults.has(id)||pendingNotes.has(id))&&!sent)card.querySelector('.match-meta').append(node('span',tx('Staged'),'entry-queued'));
    group.append(card);
  }
  if(!selected.length) list.append(node('p',tx(rows.length?'No matches fit these filters.':'No saved matches in this transfer.'),'empty'));
  $('result-pages').hidden=pages<=1;$('result-page').textContent=tx('Page {0} of {1}',resultPage+1,pages);
  $('prev-results').textContent=tx(eventSort?'Previous page':'Newer');
  $('next-results').textContent=tx(eventSort?'Next page':'Older');
  $('prev-results').disabled=resultPage===0;$('next-results').disabled=resultPage>=pages-1;
}
function focusResult(id){
  const detail=[...document.querySelectorAll('details.result')].find(card=>card.dataset.matchId===id);
  if(!detail)return;
  detail.open=true;detail.querySelector('summary').focus({preventScroll:true});detail.scrollIntoView({block:'start'});
}
function showMatches(id='*',role='all',matchId=null,{from='',to=''}={}) {
  $('opponent-filter').value=id;$('role-filter').value=role;
  $('outcome-filter').value='all';$('from').value=from;$('to').value=to;
  $('event-filter').value='all';
  const index=matchId?visibleResults(contextRows(),filters()).findIndex(r=>r[1]===matchId):0;
  resultPage=Math.floor(Math.max(0,index)/PAGE_SIZE);
  if(id!=='*') $('result-filters').open=true;
  showTab('results');renderResults(false);
  if(matchId) focusResult(matchId);
  else {
    $('history-heading').focus({preventScroll:true});$('history-heading').scrollIntoView({block:'start'});
  }
}
function renderStats(){
  $('stats-event-field').hidden=snapshot.matchNotes===undefined;
  fillEventSelect($('stats-event'),rows);
  const sport=$('sport-select').value,mode=$('mode-select').value;
  const recentOnly=$('stats-period').value==='recent',event=selectedEvent('stats-event');
  const period=recentOnly?last30Days():{};
  const scopedRows=inScope(rows,'all',mode);
  const rowsBySport=filteredRows(scopedRows,{...period,event,eventFor});
  const selected=inScope(rowsBySport,sport,'all');
  // Treat staged scores as proposals: comparisons use saved matches, not unsent edits.
  const saved=inScope([...originals.values()],sport,mode);
  const insightRows=filteredRows(saved,{...period,event,eventFor});
  const eventRows=filteredRows(saved,period);
  const insightOptions={rows:insightRows,sport,mode,eventFor,eventRows,activeEvent:event,
    catalog:directory,onMatch:id=>showMatches('*','all',id),
    partial:originals.size<Number(snapshot.totalResults)};
  function dashboard(){
    const groups=formScopes(eventRows,sport,mode);
    const group=groups.find(entry=>entry.key===formSelection.cohort)||groups[0];
    const formRows=group?insightRows.filter(row=>rowSport(row)===group.sport&&rowMode(row)===group.mode):[];
    const context=[sportText(sport),mode==='all'?null:modeText(mode)];
    if(event!==null)context.push($('stats-event').selectedOptions[0]?.textContent);
    if(recentOnly)context.push(tx('Last 30 days'));
    const formScope=group&&(sport==='all'||mode==='all')?sportText(group.sport)+' · '+modeText(group.mode):'';
    const timing=recordedTime(selected);
    paintDashboard($('stats-dashboard'),{rows:selected,formRows,scope:context.filter(Boolean).join(' · '),formScope,averageSeconds:timing.averageSeconds,timedCount:timing.timed});
    $('stats-breakdowns').textContent=t('Explore the breakdowns','Details ansehen','Explorer les statistiques','Explorar los detalles');
  }
  renderInsight('insights-form',renderFormInsights,{...insightOptions,selection:formSelection,onCardsChanged:()=>{dashboard();updateStatsJump();}});
  renderInsight('insights-period',renderPeriodInsights,{rows:filteredRows(saved,{event,eventFor}),
    selection:periodSelection,partial:insightOptions.partial});
  renderInsight('insights-vitals',renderVitalsInsights,{rows:insightRows,reports:matchVitals,onMatch:id=>showMatches('*','all',id),opponents:row=>{
    const names=exportNames(row);
    return [names[5],rowMode(row)==='doubles'?names[35]:null].filter(Boolean).join(' / ');
  }});
  renderInsight('insights-matchups',renderMatchupInsights,{...insightOptions,selection:matchupSelection});
  renderStatistics({rows:selected,rowsBySport,catalog:directory,selectedSport:sport,scopeCount:contextRows().length,
    includedCount:rows.length,totalResults:snapshot.totalResults+rows.length-originals.size,
    comparisonOptions:{ownerName,mode,recentOnly,eventFiltered:event!==null},
    onPlayer:(id,role)=>showMatches(id,role),onMatch:id=>showMatches('*','all',id),onSport:sport=>{$('sport-select').value=sport;monthPage=0;renderResults();renderStats();$('stats-title').scrollIntoView({block:'start'});}
  });
  const squash=inScope(rows,'squash','all');
  renderSquashTime(recordedTime(squash),squash.length);
  chartData=monthlyStatistics(selected,period);
  monthPage=renderMonthChart(chartData,monthPage);
  const overall=statistics(selected);
  const record=stat=>stat.played?stat.winRate+'% · '+tx('{0} won · {1} lost',stat.won,stat.lost):tx('No matches in this selection.');
  staticStatPreview('stats-record',record(overall),overall.winRate);
  const recent=Array.from($('recent-form').querySelectorAll('button'));
  const wins=recent.filter(b=>b.classList.contains('win')).length;
  staticStatPreview('stats-recent',recent.length?tx('{0} won · {1} lost',wins,recent.length-wins):tx('No matches in this selection.'),
    recent.length?100*wins/recent.length:null);
  staticStatPreview('stats-time',$('squash-time').textContent);
  const latestMonthKey=chartData.records.size?Math.max(...chartData.records.keys()):null;
  const latestMonth=chartData.records.get(latestMonthKey);
  staticStatPreview('stats-months',latestMonth?new Intl.DateTimeFormat(language(),{month:'short',year:'numeric',timeZone:'UTC'}).format(Date.UTC(Math.floor(latestMonthKey/12),latestMonthKey%12,1))+' · '+tx('{0} matches',latestMonth.played):tx('No matches in this selection.'));
  const sportCount=new Set(rowsBySport.map(rowSport)).size;
  staticStatPreview('stats-sports',sportCount?tx('{0} matches',rowsBySport.length):tx('No matches in this selection.'));
  for(const [id,list] of [['stats-opponents','opponent-balances'],['stats-partners','partner-balances']]){
    const first=$(list).querySelector('.record-row');
    const name=first?.querySelector('.record-label strong')?.textContent;
    const tally=first?.querySelector('.record-label small')?.textContent;
    if(id==='stats-partners')$(id).hidden=!first;
    staticStatPreview(id,name?[name,tally].filter(Boolean).join(' · '):$(list).textContent);
  }
  dashboard();updateStatsJump();
}
function stagedNames() {
  return snapshot&&(JSON.stringify(catalog)!==JSON.stringify(snapshot.opponents)||changeCurrent&&current!==(snapshot.currentOpponentId||'')||myName!==(snapshot.myName||''));
}
function renderDraft() {
  if(!snapshot) return;
  const names=stagedNames(),modified=!!(names||importCsv||pendingResults.size||pendingNotes.size),renaming=unfinishedRename();
  const sendBar=$('send-changes');
  sendBar.hidden=tabId==='backup'||(!(tabId==='opponents'||tabId==='import')&&!modified&&!renaming&&!sent);
  sendBar.classList.toggle('pending',(modified||renaming)&&!sent);
  const conflictingOpponent=changeCurrent&&pendingResults.has(snapshot.currentMatchId)&&pendingResults.get(snapshot.currentMatchId)[4]!==current;
  const edits=[pendingResults.size?tx('Results ready to send: {0}',pendingResults.size):'',pendingNotes.size?tx('Match notes ready to send: {0}',pendingNotes.size):'',names?tx('These names or assignments have been edited.'):'',importCsv?tx('CSV results ready to send: {0}',importRows.length):''].filter(Boolean).join(' ');
  $('changes').textContent=sent?tx('Changes sent.'):renaming?tx('Save or cancel the open name edit before sending.'):conflictingOpponent?tx('Choose the same opponent in Players and in the edited result.'):edits||tx('No changes prepared.');
  journalAction($('send'),tx(renaming?'Review name':'Send changes'),renaming?'edit':'upload');
  $('send').disabled=sent||sending||!renaming&&(!modified||invalidOwnName||conflictingOpponent);
  $('add-result').disabled=sent||sending;
  $('editor-upgrade').hidden=!!snapshot.supportsResultEdits||!originals.size;
  $('change-current').disabled=sent||sending;$('new-name').disabled=sent||sending;$('add-name').disabled=sent||sending;
  $('my-name').disabled=sent||sending;$('csv-file').disabled=sent||sending;$('clear-import').disabled=sent||sending||!importCsv;
  $('clear-import').hidden=!importCsv;
  $('backup-file').disabled=sent||sending||!snapshot.supportsFullBackup;$('restore-send').disabled=sent||sending||!restoreBackup;
  $('current-opponent').disabled=sent||sending||!changeCurrent;
  $('import-preview').textContent=importCsv?tx('{0} completed matches ready for review.',importRows.length):tx('No file selected.');
  $('backup-preview').textContent=restoreDate?tx('Backup created {0}. Review the restore on your watch.',new Date(restoreDate).toLocaleString(language())):tx('No file selected.');
}
function unfinishedRename(){return editPerson!==null&&editValue!==directory.get(editPerson)?.name;}
function renderImportGames() {
  const preview=$('import-games');
  preview.replaceChildren();preview.hidden=!importRows.length;
  if(preview.hidden)return;
  const shown=importRows.slice(0,5);
  const table=node('table',undefined,'import-games');
  const head=table.createTHead().insertRow(),body=table.createTBody();
  for(const title of ['Match','Opponent','Final result']){
    const cell=node('th',tx(title));cell.scope='col';head.append(cell);
  }
  for(const row of shown){
    const line=body.insertRow(),match=line.insertCell();
    match.append(node('strong',sportText(rowSport(row))),node('small',momentText(row,7,false)));
    const opponent=row[5]||tx('Opponent');
    line.insertCell().textContent=row[25]==='doubles'?opponent+' + '+(row[35]||tx('Opponent 2')):opponent;
    const winner=rowWinner(row);
    line.insertCell().append(scoreValue(row[11],winner===0),' – ',scoreValue(row[12],winner===1));
  }
  preview.append(table);
  if(shown.length<importRows.length)preview.append(node('p',tx('Showing the first {0} of {1} matches.',shown.length,importRows.length),'muted'));
}
function makeAction(text,style,fn) {
  const b=journalAction(node('button',undefined,style),tx(text),journalIconFor[text]);b.type='button';b.disabled=sent||sending;
  b.addEventListener('click',()=>tryAction(fn));return b;
}
function applied() {editPerson=null;editValue='';fillPlayers();renderPeople();renderResults(false);renderStats();renderDraft();setNotice('Changes prepared for your watch.');}
function searchKey(value) {return value.normalize('NFD').replace(/\p{Mark}/gu,'').toLocaleLowerCase(language()).replaceAll('ß','ss').trim();}
function renderPeople() {
  const list=$('opponent-list'),query=searchKey($('player-search').value);
  const available=catalog.filter(e=>!e.archived||$('show-removed').checked);
  const order=$('player-sort').value;
  const now=new Date(),recentIds=playersInLast30Days(rows,now);
  const recent=$('played-recently').checked?recentIds:null;
  const filtered=available.filter(e=>(!recent||recent.has(e.id))&&(!query||searchKey(e.name).includes(query)));
  const people=sortPlayers(filtered,order,{recentRanks,matchCounts,opponentIndex},language());
  const showMatchCount=order==='matches-high'||order==='matches-low';
  const activePlayers=catalog.filter(e=>!e.archived);
  renderPlayersBanner($('players-banner'),{visible:people.length,active:activePlayers.length,
    recent:activePlayers.filter(e=>recentIds.has(e.id)).length,archived:catalog.length-activePlayers.length});
  renderRecentOpponents($('recent-opponents'),{rows,catalog:directory,now,onOpponent:id=>{
    $('sport-select').value='all';$('mode-select').value='all';monthPage=0;
    renderStats();showMatches(id,'opponent',null,last30Days(now));
  }});
  list.replaceChildren();
  $('player-count').textContent=query||recent?people.length+' / '+available.length:people.length;
  if(!people.length) list.append(node('p',tx(query?'No players match your search.':recent?'No players in the last 30 days.':catalog.length?'No active players.':'No saved players yet.'),'empty'));
  for(const e of people) {
    const row=node('article',undefined,'person');
    const avatar=node('span',initials(e.name),'avatar');avatar.setAttribute('aria-hidden','true');
    const title=node('div',undefined,'person-label');title.append(node('strong',e.name));
    const sportIds=orderedSports(new Set([...(e.sports||[]),...(sportsIndex.get(e.id)||[])].filter(s=>SPORTS.includes(s))));
    const badges=node('div',undefined,'sport-badges');
    for(const sport of sportIds){const mark=node('span');mark.dataset.sport=sport;mark.innerHTML=sportMarkup(sport);mark.append(document.createTextNode(sportText(sport)));badges.append(mark);}
    if(e.archived) title.append(node('small',tx('Archived'),'muted'));
    if(sportIds.length) title.append(badges);
    if(showMatchCount) title.append(node('small',tx('{0} matches',matchCounts.get(e.id)??0)));
    const control=e.archived?makeAction('Restore player','quiet',()=>{e.archived=false;applied();}):makeAction('Edit','quiet',()=>{
      editPerson=e.id;editValue=e.name;renderPeople();const field=$('edit-player-name');field.focus();field.select();
    });
    row.append(avatar,title,control);
    const balance=opponentIndex.get(e.id);
    if(balance&&editPerson!==e.id) {
      const partial=originals.size<snapshot.totalResults;
      row.append(playerHeadToHead(balance,()=>rows.filter(match=>matchesPerson(match,e.id,'opponent')),
        {ownerName,opponent:e.name,partial}));
    }
    if(editPerson===e.id&&!e.archived) {
      control.hidden=true;
      const form=node('form',undefined,'rename');
      const label=node('label',tx('Name for {0}',e.name)),field=node('input');field.id='edit-player-name';field.maxLength=120;field.value=editValue;field.required=true;field.autocomplete='off';
      field.addEventListener('input',()=>{editValue=field.value;renderDraft();});label.append(field);
      const actions=node('div',undefined,'actions'),save=node('button',tx('Save name'),'people-action');save.type='submit';save.disabled=sent||sending;
      const archive=makeAction('Archive','danger-text',()=>{if(confirm(tx('Archive {0}? Their past results will keep this name.',e.name))){e.archived=true;applied();}});
      const cancel=makeAction('Cancel','quiet',()=>{editPerson=null;editValue='';renderPeople();renderDraft();});
      actions.append(save,cancel,archive);form.append(label,actions);
      form.addEventListener('submit',ev=>{ev.preventDefault();if(sent||sending)return;tryAction(()=>{
        const next=name(field.value);
        if(catalog.some(other=>other.id!==e.id&&other.name.toLowerCase()===next.toLowerCase())) throw Error('duplicate');
        e.name=next;applied();
      });});
      row.append(form);
    }
    list.append(row);
  }
}
function renderHeading() {
  const [title,subtitle]=snapshot?pageTitles[tabId]:['Match journal','Results from your watch'];
  $('page-title').textContent=tx(title);$('page-subtitle').textContent=tx(subtitle);
  document.body.classList.toggle('journal-open',Boolean(snapshot));
  $('page-subtitle').hidden=Boolean(snapshot);
  document.title='Keep Score · '+tx(title);
}
function showTab(id) {
  if(id==='backup'&&!snapshot?.supportsFullBackup) id='results';
  tabId=id;renderHeading();
  const tools=$('journal-tools');tools.classList.toggle('active',id==='import'||id==='backup');
  if(tools.open){
    if(tools.contains(document.activeElement)) tools.querySelector('summary').focus({preventScroll:true});
    tools.open=false;
  }
  const inStats=id==='statistics',scope=$('shared-sport-scope');
  const slot=inStats?$('stats-sport-slot'):id==='results'?$('results-sport-slot'):null;
  const target=slot||$('sport-scope-home').parentNode;
  if(scope.parentNode!==target){
    if(slot)slot.append(scope);else $('sport-scope-home').after(scope);
  }
  scope.hidden=!['results','statistics'].includes(id);
  for(const b of document.querySelectorAll('[data-tab]')) {
    const selected=b.dataset.tab===id;b.classList.toggle('selected',selected);
    if(selected) b.setAttribute('aria-current','page');else b.removeAttribute('aria-current');
  }
  for(const page of Object.keys(pageTitles)) $(page).hidden=id!==page;
  renderDraft();
}
function renderLanguage() {
  document.documentElement.lang=language();
  for(const el of document.querySelectorAll('[data-i]')) {
    const label=tx(el.dataset.i),icon=journalIconFor[el.dataset.i];
    if(icon&&el.matches('button,summary')) journalAction(el,label,icon);
    else el.textContent=label;
  }
  for(const el of document.querySelectorAll('[data-placeholder]')) el.placeholder=tx(el.dataset.placeholder);
  for(const el of document.querySelectorAll('[data-aria]')) el.setAttribute('aria-label',tx(el.dataset.aria));
  renderHeading();renderNotice();
  if(!snapshot) return;
  const selected=$('sport-select').value||snapshot.selectedSport||'squash',focus=document.querySelector('details.result[open]')?.dataset.matchId;
  $('sport-select').replaceChildren();option($('sport-select'),'all',tx('All sports'));for(const s of orderedSports()) option($('sport-select'),s,sportText(s));
  $('sport-select').value=selected==='all'||SPORTS.includes(selected)?selected:'squash';
  $('expiry').textContent=tx('Expires at {0}',new Date(expiry).toLocaleTimeString(language(),{hour:'2-digit',minute:'2-digit'}));
  $('backup-help').textContent=tx(snapshot.fullBackup?'Keep this complete backup file private.':'To download a backup, open Settings → Backup & restore on the watch.');
  $('match-assignment-help').textContent=tx(snapshot.currentMatchComplete===true?'Changes here apply to your last completed match.':snapshot.currentMatchComplete===false?'Changes here apply to your current match.':'Changes here apply to the current or last completed match on your watch.');
  fillPlayers();renderPeople();renderResults(false);renderStats();renderImportGames();renderDraft();showTab(tabId);
  if(focus) for(const detail of document.querySelectorAll('details.result')) if(detail.dataset.matchId===focus) detail.open=true;
}
function download(file,text,type='text/csv;charset=utf-8'){
  const url=URL.createObjectURL(new Blob([text],{type})),a=document.createElement('a');a.href=url;a.download=file;a.click();setTimeout(()=>URL.revokeObjectURL(url),1000);
}
async function api(path,options={}) {
  if(!link) throw Error('link');
  const response=await fetch('/api/transfer/'+link.id+path,{...options,cache:'no-store',credentials:'omit',headers:{Authorization:'Bearer '+link.token,'Content-Type':'application/json'}});
  if(!response.ok) {
    const value=await response.json().catch(()=>({}));
    if(response.status===404||response.status===410) throw Error('Transfer expired or ended');
    throw Error(value.error||(response.status>=500?'busy':'failed'));
  }
  return response.json();
}
function expire(){
  editor.close();originals.clear();pointReplays.clear();matchVitals.clear();pendingResults.clear();link=null;snapshot=null;catalog=[];rows=[];directory.clear();sportsIndex.clear();opponentIndex.clear();restoreBackup='';restoreDate=null;
  if(noteDialog.open) noteDialog.close();
  originalNotes.clear();pendingNotes.clear();noteMatchId=null;$('notes-form').reset();noteEvent.replaceChildren();
  chartData=null;monthPage=0;
  myName='';editPerson=null;editValue='';importCsv='';importRows=[];current='';changeCurrent=false;expiry=0;
  $('workspace').replaceChildren();$('workspace').hidden=true;$('expiry').hidden=true;renderHeading();
  setNotice('This transfer has expired. Scan a new QR code on your watch.');
}
async function sendIncoming(backup=false) {
  if(!snapshot||sent||sending||(!backup&&(invalidOwnName||unfinishedRename()))) return;
  const session=link;
  sending=true;renderDraft();renderPeople();renderResults(false);
  try {
    const batch=entryChanges(pendingResults,originals,importRows);
    const payload=backup?{schema:1,sessionId:session.id,baseDirectory:snapshot.baseDirectory,currentMatchId:snapshot.currentMatchId,restoreBackup}:incomingPayload({snapshot,catalog,current,changeCurrent,csv:batch.csv||importCsv,sessionId:session.id,myName});
    if(!backup&&batch.edits)payload.resultEdits=batch.edits;
    if(!backup&&pendingNotes.size)payload.matchNoteEdits=matchNoteEdits(originalNotes,pendingNotes,snapshot.matchNotes);
    const cipher=await seal(session.id,'in',session.key,JSON.stringify(payload),undefined,backup);
    if(link!==session) return;
    await api('/incoming',{method:'POST',body:JSON.stringify({cipher})});
    if(link!==session) return;
    sent=true;editPerson=null;editValue='';restoreBackup='';
    setNotice(backup?'Backup sent. Review and confirm it on your watch.':'Changes sent.');
  } catch(err){if(link===session)report(err);}
  finally {sending=false;if(link===session){renderDraft();renderPeople();renderResults(false);}}
}
$('add-result').addEventListener('click',()=>openEntry());
$('notes-cancel').addEventListener('click',()=>noteDialog.close());
noteDialog.addEventListener('close',()=>{noteMatchId=null;$('notes-form').reset();noteEvent.replaceChildren();showEventName();});
noteEvent.addEventListener('change',()=>{showEventName();if(eventName.required)eventName.focus();});
$('notes-form').addEventListener('submit',event=>{
  event.preventDefault();
  const id=noteMatchId;
  if(!snapshot||!originals.has(id)||sent||sending||Date.now()>=expiry)return;
  try {
    const newEvent=noteEvent.value==='new';
    const notes=normalizeMatchNotes({text:noteText.value,event:newEvent?eventName.value:noteEvent.value.slice(6)});
    if(newEvent&&!notes.event)throw Error('Enter an event name.');
    if(sameMatchNotes(notes,originalNotes.get(id)||EMPTY_MATCH_NOTES)) pendingNotes.delete(id);
    else pendingNotes.set(id,notes);
    noteDialog.close();refreshNoteResult(id);
  } catch(err){
    const message=$('notes-error');
    message.hidden=false;message.textContent=errorText(err);
  }
});
for(const b of document.querySelectorAll('[data-tab]')) b.addEventListener('click',()=>showTab(b.dataset.tab));
document.addEventListener('click',ev=>{
  const tools=$('journal-tools');if(tools?.open&&!tools.contains(ev.target))tools.open=false;
});
document.addEventListener('keydown',ev=>{
  const tools=$('journal-tools');
  if(ev.key==='Escape'&&tools?.open){tools.open=false;tools.querySelector('summary').focus();}
});
const wideFilters=matchMedia('(min-width:720px)');
function fitFilters(){const filters=$('result-filters');if(filters)filters.open=wideFilters.matches;}
fitFilters();wideFilters.addEventListener('change',fitFilters);
for(const id of ['sport-select','mode-select']) $(id).addEventListener('change',()=>{monthPage=0;renderResults();renderStats();});
for(const id of ['stats-event','stats-period']) $(id).addEventListener('change',()=>{monthPage=0;renderStats();});
$('month-metric').addEventListener('change',()=>{if(chartData)monthPage=renderMonthChart(chartData,monthPage);});
for(const [id,step] of [['older-months',1],['newer-months',-1]]) $(id).addEventListener('click',()=>{
  if(chartData)monthPage=renderMonthChart(chartData,monthPage+step);
});
for(const id of ['opponent-filter','role-filter','outcome-filter','event-filter','result-sort','from','to']) $(id).addEventListener('change',()=>{
  if(id==='opponent-filter') $('role-filter').value='all';
  renderResults();
});
for(const [id,step] of [['prev-results',-1],['next-results',1]]) $(id).addEventListener('click',()=>{
  resultPage+=step;renderResults(false);$('history-heading').focus({preventScroll:true});$('history-heading').scrollIntoView({block:'start'});
});
$('view-all-history').addEventListener('click',()=>showMatches());
$('reset-filter').addEventListener('click',()=>{
  $('mode-select').value='all';$('opponent-filter').value='*';$('role-filter').value='all';
  $('outcome-filter').value='all';$('event-filter').value='all';$('from').value='';$('to').value='';renderResults();renderStats();
});
$('played-recently').addEventListener('change',renderPeople);
$('show-removed').addEventListener('change',renderPeople);
$('player-search').addEventListener('input',renderPeople);
try {
  const saved=localStorage.getItem('keep-score-player-sort');
  const select=$('player-sort');
  if([...select.options].some(option=>option.value===saved)) select.value=saved;
} catch {}
$('player-sort').addEventListener('change',()=>{
  try {localStorage.setItem('keep-score-player-sort',$('player-sort').value);} catch {}
  renderPeople();
});
$('add-person').addEventListener('submit',ev=>{ev.preventDefault();if(sent||sending)return;tryAction(()=>{
  addName(catalog,$('new-name').value);$('new-name').value='';applied();$('new-name').focus();
});});
$('my-name').addEventListener('input',()=>{
  try{const value=$('my-name').value.trim();myName=value?name(value):'';invalidOwnName=false;
    $('my-initial').textContent=initials(myName)||'●';$('my-name').removeAttribute('aria-invalid');setNotice();
  }catch(err){invalidOwnName=true;$('my-name').setAttribute('aria-invalid','true');report(err);}
  renderDraft();
});
$('my-name').addEventListener('change',()=>{if(!invalidOwnName)renderResults(false);});
$('change-current').addEventListener('change',()=>{
  if(sent||sending)return;changeCurrent=$('change-current').checked;
  if(!changeCurrent) current=snapshot.currentOpponentId||'';fillPlayers();renderDraft();
});
$('current-opponent').addEventListener('change',()=>{if(changeCurrent&&!sent&&!sending){current=$('current-opponent').value;renderDraft();}});
$('download').addEventListener('click',()=>tryAction(()=>{
  const selected=visibleResults(contextRows(),filters()).map(exportNames);
  download(datedFile($('sport-select').value+'_results.csv'),writeCsv(selected));
}));
$('template').addEventListener('click',()=>download(datedFile('template.csv'),'\ufeff'+HEADER+'\r\n'));
$('csv-file').addEventListener('change',async()=>{
  const session=link,field=$('csv-file'),file=field.files[0];
  try {
    if(!file||!session)return;if(file.size>3*1024*1024)throw Error('csvSize');
    const text=await file.text();if(link!==session||field.files[0]!==file)return;
    const parsed=parseCsv(text);checkRetirementSupport(snapshot,parsed);
    if(!snapshot.supportsPickleball&&parsed.some(r=>rowSport(r)==='pickleball'))throw Error('pickle');
    if(!snapshot.supportsMultisport&&parsed.some(r=>r[0]==='3'))throw Error('multi');
    importCsv=text;importRows=parsed;renderImportGames();renderDraft();setNotice('Changes prepared for your watch.');
  }catch(err){if(link!==session||field.files[0]!==file)return;importCsv='';importRows=[];field.value='';renderImportGames();renderDraft();report(err);}
});
$('clear-import').addEventListener('click',()=>{importCsv='';importRows=[];$('csv-file').value='';renderImportGames();renderDraft();setNotice();});
$('send').addEventListener('click',()=>{
  if(!unfinishedRename()){sendIncoming();return;}
  showTab('opponents');$('player-search').value='';$('played-recently').checked=false;renderPeople();$('edit-player-name').focus();
});
$('download-backup').addEventListener('click',()=>tryAction(()=>{
  if(!snapshot?.fullBackup)throw Error('backup');
  download(datedFile('Backup.json'),snapshot.fullBackup,'application/json');setNotice('Complete backup downloaded.');
}));
$('backup-file').addEventListener('change',async()=>{
  const session=link,field=$('backup-file'),file=field.files[0];
  restoreBackup='';restoreDate=null;renderDraft();
  try{
    if(!session||!file)return;if(file.size>20*1024*1024)throw Error('backupSize');
    const backup=await validateBackup(await file.text());if(link!==session||field.files[0]!==file)return;
    restoreBackup=backup.text;restoreDate=backup.createdAt;renderDraft();setNotice();
  }catch(err){if(link===session)report(err);}
});
$('restore-send').addEventListener('click',()=>{if(snapshot?.supportsFullBackup&&restoreBackup)sendIncoming(true);});
async function initialize(){
  try {
    const p=new URLSearchParams(location.hash.slice(1)),focus=p.get('match');
    tabId=initialView(p.get('view'));const candidate={id:p.get('id'),token:p.get('p'),key:p.get('k')};
    history.replaceState(null,'',location.pathname);if(!candidate.id&&!candidate.token&&!candidate.key)return;
    if(!/^[a-f0-9]{32}$/.test(candidate.id)||!/^[-\w]{43}$/.test(candidate.token)||!/^[-\w]{43}$/.test(candidate.key))throw Error('link');
    if(!crypto.subtle)throw Error('crypto');link=candidate;setNotice('Opening encrypted transfer…');
    const data=await api('/outgoing');const incoming=JSON.parse(await open(link.id,'out',link.key,data.cipher));
    if(incoming.schema!==1||incoming.sessionId!==link.id||!Array.isArray(incoming.opponents)||incoming.opponents.length>1000||!Number.isFinite(data.expiresAt))throw Error('unsupported');
    const names=incoming.opponents.map(e=>({...e,name:name(e.name),archived:!!e.archived})),matches=parseCsv(incoming.csv);
    if(data.expiresAt<=Date.now()){expire();return;}
    originalNotes=notesFromSnapshot(incoming.matchNotes,new Set(matches.map(row=>row[1])));
    try {pointReplays=replaysFromSnapshot(incoming.pointReplay,matches);} catch {pointReplays=new Map();}
    matchVitals=vitalsFromSnapshot(incoming.matchVitals,matches,incoming.vitalChartConsent===true);
    delete incoming.vitalChartConsent;
    delete incoming.matchVitals;
    for(const row of matches)originals.set(row[1],row);
    snapshot=incoming;expiry=data.expiresAt;catalog=names;rows=matches;refreshPlayerIndexes();current=snapshot.currentOpponentId||'';
    myName=snapshot.myName||'';$('my-name').value=myName;$('my-initial').textContent=initials(myName)||'●';
    $('your-name-section').hidden=!snapshot.supportsYourName;$('backup-tab').hidden=!snapshot.supportsFullBackup;
    $('download-backup').disabled=!snapshot.fullBackup;$('workspace').hidden=false;$('expiry').hidden=false;
    setTimeout(expire,Math.max(0,expiry-Date.now()));setNotice();renderLanguage();
    if(focus&&rows.some(r=>r[1]===focus)) {$('sport-select').value=rowSport(rows.find(r=>r[1]===focus));renderStats();showMatches('*','all',focus);}
    requestAnimationFrame(()=>confirmPhoneLinkOpen({
      currentLink:()=>link&&snapshot&&!$('workspace').hidden?{id:link.id,token:link.token,expiresAt:expiry}:null,
      isVisible:()=>document.visibilityState==='visible',
      usesPreview:/^\/__transfer-preview(?:\/|$)/.test(location.pathname),
      topLevel:window.top===window,
      document,fetch,
    }));
  }catch(err){report(err);}
}
mountLanguage($('language-control'),renderLanguage);
renderLanguage();
initialize();
