/*xsec:start*/
// Cross sections and earthworks for SurveyX GNSS: the road template (carriageway, shoulders,
// pavement depth, side slopes), the design level at any offset, a section with its catch points
// and cut and fill areas, and volumes by average end areas. Pure functions; index.html carries an
// exact copy between the xsec:start and xsec:end marks. Offsets: + right, − left. Slopes: 1 vertical in n horizontal.
const XS_TEMPLATE={cwL:3.65,cwR:3.65,cfL:-2.5,cfR:-2.5,sw:1.5,sf:-4,depth:0.3,cut:1,fill:2};

/** The template's level at an offset from a centreline (finished) level: 'finished' or 'formation' (finished less pavement depth); null beyond the shoulders */
function xsDesign(t,cl,off,surface='finished'){if(!Number.isFinite(cl)||!Number.isFinite(off))return null;const right=off>=0,a=Math.abs(off),cw=right?t.cwR:t.cwL,cf=(right?t.cfR:t.cfL)/100,sw=+t.sw||0,sf=(+t.sf||0)/100;if(a>cw+sw+1e-9)return null;const z=cl+(a<=cw?cf*a:cf*cw+sf*(a-cw));return surface==='formation'?z-(+t.depth||0):z}

/** Linear interpolation along [[x,y],…] sorted by x; held level beyond the ends */
function xsInterp(pl,x){if(x<=pl[0][0])return pl[0][1];if(x>=pl[pl.length-1][0])return pl[pl.length-1][1];let i=1;while(pl[i][0]<x)i++;const a=pl[i-1],b=pl[i];return b[0]-a[0]<1e-12?b[1]:a[1]+(b[1]-a[1])*(x-a[0])/(b[0]-a[0])}

/** Where a side slope from the formation edge (o0, z0), going outward (dir ±1), meets the ground; within 'reach' m */
function xsCatch(ground,o0,z0,dir,t,reach=200){const g0=xsInterp(ground,o0),cut=g0>=z0,k=cut?1/(+t.cut||1):-1/(+t.fill||1),line=o=>z0+k*Math.abs(o-o0);
 const xs=[o0,...ground.map(p=>p[0]).filter(o=>(o-o0)*dir>1e-9).sort((a,b)=>(a-b)*dir),o0+dir*reach];let prev=o0,fp=line(o0)-g0;if(Math.abs(fp)<1e-12)return {o:o0,z:z0,cut,extrap:false};
 for(const o of xs.slice(1)){const f=line(o)-xsInterp(ground,o);if(fp===0||Math.sign(f)!==Math.sign(fp)){const r=prev+(o-prev)*fp/(fp-f);const lo=Math.min(ground[0][0],ground[ground.length-1][0]),hi=Math.max(ground[0][0],ground[ground.length-1][0]);return {o:r,z:line(r),cut,extrap:r<lo-1e-9||r>hi+1e-9}}prev=o;fp=f}
 return {o:o0+dir*reach,z:line(o0+dir*reach),cut,extrap:true,none:true}}

/** A cross section at one chainage: ground [[off, z]], the centreline finished level; the design line to the catch points and the cut and fill areas (m²) to formation */
function xsSection(t,cl,ground){const g=(ground||[]).filter(p=>Number.isFinite(p[0])&&Number.isFinite(p[1])).map(p=>[p[0],p[1]]).sort((a,b)=>a[0]-b[0]);if(g.length<2||!Number.isFinite(cl))return null;
 const wL=t.cwL+(+t.sw||0),wR=t.cwR+(+t.sw||0),F=o=>xsDesign(t,cl,o,'formation');const top=[[-wL,F(-wL)],[-t.cwL,F(-t.cwL)],[0,F(0)],[t.cwR,F(t.cwR)],[wR,F(wR)]].filter((p,i,a)=>i===0||p[0]-a[i-1][0]>1e-9);
 const L=xsCatch(g,-wL,F(-wL),-1,t),R=xsCatch(g,wR,F(wR),1,t);const design=[[L.o,L.z],...top,[R.o,R.z]].filter((p,i,a)=>i===0||p[0]-a[i-1][0]>1e-9);
 const xs=[...new Set([...design.map(p=>p[0]),...g.map(p=>p[0]).filter(o=>o>L.o&&o<R.o)])].sort((a,b)=>a-b);let cut=0,fill=0;
 for(let i=1;i<xs.length;i++){const a=xs[i-1],b=xs[i],da=xsInterp(g,a)-xsInterp(design,a),db=xsInterp(g,b)-xsInterp(design,b),w=b-a;if(da>=0&&db>=0)cut+=(da+db)/2*w;else if(da<=0&&db<=0)fill+=-(da+db)/2*w;else{const r=w*Math.abs(da)/(Math.abs(da)+Math.abs(db));if(da>0){cut+=da*r/2;fill+=-db*(w-r)/2}else{fill+=-da*r/2;cut+=db*(w-r)/2}}}
 return {design,ground:g,catchL:L,catchR:R,cut,fill,extrap:L.extrap||R.extrap,width:R.o-L.o}}

/** Volumes between sections by average end areas: rows {ch, cut, fill} → with volumes and running totals */
function xsVolumes(rows){const r=rows.filter(x=>Number.isFinite(x.ch)).slice().sort((a,b)=>a.ch-b.ch);let tc=0,tf=0;return r.map((x,i)=>{let vc=0,vf=0;if(i){const L=x.ch-r[i-1].ch;vc=(x.cut+r[i-1].cut)/2*L;vf=(x.fill+r[i-1].fill)/2*L}tc+=vc;tf+=vf;return {...x,vc,vf,tc,tf,net:tc-tf}})}

/** Survey points to sections: a point recorded for a section (xs) goes to it; others within 'along' m of a multiple of the interval go to that chainage */
function xsGroup(points,interval,along=0.5){const m=new Map(),put=(ch,p)=>{const k=+ch.toFixed(3);if(!m.has(k))m.set(k,[]);m.get(k).push(p)};for(const p of points){if(!Number.isFinite(p.off)||!Number.isFinite(p.z))continue;if(Number.isFinite(p.xs))put(p.xs,p);else if(Number.isFinite(p.ch)&&interval>0){const c=Math.round(p.ch/interval)*interval;if(Math.abs(p.ch-c)<=along)put(c,p)}}return [...m.entries()].sort((a,b)=>a[0]-b[0]).map(([ch,pts])=>({ch,pts:pts.slice().sort((a,b)=>a.off-b.off)}))}
/*xsec:end*/
if(typeof module!=='undefined')module.exports={XS_TEMPLATE,xsDesign,xsInterp,xsCatch,xsSection,xsVolumes,xsGroup};
