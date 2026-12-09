const paths={
  history:'M3 11a9 9 0 1 1 2 6M3 7v4h4m5-4v5l3 2',
  chart:'M4 20h16M7 16v-4m5 4V8m5 8V4',
  people:'M16 21v-2a3 3 0 0 0-3-3H7a3 3 0 0 0-3 3v2m6-9a4 4 0 1 0 0-8 4 4 0 0 0 0 8m8 4a3 3 0 0 1 3 3v2m-3-16a4 4 0 0 1 0 7',
  folder:'M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2Z',
  add:'M12 5v14M5 12h14',
  edit:'M4 20l4-1L20 7l-4-4L4 15Zm10-15 4 4',
  note:'M6 3h8l4 4v14H6ZM14 3v5h4M9 12h6m-6 4h6',
  download:'M12 3v12m-5-5 5 5 5-5M4 16v4h16v-4',
  share:'M12 15V3m-4 4 4-4 4 4M6 12H4v8h16v-8h-2',
  upload:'M12 15V3m-5 5 5-5 5 5M4 16v4h16v-4',
  save:'m5 12 4 4L19 6',
  close:'m6 6 12 12M18 6 6 18',
  reset:'M4 10a8 8 0 1 1 1 7M4 5v5h5',
  shield:'M12 22c5-3 8-6 8-11V6l-8-4-8 4v5c0 5 3 8 8 11Zm-3-11 2 2 4-4',
  previous:'m14 6-6 6 6 6',
  next:'m10 6 6 6-6 6',
};
const ns='http://www.w3.org/2000/svg';

export function journalAction(control,label,kind) {
  const d=paths[kind];
  if(!d){control.textContent=label;return control;}
  const icon=document.createElementNS(ns,'svg'), path=document.createElementNS(ns,'path');
  icon.setAttribute('viewBox','0 0 24 24');
  icon.setAttribute('aria-hidden','true');
  icon.setAttribute('focusable','false');
  icon.setAttribute('class','journal-icon');
  path.setAttribute('d',d);icon.append(path);
  const text=document.createElement('span');text.className='journal-action-label';text.textContent=label;
  control.classList.add('journal-icon-action');
  control.replaceChildren(icon,text);
  return control;
}

export const journalIconFor={
  'Results':'history','Statistics':'chart','Players':'people','Files':'folder','Import CSV':'upload',
  'Backup':'shield','Reset all filters':'reset','Add result':'add','Add player':'add',
  'Download filtered CSV':'download','Download empty template':'download','Download backup':'download',
  'See match history':'history','Send changes':'upload','Send restore to watch':'upload',
  'Cancel':'close','Remove file':'close','Stage result':'save','Stage match notes':'save',
  'Edit':'edit','Restore player':'reset',
};
