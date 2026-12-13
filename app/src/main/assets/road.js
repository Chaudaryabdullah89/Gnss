/*road:start*/
// Road alignments for SurveyX GNSS: horizontal (straights and circular curves), vertical (grades and
// parabolic curves), chainage and offset of any point, and the point at a chainage and offset.
// Pure functions. index.html carries an exact copy between the road:start and road:end marks.
// Coordinates are grid eastings/northings in metres; offsets are positive to the RIGHT of the direction of increasing chainage.
const roadAz=(a,b)=>Math.atan2(b[0]-a[0],b[1]-a[1]); // bearing from north, clockwise, radians
const roadNorm=a=>{while(a<=-Math.PI)a+=2*Math.PI;while(a>Math.PI)a-=2*Math.PI;return a};

/** From an IP table: start, intersection points with a radius each (0 = a plain angle), end */
function roadFromIPs(ips,startCh=0){if(!Array.isArray(ips)||ips.length<2)throw Error('An alignment needs at least a start and an end point');for(const p of ips)if(!Number.isFinite(p.e)||!Number.isFinite(p.n)||!(p.r===undefined||p.r===null||(Number.isFinite(p.r)&&p.r>=0)))throw Error('Every IP needs an easting, a northing and a radius of 0 or more');
 const P=ips.map(p=>[p.e,p.n]),el=[],warnings=[];let cur=P[0],ch=startCh;const tangents=[];
 for(let i=1;i<P.length-1;i++){const r=+ips[i].r||0,az1=roadAz(P[i-1],P[i]),az2=roadAz(P[i],P[i+1]),d=roadNorm(az2-az1);if(Math.hypot(P[i][0]-P[i-1][0],P[i][1]-P[i-1][1])<1e-6)throw Error('IP '+i+' is on the point before it');tangents[i]=r>0&&Math.abs(d)>1e-9?r*Math.tan(Math.abs(d)/2):0}
 for(let i=1;i<P.length;i++){const len=Math.hypot(P[i][0]-P[i-1][0],P[i][1]-P[i-1][1]);if(len<1e-6)throw Error('IP '+i+' is on the point before it');if((tangents[i-1]||0)+(tangents[i]||0)>len+1e-6)warnings.push(`The curves at IP ${i-1} and IP ${i} overlap: their tangents (${((tangents[i-1]||0)+(tangents[i]||0)).toFixed(2)} m) are longer than the straight between them (${len.toFixed(2)} m). Use smaller radii.`)}
 for(let i=1;i<P.length;i++){const last=i===P.length-1;const az=roadAz(P[i-1],P[i]);const u=[Math.sin(az),Math.cos(az)];const T=last?0:tangents[i];const tc=[P[i][0]-u[0]*T,P[i][1]-u[1]*T];
  const ll=Math.hypot(tc[0]-cur[0],tc[1]-cur[1]);if(ll>1e-9){el.push({t:'L',a:cur,b:tc,az,len:ll,ch0:ch});ch+=ll}
  if(!last&&T>0){const r=+ips[i].r,az2=roadAz(P[i],P[i+1]),d=roadNorm(az2-az),dir=d>0?-1:1; // turning right (clockwise): dir -1
   const v=[Math.sin(az2),Math.cos(az2)],ct=[P[i][0]+v[0]*T,P[i][1]+v[1]*T];const nrm=dir===1?[-u[1],u[0]]:[u[1],-u[0]]; // left normal for a left turn
   const c=[tc[0]+nrm[0]*r,tc[1]+nrm[1]*r],len=r*Math.abs(d);el.push({t:'A',a:tc,b:ct,c,r,dir,len,ch0:ch,az0:az,az1:az2,ip:i});ch+=len;cur=ct}
  else cur=last?P[i]:tc}
 return roadFinish(el,startCh,warnings)}

/** From a polyline (CAD), each vertex [e, n, bulge]: a bulge is an arc to the next vertex (DXF convention, positive = counter-clockwise) */
function roadFromPolyline(verts,startCh=0){if(!Array.isArray(verts)||verts.length<2)throw Error('The polyline needs at least two points');const el=[];let ch=startCh;
 for(let i=0;i+1<verts.length;i++){const a=[verts[i][0],verts[i][1]],b=[verts[i+1][0],verts[i+1][1]],bu=+verts[i][2]||0,chord=Math.hypot(b[0]-a[0],b[1]-a[1]);if(chord<1e-9)continue;
  if(Math.abs(bu)<1e-9){const az=roadAz(a,b);el.push({t:'L',a,b,az,len:chord,ch0:ch});ch+=chord;continue}
  const th=4*Math.atan(Math.abs(bu)),r=chord/(2*Math.sin(th/2)),dir=bu>0?1:-1,mid=[(a[0]+b[0])/2,(a[1]+b[1])/2],h=r*Math.abs(Math.cos(th/2)),azc=roadAz(a,b),u=[Math.sin(azc),Math.cos(azc)],left=[-u[1],u[0]];
  // centre: on the left of the chord for a counter-clockwise arc under 180°, on the right otherwise
  const side=(dir===1)===(th<Math.PI)?1:-1,c=[mid[0]+left[0]*h*side,mid[1]+left[1]*h*side];const az0=azc+dir*th/2,az1=azc-dir*th/2;const len=r*th;el.push({t:'A',a,b,c,r,dir:dir===1?1:-1,len,ch0:ch,az0:roadNorm(az0),az1:roadNorm(az1)});ch+=len}
 return roadFinish(el,startCh,[])}
// note on dir: +1 = turning left (counter-clockwise in E/N), -1 = turning right

function roadFinish(el,startCh,warnings){if(!el.length)throw Error('The alignment has no length');const length=el.reduce((s,e)=>s+e.len,0);return {elements:el,startCh,endCh:startCh+length,length,warnings,curves:el.filter(e=>e.t==='A').length}}

/** Chainage and offset (right +) of a point, and the element it is on; null if it is beyond the ends */
function roadLocate(al,e,n,ext=0){let best=null;const consider=(ch,off,k,inside)=>{if(!best||Math.abs(off)<Math.abs(best.off)-1e-9||(inside&&!best.inside&&Math.abs(off)<=Math.abs(best.off)+1e-9))best={ch,off,el:k,inside}};
 al.elements.forEach((m,k)=>{if(m.t==='L'){const u=[Math.sin(m.az),Math.cos(m.az)],dE=e-m.a[0],dN=n-m.a[1],s=dE*u[0]+dN*u[1],left=u[0]*dN-u[1]*dE;const lastEl=k===al.elements.length-1;if(s>=-1e-9&&s<=m.len+1e-9)consider(m.ch0+s,-left,k,true);else if(s<0){const pr=al.elements[k-1];if(k===0){if(-s<=ext)consider(m.ch0+s,-left,k,true)}else if(pr.t==='L'&&Math.abs(roadNorm(m.az-pr.az))>1e-9){const up=[Math.sin(pr.az),Math.cos(pr.az)];/* outside an angle point between two straights: past the end of the one before, before the start of this one */if((e-pr.a[0])*up[0]+(n-pr.a[1])*up[1]>pr.len)consider(m.ch0,Math.hypot(e-m.a[0],n-m.a[1])*Math.sign(-left||1),k,true)}}else if(lastEl&&s-m.len<=ext)consider(m.ch0+s,-left,k,true)}
  else{const dE=e-m.c[0],dN=n-m.c[1],d=Math.hypot(dE,dN);if(d<1e-9)return;const azp=Math.atan2(dE,dN),start=Math.atan2(m.a[0]-m.c[0],m.a[1]-m.c[1]);let sw=roadNorm(azp-start)*(m.dir===1?-1:1);// angle travelled along the arc (bearings grow clockwise; a left turn goes the other way)
   if(sw<-1e-9)sw+=2*Math.PI;const s=sw*m.r;const off=m.dir===1?d-m.r:m.r-d;if(s<=m.len+1e-6)consider(m.ch0+s,off,k,true)}});
 return best&&best.inside?{ch:best.ch,off:best.off,el:best.el}:null}

/** The grid position and direction at a chainage and offset (right +) */
function roadPoint(al,ch,off=0){if(!(ch>=al.startCh-1e-6&&ch<=al.endCh+1e-6))return null;let m=al.elements.find(x=>ch<=x.ch0+x.len+1e-9)||al.elements[al.elements.length-1];const s=Math.min(Math.max(ch-m.ch0,0),m.len);
 if(m.t==='L'){const u=[Math.sin(m.az),Math.cos(m.az)];return {e:m.a[0]+u[0]*s+u[1]*off,n:m.a[1]+u[1]*s-u[0]*off,az:m.az}}
 const start=Math.atan2(m.a[0]-m.c[0],m.a[1]-m.c[1]),ang=start+(m.dir===1?-1:1)*s/m.r,rr=m.dir===1?m.r+off:m.r-off;const az=roadNorm(ang+(m.dir===1?-Math.PI/2:Math.PI/2));return {e:m.c[0]+rr*Math.sin(ang),n:m.c[1]+rr*Math.cos(ang),az}}

/** Points along the alignment for drawing it (arcs every few degrees) */
function roadTrace(al,step=2){const out=[];for(const m of al.elements){if(m.t==='L'){if(!out.length)out.push(m.a);out.push(m.b);continue}const k=Math.max(2,Math.ceil(m.len/m.r*180/Math.PI/step));for(let i=out.length?1:0;i<=k;i++){const p=roadPoint(al,m.ch0+m.len*i/k,0);out.push([p.e,p.n])}}return out}

/** Vertical alignment: VIPs {ch, z, L (vertical curve length)}; the design level and grade at a chainage, null outside */
function roadVertical(vips){const v=(vips||[]).filter(x=>Number.isFinite(x.ch)&&Number.isFinite(x.z)).map(x=>({ch:x.ch,z:x.z,L:Math.max(0,+x.L||0)})).sort((a,b)=>a.ch-b.ch);for(let i=1;i<v.length;i++)if(v[i].ch-v[i-1].ch<1e-6)throw Error('Two vertical points at the same chainage ('+v[i].ch+')');
 const g=[];for(let i=0;i+1<v.length;i++)g.push((v[i+1].z-v[i].z)/(v[i+1].ch-v[i].ch));const warnings=[];for(let i=1;i+1<v.length;i++){if(v[i].L/2>v[i].ch-v[i-1].ch-v[i-1].L/2+1e-6||v[i].L/2>v[i+1].ch-v[i].ch-v[i+1].L/2+1e-6)warnings.push('The vertical curve at chainage '+v[i].ch+' is too long for the grades either side.')}
 const at=ch=>{if(v.length<2||ch<v[0].ch-1e-9||ch>v[v.length-1].ch+1e-9)return null;for(let i=1;i+1<v.length;i++){const L=v[i].L;if(L>0&&ch>=v[i].ch-L/2&&ch<=v[i].ch+L/2){const x=ch-(v[i].ch-L/2),zb=v[i].z-g[i-1]*L/2;return {z:zb+g[i-1]*x+(g[i]-g[i-1])*x*x/(2*L),grade:g[i-1]+(g[i]-g[i-1])*x/L}}}let k=0;while(k+1<v.length-1&&ch>v[k+1].ch)k++;return {z:v[k].z+g[k]*(ch-v[k].ch),grade:g[k]}};
 return {vips:v,grades:g,warnings,at,start:v.length?v[0].ch:null,end:v.length?v[v.length-1].ch:null}}

/** 1250.5 → "1+250.500" */
function roadCh(ch,d=3){if(!Number.isFinite(ch))return '—';const s=ch<-1e-9?'-':'',a=+Math.abs(ch).toFixed(d),km=Math.floor(a/1000+1e-12),m=a-km*1000;return s+km+'+'+(m<10?'00':m<100?'0':'')+m.toFixed(d)}
/*road:end*/
if(typeof module!=='undefined')module.exports={roadAz,roadFromIPs,roadFromPolyline,roadLocate,roadPoint,roadTrace,roadVertical,roadCh};
