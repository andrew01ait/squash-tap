/** Keep both source URLs stable; each release has a fixed public source snapshot branch. */
const BASE='https://github.com/andrew01ait/squash-tap/archive/refs/heads/';
export function sourceDownloadAlias(request,releaseProperties){
  const url=new URL(request.url);
  if(!['/KeepScore-source.zip','/SquashTap-source.zip'].includes(url.pathname)||!['GET','HEAD'].includes(request.method))return null;
  const version=/^versionName=(\d+\.\d+\.\d+)$/m.exec(releaseProperties||'')?.[1];
  if(!version)return new Response('Source archive unavailable',{status:503,headers:{'Cache-Control':'no-store'}});
  // Re-evaluate the current release on every visit; never forward client queries to GitHub.
  return new Response(null,{status:302,headers:{Location:BASE+'source-'+version+'.zip','Cache-Control':'no-store','Referrer-Policy':'no-referrer'}});
}
