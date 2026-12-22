/** In-flow, native keyboard/touch help disclosure. Never use for required actions or warnings. */
export function contextHelp(title,label,paragraphs,{open=false,className=''}={}){
  const doc=title.ownerDocument||document;
  const make=(tag,cls,text)=>{const el=doc.createElement(tag);if(cls)el.className=cls;if(text!==undefined)el.textContent=text;return el;};
  const header=make('div','context-help-header');
  title.classList.add('context-help-title');
  const help=make('details',['context-help',className].filter(Boolean).join(' '));
  const summary=make('summary','','?');
  summary.setAttribute('aria-label',label);
  summary.setAttribute('title',label);
  const body=make('div','context-help-body');
  for(const paragraph of paragraphs)body.append(typeof paragraph==='string'?make('p','',paragraph):paragraph);
  help.append(summary,body);help.open=Boolean(open);
  header.append(title,help);
  return header;
}
