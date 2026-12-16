import {journalAction} from './journal-icons.mjs?v=1';
import {downloadHeadToHeadCard,downloadResultCard,shareResultCard} from './result-card.mjs?v=6';
import {rowSport,rowMode,rowRules,scorePairs,finalScore,details,SPORTS,sportMarkup} from './sports.mjs?v=0.16.3';
import {localDate,rowWinner,statistics} from './interchange.mjs?v=0.16.0';
import {byPlayer,matchInsights,matchesPerson,newest,matchDuration,monthlyStatistics,opponentTrend} from './transfer-state.mjs?v=10';
import {tx,modeText,sportText,durationText,errorText,momentText,outcomeText} from './transfer-copy.mjs?v=16';
import {language} from './locale.mjs';
import {mountOpponentFilter} from './phone-opponent-filter.mjs?v=1';
export {newest};
const $=id=>document.getElementById(id);
export function node(tag,text,className) {
  const el=document.createElement(tag);
  if(text!==undefined) el.textContent=text;
  if(className) el.className=className;
  return el;
}
const record=s=>tx('{0} won · {1} lost',s.won,s.lost);
export const shortRecord=s=>[tx('{0} matches',s.played),record(s),s.winRate===null?'':s.winRate+'%'].filter(Boolean).join(' · ');
export function orderedSports(ids=SPORTS) {
  return [...ids].sort((a,b)=>sportText(a).localeCompare(sportText(b),language()));
}
function sportMark(sport) {
  const el=node('span',undefined,'sport-mark');el.dataset.sport=sport;el.innerHTML=sportMarkup(sport);el.setAttribute('aria-hidden','true');return el;
}
function statRow(parent,label,value) {
  const el=node('div');el.append(node('dt',label),node('dd',value));parent.append(el);
}
export function pointSummary(rows,totals) {
  const hasPoints=rows.some(row=>details(row).some(([points])=>points>=0));
  if(!hasPoints) return {value:'—',note:tx('Not recorded'),known:false};
  const value=totals.pointsFor+' – '+totals.pointsAgainst;
  const note=totals.unknownPointMatches?tx('Unknown points omitted in {0} matches.',totals.unknownPointMatches):'';
  return {value,note,known:true};
}
function playerLine(name,score,won) {
  const line=node('span',undefined,'competitor'+(won?' winner':''));
  line.append(node('span',name),node('b',score));return line;
}
function tennisPoints(a,b) { return a>=3&&b>=3?(a>b?'AD':'40'):['0','15','30','40'][Math.min(a,3)]; }
export function resultCard(row,opponent,myName=tx('Me')) {
  const rules=rowRules(row),gameDetails=details(row),pairs=scorePairs(row).filter(Boolean);
  const mine=rules.doubles?myName+' + '+(row[33]||tx('Partner')):myName;
  const other=rules.doubles?opponent+' + '+(row[35]||tx('Opponent 2')):opponent;
  const won=rowWinner(row)===0;
  const card=node('details',undefined,'result');card.dataset.matchId=row[1];
  if(!won) card.classList.add('lost');
  const summary=node('summary',undefined,'result-summary');
  const meta=node('span',undefined,'match-meta'),date=node('time',momentText(row));
  date.dateTime=row[7]||row[2];
  meta.append(node('span',sportText(rules.sport)+' · '+modeText(rowMode(row)),'match-sport'),date);
  const duration=matchDuration(row);
  let shownDuration=tx('Not recorded');
  if(duration) {
    const seconds=Math.floor(duration.milliseconds/1000);
    shownDuration=durationText(seconds)+(duration.outlier?' · '+tx('Time outlier'):'');
    const time=node('time',tx('Duration')+' · '+shownDuration,'match-duration');
    time.dateTime='PT'+seconds+'S';
    time.classList.toggle('duration-outlier',duration.outlier);
    meta.append(time);
  }
  const teams=node('span',undefined,'match-teams');
  teams.append(playerLine(mine,row[11],won),playerLine(other,row[12],!won));
  const badge=node('span',undefined,'outcome');
  const mark=node('span',won?'✓':'×','outcome-icon');mark.setAttribute('aria-hidden','true');
  badge.append(mark,node('span',tx(won?'Won':'Lost')));
  if(row[23])meta.append(node('span',tx(row[23]==='me'?'You retired':'Opponent retired'),'match-retirement'));
  summary.append(badge,meta,teams);
  card.append(summary);
  const detail=node('div',undefined,'result-detail');
  const sheet=node('table',undefined,'score-sheet');
  sheet.append(node('caption',tx(rules.nested?'Set scores':'Game scores')));
  const head=sheet.createTHead().insertRow(),body=sheet.createTBody();
  for(const title of [tx(rules.nested?'Set':'Game'),mine,other]){
    const cell=node('th',title);cell.scope='col';head.append(cell);
  }
  pairs.forEach(([a,b],i)=>{
    const tie=rules.finalTie&&i===Number(row[6])-1;
    const complete=finalScore(rules,tie,a,b),line=body.insertRow();
    const period=node('th',tie?tx('Match tie-break'):String(i+1));period.scope='row';line.append(period);
    for(const [value,opposing] of [[a,b],[b,a]]){
      const cell=line.insertCell();
      const winner=complete&&value>opposing;
      cell.append(node(winner?'strong':'span',value));
      if(winner) cell.append(node('span',' '+tx('Won'),'sr-only'));
    }
    const more=[];
    if(gameDetails[i][2]>=0) more.push('TB '+gameDetails[i][2]+' – '+gameDetails[i][3]);
    if(!complete) {
      more.push(tx('Unfinished'));
      if(gameDetails[i][4]>=0) {
        const x=gameDetails[i][4],y=gameDetails[i][5];
        const score=a===6&&b===6?x+' – '+y:tennisPoints(x,y)+' – '+tennisPoints(y,x);
        more.push(tx('Points')+' '+score);
      }
    }
    if(more.length) {
      const notes=body.insertRow();notes.className='score-note';
      const cell=notes.insertCell();cell.colSpan=3;cell.textContent=more.join(' · ');
    }
  });
  if(pairs.length) detail.append(sheet);
  const times=node('dl',undefined,'timing');
  statRow(times,tx('Start'),momentText(row,7,'required'));statRow(times,tx('End'),momentText(row,8,'required'));
  const actions=node('div',undefined,'result-actions');detail.append(actions);
  const extra=node('details',undefined,'result-extra');
  extra.append(journalAction(node('summary'),tx('Details & sharing'),'folder'),
    node('p',tx('Best of {0}',row[6])+' · '+tx('Match {0}',row[3]),'muted'),times);
  const sharing=node('div',undefined,'actions result-sharing');
  for(const [title,action] of [['Download result card',downloadResultCard],['Share result card',shareResultCard]]) {
    const b=journalAction(node('button',undefined,'secondary'),tx(title),title.startsWith('Download')?'download':'share');
    b.addEventListener('click',async()=>{b.disabled=true;try{await action(row,opponent,myName);}catch(e){if(e.name!=='AbortError')alert(errorText('image'));}finally{b.disabled=false;}});
    sharing.append(b);
  }
  extra.append(sharing);detail.append(extra);card.append(detail);return card;
}
function metric(parent,title,value,note) {
  const article=node('article',undefined,'metric');
  article.append(node('h4',title),node('strong',value));if(note)article.append(node('p',note));parent.append(article);
}
function balanceRing(parent,{title,own,opposing,counts,note}) {
  const metric=node('article',undefined,'metric balance-metric');
  const ring=node('div',undefined,'balance-ring');
  const share=own+opposing>0?100*own/(own+opposing):null;
  if(share!==null) {
    ring.classList.add('has-balance');
    ring.style.setProperty('--share',share+'%');
  }
  ring.append(node('strong',share===null?'—':Math.round(share)+'%'));
  metric.append(node('h4',title),ring,node('p',counts,'balance-counts'));
  if(note) metric.append(node('p',note));
  parent.append(metric);
}
function balanceMetrics(rows,totals,sport) {
  const metrics=[{title:tx('{0} matches',totals.played),own:totals.won,opposing:totals.lost,counts:record(totals)}];
  if(sport==='all') return metrics;
  const nested=sport==='tennis'||sport==='padel';
  const score=(title,own,opposing)=>({title:tx(title),own,opposing,
    counts:tx('{0} won · {1} lost',own,opposing)});
  metrics.push(score(nested?'Sets':'Games',totals.setsFor,totals.setsAgainst));
  if(nested) metrics.push(score('Games',totals.gamesFor,totals.gamesAgainst));
  const points=pointSummary(rows,totals);
  metrics.push({title:tx('Points'),own:totals.pointsFor,opposing:totals.pointsAgainst,
    counts:points.known?points.value:points.note,note:points.known?(points.note||tx('For · against')):''});
  return metrics;
}
function winLossBar({won,played}) {
  const bar=node('progress',undefined,'win-loss-bar');
  bar.max=played;
  bar.value=won;
  bar.setAttribute('aria-hidden','true');
  return bar;
}
function rateValue(rate,balance=null) {
  const value=node('span',undefined,'record-value');
  value.append(node('b',rate===null?'—':rate+'%'));
  if(balance) value.append(winLossBar(balance));
  else if(rate!==null){
    const bar=node('progress');bar.max=100;bar.value=rate;bar.setAttribute('aria-hidden','true');value.append(bar);
  }
  return value;
}
function comparisonRow(list,label,summary) {
  const row=node('div',undefined,'record-row');
  const title=node('span',undefined,'record-label');
  title.append(node('strong',label),node('small',record(summary)));
  row.append(title,rateValue(summary.winRate,summary));
  list.append(row);
}
function monthLabel(month,format) {
  const date=new Date(0);
  date.setUTCFullYear(Math.floor(month/12),month%12,1);
  return format.format(date);
}
function recordedDateRange(meetings) {
  const ordered=newest(meetings);
  const dateFormat=new Intl.DateTimeFormat(language(),{dateStyle:'medium',timeZone:'UTC'});
  const date=row=>new Date(localDate(row)+'T00:00:00Z');
  return dateFormat.formatRange(date(ordered.at(-1)),date(ordered[0]));
}
function renderHeadToHead(meetings,totals,{sport,mode='all',opponent,ownerName,recentOnly,eventFiltered,partial,showBalanceRings=true}) {
  const panel=node('div',undefined,'head-to-head');
  const metrics=balanceMetrics(meetings,totals,sport);
  if(showBalanceRings) {
    const chart=node('div',undefined,'metric-grid');
    for(const metric of metrics) balanceRing(chart,metric);
    panel.append(chart);
  }
  const comparison=opponentTrend(meetings);
  let trendText=tx('Compare recent form after four meetings.');
  const trendRows=[];
  if(comparison) {
    const {size,previous,recent}=comparison;
    const delta=recent.winRate-previous.winRate;
    trendText=tx(delta>0?'Win rate up':delta<0?'Win rate down':'Win rate unchanged')
      +' · '+previous.winRate+'% → '+recent.winRate+'%';
    trendRows.push([tx('Previous {0} meetings',size),previous],[tx('Latest {0} meetings',size),recent]);
  }
  const format=new Intl.DateTimeFormat(language(),{month:'short',year:'numeric',timeZone:'UTC'});
  const months=[...monthlyStatistics(meetings).records].sort(([a],[b])=>b-a)
    .map(([month,summary])=>[monthLabel(month,format),summary]);
  const download=journalAction(node('button',undefined,'secondary'),tx('Download head-to-head card'),'download');
  download.type='button';
  const status=node('p','','muted');
  status.setAttribute('role','status');
  download.addEventListener('click',async()=>{
    download.disabled=true;status.textContent='';
    try {
      const filters=[recentOnly&&tx('Last 30 days'),eventFiltered&&tx('Event filter applied'),
        partial&&tx('Partial history')].filter(Boolean).join(' · ');
      const scope=[sportText(sport)+' · '+(mode==='all'?tx('All modes'):modeText(mode)),
        recordedDateRange(meetings),filters].filter(Boolean);
      await downloadHeadToHeadCard({names:[ownerName(),opponent],scope,metrics,trendText,trendRows,months});
    } catch {
      status.textContent=errorText('image');
    } finally {
      download.disabled=false;
    }
  });
  panel.append(download,status,node('h4',tx('Recent win rate')),node('p',trendText,comparison?'trend-summary':'muted'));
  for(const [label,summary] of trendRows) comparisonRow(panel,label,summary);
  panel.append(node('h4',tx('Month by month')));
  const list=node('div',undefined,'opponent-months');
  panel.append(list);
  const pages=Math.ceil(months.length/MONTHS_PER_PAGE);
  let page=0, older, newer;
  function showMonths() {
    list.replaceChildren();
    for(const [label,summary] of months.slice(page*MONTHS_PER_PAGE,(page+1)*MONTHS_PER_PAGE))
      comparisonRow(list,label,summary);
    if(older) {
      older.disabled=page+1===pages;
      newer.disabled=page===0;
    }
  }
  if(pages>1) {
    older=node('button',tx('Older'),'secondary');
    newer=node('button',tx('Newer'),'secondary');
    older.addEventListener('click',()=>{page++;showMonths();});
    newer.addEventListener('click',()=>{page--;showMonths();});
    const controls=node('div',undefined,'pagination');
    list.after(controls);
    controls.append(older,newer);
  }
  showMonths();
  return panel;
}
export function playerHeadToHead(summary,loadMeetings,options) {
  const disclosure=node('details',undefined,'person-head-to-head');
  const heading=node('summary',undefined,'record-row');
  const label=node('span',undefined,'record-label');
  const counts=node('small');
  counts.append(node('span',tx('{0} matches',summary.played)+' · ','head-to-head-match-count'),record(summary));
  label.append(node('strong',tx('Head-to-head')),counts);
  heading.append(label,rateValue(summary.winRate,summary));
  disclosure.append(heading);
  disclosure.addEventListener('toggle',()=>{
    if(disclosure.open&&disclosure.children.length===1)
      disclosure.append(renderHeadToHead(loadMeetings(),summary,{...options,sport:'all',showBalanceRings:false}));
  });
  return disclosure;
}
function recordButton(parent,title,sub,rate,action,icon=null) {
  const b=node('button',undefined,'record-row');
  const label=node('span',undefined,'record-label');label.append(node('strong',title),node('small',sub));
  if(icon) b.append(icon);
  b.append(label,rateValue(rate));b.addEventListener('click',action);parent.append(b);
}
function renderPlayers(rows,catalog,role,onPlayer,options) {
  const selectedSport=options.sport;
  const list=$(role==='partner'?'partner-balances':'opponent-balances');
  const openIds=new Set([...list.querySelectorAll('details.player-record[open]')].map(entry=>entry.dataset.playerId));
  const records=[];
  list.replaceChildren();
  const display=entry=>catalog.get(entry.id)?.name||entry.fallback||tx('Unnamed');
  const groups=byPlayer(rows,role).sort((a,b)=>b.played-a.played||display(a).localeCompare(display(b),language()));
  for(const g of groups) {
    const acrossSports=selectedSport==='all';
    const score=acrossSports?'':tx(['tennis','padel'].includes(selectedSport)?'Sets':'Games')+' '+g.setsFor+'–'+g.setsAgainst;
    const disclosure=node('details',undefined,'player-record'),summary=node('summary',undefined,'record-row');
    const label=node('span',undefined,'record-label'),opponent=display(g);
    label.append(node('strong',opponent),node('small',[record(g),score].filter(Boolean).join(' · ')));
    const direct=role==='opponent'&&Boolean(g.id);
    const indicator=rateValue(g.winRate,direct?g:null);
    if(direct&&g.won!==g.lost)indicator.dataset.outcome=g.won>g.lost?'won':'lost';
    summary.append(label,indicator);
    disclosure.append(summary);
    if(role==='opponent'){
      disclosure.dataset.playerId=g.id;
      records.push({id:g.id,name:opponent,played:g.played,winRate:g.winRate,node:disclosure});
    }else list.append(disclosure);
    disclosure.addEventListener('toggle',()=>{
      if(!disclosure.open||disclosure.children.length>1) return;
      const meetings=rows.filter(r=>matchesPerson(r,g.id,role));
      const last=newest(meetings)[0],insights=matchInsights(meetings);
      const detail=node('div',undefined,'player-detail'),table=node('dl',undefined,'timing');
      statRow(table,tx('Last meeting'),momentText(last)+' · '+outcomeText(last)+' · '+last[11]+'–'+last[12]);
      if(acrossSports) {
        for(const sport of orderedSports(new Set(meetings.map(rowSport)))) statRow(table,sportText(sport),record(statistics(meetings.filter(r=>rowSport(r)===sport))));
      } else if(!direct) {
        const points=pointSummary(meetings,g);
        statRow(table,tx('Points'),[points.value,points.note].filter(Boolean).join(' · '));
      }
      statRow(table,tx('Current streak'),insights.current+' · '+tx(insights.last===0?'Consecutive wins':'Consecutive losses'));
      if(insights.timed)statRow(table,tx('Average duration'),durationText(insights.averageSeconds)+' · '+tx('{0} timed matches',insights.timed));
      const browse=node('button',tx('See match history'),'secondary');browse.addEventListener('click',()=>onPlayer(g.id,role));
      detail.append(table);
      if(direct) detail.append(renderHeadToHead(meetings,g,{...options,opponent}));
      detail.append(browse);disclosure.append(detail);
    });
  }
  if(role==='opponent'&&records.length)mountOpponentFilter(list,records,openIds);
  if(!groups.length) list.append(node('p',tx(role==='partner'?'No named partners in this selection.':'No matches in this selection.'),'muted'));
}
export function renderSquashTime({timed,totalSeconds,outliers},matchCount) {
  $('squash-time').textContent=totalSeconds===null?tx(outliers?'No usable durations':'Not recorded'):durationText(totalSeconds);
  const coverage=tx('{0} of {1} squash matches count toward this total.',timed,matchCount);
  $('squash-time-coverage').textContent=outliers?coverage+' '+tx('Unusually long durations excluded ({0}).',outliers):coverage;
}

const MONTHS_PER_PAGE=12;
const EMPTY_MONTH={played:0,won:0,lost:0,winRate:null,totalSeconds:null,averageSeconds:null};
export function renderMonthChart({records,first,last},page) {
  const chart=$('month-chart'),metric=$('month-metric').value;
  const isDuration=metric==='totalSeconds'||metric==='averageSeconds';
  const empty=!records.size;
  chart.replaceChildren();
  chart.hidden=empty;
  $('month-chart-empty').hidden=!empty;
  $('month-metric-field').hidden=empty;
  $('month-chart-time-note').hidden=empty||!isDuration;
  const pages=empty?0:Math.ceil((last-first+1)/MONTHS_PER_PAGE);
  $('month-pages').hidden=pages<=1;
  if(empty) return 0;

  page=Math.min(pages-1,Math.max(0,page));
  const end=last-page*MONTHS_PER_PAGE;
  const start=Math.max(first,end-MONTHS_PER_PAGE+1);
  const max=metric==='winRate'?100:Math.max(1,...Array.from(records.values(),record=>record[metric]??0));
  const dateFormat=new Intl.DateTimeFormat(language(),{month:'short',year:'numeric',timeZone:'UTC'});
  const numberFormat=new Intl.NumberFormat(language(),metric==='winRate'?{style:'percent'}:{});
  for(let month=start;month<=end;month++) {
    const row=node('div'),values=node('dd');
    const value=(records.get(month)||EMPTY_MONTH)[metric];
    const bar=node('progress');bar.max=max;bar.value=value??0;bar.setAttribute('aria-hidden','true');
    const label=node('span');
    if(value===null) {
      const dash=node('span','—');dash.setAttribute('aria-hidden','true');
      label.append(dash,node('span',tx('Not recorded'),'sr-only'));
    } else {
      label.textContent=isDuration?durationText(value):numberFormat.format(metric==='winRate'?value/100:value);
    }
    values.append(bar,label);
    row.append(node('dt',monthLabel(month,dateFormat)),values);chart.append(row);
  }
  $('month-page').textContent=tx('Page {0} of {1}',pages-page,pages);
  $('newer-months').disabled=page===0;
  $('older-months').disabled=page===pages-1;
  return page;
}

export function renderStatistics({rows,rowsBySport,catalog,selectedSport,scopeCount,includedCount,totalResults,comparisonOptions,onPlayer,onMatch,onSport}) {
  const summary=$('overall-summary'),overall=statistics(rows),nested=['tennis','padel'].includes(selectedSport);
  $('stats-title').textContent=sportText(selectedSport)+' · '+tx('Your record');
  const acrossSports=selectedSport==='all';
  const scope=[rows.length===scopeCount?
    tx(acrossSports?'All transferred matches for the selected mode across every sport.':'All transferred matches for the selected sport and mode.'):
    tx('{0} of {1} matches',rows.length,scopeCount)];
  const partial=Number.isInteger(totalResults)&&includedCount<totalResults;
  if(partial) scope.push(tx('This transfer contains {0} of {1} saved matches. Open a full results link on the watch for your whole history.',includedCount,totalResults));
  $('statistics-scope').textContent=scope.join(' ');summary.replaceChildren();
  for(const metric of balanceMetrics(rows,overall,selectedSport)) balanceRing(summary,metric);

  const recent=$('recent-form');recent.replaceChildren();
  for(const r of newest(rows).slice(0,12).reverse()) {
    const won=rowWinner(r)===0, b=node('button',tx(won?'W':'L'),won?'win':'loss');
    const opponent=catalog.get(r[4])?.name||r[5]||tx('Unnamed');
    b.title=tx('{0} against {1}',outcomeText(r),opponent)+' · '+momentText(r);
    b.setAttribute('aria-label',b.title);b.addEventListener('click',()=>onMatch(r[1]));recent.append(b);
  }
  if(!rows.length) recent.append(node('p',tx('No matches in this selection.'),'muted'));
  const insights=$('match-insights');insights.replaceChildren();
  if(rows.length) {
    const s=matchInsights(rows);
    metric(insights,tx('Current streak'),s.current,tx(s.last===0?'Consecutive wins':'Consecutive losses'));
    metric(insights,tx('Longest win streak'),s.best,tx('Consecutive wins'));
    if(s.deciding) metric(insights,tx(acrossSports?'Deciding matches won':nested?'Deciding sets won':'Deciding games won'),s.decidingWon+' / '+s.deciding,tx('Went the full distance'));
    if(s.timed) metric(insights,tx('Average duration'),durationText(s.averageSeconds),tx('{0} timed matches',s.timed));
  }
  const sportList=$('sport-records');sportList.replaceChildren();
  for(const sport of orderedSports(new Set(rowsBySport.map(rowSport)))) {
    const stat=statistics(rowsBySport.filter(r=>rowSport(r)===sport));
    recordButton(sportList,sportText(sport),tx('{0} matches',stat.played)+' · '+record(stat),stat.winRate,()=>onSport(sport),sportMark(sport));
  }
  if(!rowsBySport.length) sportList.append(node('p',tx('No matches in this selection.'),'muted'));
  const options={...comparisonOptions,sport:selectedSport,partial};
  renderPlayers(rows,catalog,'opponent',onPlayer,options);
  renderPlayers(rows,catalog,'partner',onPlayer,options);
}
