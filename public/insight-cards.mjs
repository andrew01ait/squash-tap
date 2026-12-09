export function item(tag,text='',className=''){
  const node=document.createElement(tag);node.textContent=text;
  if(className)node.className=className;
  return node;
}
export function shareBar(value,kind='positive'){
  if(!Number.isFinite(value))return item('span','—','stats-bar-empty');
  const meter=item('meter','','stats-bar');meter.min=0;meter.max=100;
  meter.value=Math.min(100,Math.max(0,value));meter.dataset.kind=kind;
  meter.setAttribute('aria-hidden','true');
  return meter;
}
export function chartRow(label,share,detail='',kind='positive'){
  const row=item('div','','stats-chart-row');
  const top=item('div','','stats-chart-label');
  top.append(item('span',label),item('strong',Number.isFinite(share)?Math.round(share)+'%':'—'));
  row.append(top,shareBar(share,kind));
  if(detail)row.append(item('small',detail,'stats-subline'));
  return row;
}
export function preview(summary,caption,...values){
  const element=item('div','','stats-preview');
  if(caption)element.append(item('span',caption,'stats-caption'));
  const bars=item('div','','stats-preview-bars');
  for(const [index,value] of values.entries())if(Number.isFinite(value))bars.append(shareBar(value,index?'previous':'positive'));
  if(bars.children.length)element.append(bars);
  summary.querySelector('.stats-preview')?.remove();
  summary.append(element);
}
export function disclosure(id,title,short=title){
  const card=item('details','','stats-disclosure');
  card.id=id;card.dataset.statsShort=short;
  const summary=item('summary');
  summary.append(item('span',title,'stats-card-title'));
  const content=item('div','','stats-disclosure-body');
  card.append(summary,content);
  return {card,summary,content};
}
