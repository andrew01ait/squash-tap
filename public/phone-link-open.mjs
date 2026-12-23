/** A confirmed open is counted only by the existing authorized relay. */
export function confirmPhoneLinkOpen({currentLink,isVisible,usesPreview,topLevel,document,fetch,now=Date.now}) {
  if(!topLevel||usesPreview)return;
  let sent=false;
  const report=()=>{
    if(sent||!isVisible())return;
    const link=currentLink();
    document.removeEventListener('visibilitychange',report);
    if(!link||link.expiresAt<=now())return;
    sent=true;
    // The existing relay validates its ordinary guest credential. No body,
    // referrer, key or transfer payload is included in this confirmation.
    void fetch('/api/transfer/'+link.id+'/opened',{
      method:'POST',credentials:'omit',cache:'no-store',keepalive:true,
      referrerPolicy:'no-referrer',headers:{Authorization:'Bearer '+link.token},
    }).catch(()=>{});
  };
  if(isVisible())report();
  else document.addEventListener('visibilitychange',report);
}
