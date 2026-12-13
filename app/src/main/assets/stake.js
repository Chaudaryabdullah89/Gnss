/*stake:start*/
// Setting out for SurveyX GNSS: where a target is from you, where you are against a line, grids
// of piers and columns, abutment and culvert lines across a road at a skew, and as-built checks.
// Pure functions; index.html carries an exact copy between the stake:start and stake:end marks.
// Bearings in degrees from grid north, clockwise. Offsets + right of the line's direction.
const stRad=d=>d*Math.PI/180,stDeg=r=>((r*180/Math.PI)%360+360)%360;

/** From me to a target: east, north, distance, bearing; level difference (target − me) when both have levels */
function stakeDelta(me,t){const de=t.e-me.e,dn=t.n-me.n,dist=Math.hypot(de,dn);return {de,dn,dist,brg:dist>1e-9?stDeg(Math.atan2(de,dn)):null,dz:Number.isFinite(t.z)&&Number.isFinite(me.z)?t.z-me.z:null}}

/** Where a point is against the line a→b: distance along from a, offset (+ right), and the line's length and bearing */
function lineRel(a,b,p){const L=Math.hypot(b.e-a.e,b.n-a.n);if(L<1e-9)throw Error('The two ends of the line are the same point');const u=[(b.e-a.e)/L,(b.n-a.n)/L],dE=p.e-a.e,dN=p.n-a.n;return {along:dE*u[0]+dN*u[1],off:-(u[0]*dN-u[1]*dE),len:L,brg:stDeg(Math.atan2(u[0],u[1]))}}
/** The point at a distance along a→b and an offset (+ right) */
function pointOnLine(a,b,along,off=0){const L=Math.hypot(b.e-a.e,b.n-a.n);if(L<1e-9)throw Error('The two ends of the line are the same point');const u=[(b.e-a.e)/L,(b.n-a.n)/L];return {e:a.e+u[0]*along+u[1]*off,n:a.n+u[1]*along-u[0]*off}}
/** A point from a base by bearing (deg) and distance */
function polar(o,brg,dist){const r=stRad(brg);return {e:o.e+Math.sin(r)*dist,n:o.n+Math.cos(r)*dist}}

/** A grid of piers or columns: rows (A, B, …) along the bearing, columns (1, 2, …) to its right */
function stakeGrid(o){const rows=Math.round(+o.rows),cols=Math.round(+o.cols);if(!(rows>=1&&cols>=1&&rows*cols<=2000))throw Error('Rows × columns must be 1 to 2000');if(!(Number.isFinite(o.e)&&Number.isFinite(o.n)&&Number.isFinite(+o.brg)))throw Error('Enter the first point and the bearing');const dr=+o.dr,dc=+o.dc;if((rows>1&&!(dr>0))||(cols>1&&!(dc>0)))throw Error('Spacings must be above zero');
 const out=[],letter=i=>{let s='';i++;while(i>0){const m=(i-1)%26;s=String.fromCharCode(65+m)+s;i=Math.floor((i-1)/26)}return s};for(let r=0;r<rows;r++)for(let c=0;c<cols;c++){const p=polar(polar({e:o.e,n:o.n},+o.brg,r*(dr||0)),+o.brg+90,c*(dc||0));out.push({id:(o.prefix||'')+letter(r)+(c+1),e:p.e,n:p.n,z:Number.isFinite(o.z)?o.z:null})}return out}

/** The axis of a structure across a road: through the centreline point at a chainage, square to the road turned by the skew (deg, + clockwise); a negative distance is to the left side */
function skewAxis(c,az,skew=0){const brg=stDeg(az+Math.PI/2)+(+skew||0);return {brg:((brg%360)+360)%360,at:d=>polar(c,brg,d)}}

/** Culvert set-out: inlet and outlet ends on the skewed axis, the barrel's corners when it has a width, invert levels along it */
function stakeCulvert(c,az,o){const ax=skewAxis(c,az,o.skew),Lm=+o.lenL||0,Lp=+o.lenR||0;if(!(Lm>=0&&Lp>=0&&Lm+Lp>0))throw Error('Enter the culvert length on each side of the centreline');
 const zi=Number.isFinite(o.invL)?o.invL:null,zo=Number.isFinite(o.invR)?o.invR:null,inv=d=>zi!==null&&zo!==null?zi+(zo-zi)*(d+Lm)/(Lm+Lp):null,pre=o.prefix||'C',out=[];
 const put=(id,d,side)=>{const p=ax.at(d),w=+o.width||0;const q=side?polar(p,ax.brg+90,side*w/2):p;out.push({id:pre+id,e:q.e,n:q.n,z:inv(d)})};
 put('-IN',-Lm,0);put('-CL',0,0);put('-OUT',Lp,0);if(+o.width>0){put('-IN-L',-Lm,-1);put('-IN-R',-Lm,1);put('-OUT-L',Lp,-1);put('-OUT-R',Lp,1)}
 return {axis:ax.brg,length:Lm+Lp,grade:zi!==null&&zo!==null?(zo-zi)/(Lm+Lp):null,points:out}}

/** Abutment or pier line across a road: points every 'step' m along the skewed axis from −half to +half */
function stakeAxisLine(c,az,o){const ax=skewAxis(c,az,o.skew),h=+o.half,st=+o.step||h;if(!(h>0))throw Error('Enter the half length');if(!(st>0))throw Error('Enter the spacing');const n=Math.round(2*h/st);if(n>1000)throw Error('Too many points: use a larger spacing');const out=[];for(let k=0;k<=n;k++){const d=-h+Math.min(2*h,k*st),p=ax.at(d);out.push({id:(o.prefix||'A')+'-'+(d<-1e-9?'L':d>1e-9?'R':'C')+Math.abs(d).toFixed(2).replace(/\.?0+$/,''),e:p.e,n:p.n,z:Number.isFinite(o.z)?o.z:null})}return {axis:ax.brg,points:out}}

/** As built against design: differences, horizontal and vertical, within tolerances (m) */
function asBuilt(t,m,tolH,tolV){const dE=m.e-t.e,dN=m.n-t.n,dR=Math.hypot(dE,dN),dH=Number.isFinite(t.z)&&Number.isFinite(m.z)?m.z-t.z:null;const okH=dR<=tolH+1e-12,okV=dH===null?null:Math.abs(dH)<=tolV+1e-12;return {dE,dN,dR,dH,okH,okV,ok:okH&&okV!==false}}

/** Design points from text: Name, E, N[, Z][, code], comma, tab, semicolon or space separated; a header row is skipped */
function parseTargets(text){const out=[],bad=[];text.replace(/^﻿/,'').split(/\r?\n/).forEach((line,i)=>{const s=line.trim();if(!s||s.startsWith('#'))return;const f=s.split(/\s*[,;\t]\s*|\s+/).map(x=>x.trim());if(f.length<3){bad.push(i+1);return}const e=Number(f[1]),n=Number(f[2]),z=f[3]!==undefined&&f[3]!==''?Number(f[3]):null;if(!Number.isFinite(e)||!Number.isFinite(n)||(z!==null&&!Number.isFinite(z))){if(out.length||i>0)bad.push(i+1);return}out.push({id:f[0].slice(0,32),e,n,z,code:(f[4]||'').slice(0,24)})});return {points:out,bad}}
/*stake:end*/
if(typeof module!=='undefined')module.exports={stakeDelta,lineRel,pointOnLine,polar,stakeGrid,skewAxis,stakeCulvert,stakeAxisLine,asBuilt,parseTargets};
