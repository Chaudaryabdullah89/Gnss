/*sat:start*/
// Satellites for SurveyX GNSS: what the phone's GNSS chip or the receiver says it can see and use,
// grouped by constellation, with the geometry of the sky plot. Pure functions; index.html carries an
// exact copy between the sat:start and sat:end marks (python3 tools/sync-blocks.py).
// A satellite is {k: constellation name, l: letter, id, cn0 (dB-Hz, null when unknown), el, az (degrees), u: used in the fix}.
const SAT_ANDROID={1:['GPS','G'],2:['SBAS','S'],3:['GLONASS','R'],4:['QZSS','J'],5:['BeiDou','C'],6:['Galileo','E'],7:['NavIC','I']};
const SAT_TALKER={GP:['GPS','G'],GL:['GLONASS','R'],GA:['Galileo','E'],GB:['BeiDou','C'],BD:['BeiDou','C'],GQ:['QZSS','J'],GI:['NavIC','I']};
const SAT_SYSTEM_ID={1:'GPS',2:'GLONASS',3:'Galileo',4:'BeiDou',5:'QZSS',6:'NavIC'};
const SAT_ORDER=['GPS','GLONASS','Galileo','BeiDou','QZSS','NavIC','SBAS'];
const satNum=v=>v!==undefined&&v!==null&&String(v).trim()!==''&&Number.isFinite(+v)?+v:null;

/** The list Android's GnssStatus gives (constellation number, svid, cn0, elevation, azimuth, used) as satellites */
function satFromAndroid(arr){if(!Array.isArray(arr))return [];const out=[];for(const s of arr){const c=SAT_ANDROID[s&&s.c];if(!c||!Number.isFinite(+s.id))continue;out.push({k:c[0],l:c[1],id:+s.id,cn0:satNum(s.cn0)>0?+s.cn0:null,el:satNum(s.el),az:satNum(s.az),u:!!s.u})}return out}

/** Is this NMEA sentence's checksum right? */
function satNmeaOk(line){if(typeof line!=='string'||!/^\$[^*]+\*[0-9a-f]{2}$/i.test(line))return false;let x=0;for(const c of line.slice(1,-3))x^=c.charCodeAt(0);return x===parseInt(line.slice(-2),16)}

/** A fresh state for the receiver's GSV (satellites in view) and GSA (satellites used, DOP) sentences */
const satState=()=>({gsv:{},used:{},dop:null});

/**
 * Feeds one NMEA sentence. Returns true when the picture changed (a full GSV set arrived or GSA did).
 * GSV: talker, messages in set, this message, satellites in view, then (id, elevation, azimuth, SNR) × up to 4.
 * GSA: mode, fix type, twelve satellite ids, PDOP, HDOP, VDOP, and (NMEA 4.1) the system id.
 */
function satFeedNmea(st,line){if(!satNmeaOk(line))return false;const a=line.slice(1,-3).split(','),talker=a[0].slice(0,2),type=a[0].slice(2);
 if(type==='GSV'){const total=satNum(a[1]),idx=satNum(a[2]);if(total===null||idx===null||idx<1||total<1)return false;
  if(idx===1)st.gsv[talker]={got:[],next:1,done:null};const g=st.gsv[talker];if(!g||idx!==g.next)return false;
  for(let i=4;i+3<a.length&&i<=16;i+=4){const id=satNum(a[i]);if(id===null)continue;g.got.push({id,el:satNum(a[i+1]),az:satNum(a[i+2]),cn0:satNum(a[i+3])})}
  g.next=idx+1;if(idx===total){g.done=g.got;g.got=[];g.next=1;return true}return false}
 if(type==='GSA'){const ids=[];for(let i=3;i<=14;i++){const v=satNum(a[i]);if(v!==null)ids.push(v)}
  const sys=satNum(a[18]),key=sys!==null&&SAT_SYSTEM_ID[sys]?SAT_SYSTEM_ID[sys]:SAT_TALKER[talker]?SAT_TALKER[talker][0]:'*';
  st.used[key]=new Set(ids);
  st.dop={pdop:satNum(a[15]),hdop:satNum(a[16]),vdop:satNum(a[17])};return true}
 return false}

/** Everything the receiver reported in view, as satellites with their used flags */
function satFromNmea(st){const out=[];for(const t of Object.keys(st.gsv)){const g=st.gsv[t];if(!g||!g.done)continue;const c=SAT_TALKER[t];
  for(const s of g.done){let k=c?c[0]:s.id>=65&&s.id<=96?'GLONASS':s.id>=1&&s.id<=32?'GPS':s.id>=201&&s.id<=237?'BeiDou':s.id>=301&&s.id<=336?'Galileo':s.id>=33&&s.id<=64||s.id>=120&&s.id<=158?'SBAS':'GPS';
   const l=(Object.values(SAT_ANDROID).find(x=>x[0]===k)||['','?'])[1];
   const u=(st.used[k]&&st.used[k].has(s.id))||(st.used['*']&&st.used['*'].has(s.id));
   out.push({k,l,id:s.id,cn0:s.cn0>0?s.cn0:null,el:s.el,az:s.az,u:!!u})}}return out}

/** Counts: all in view, used in the fix, the mean signal of those used, and each constellation */
function satSummary(list){const by={};let used=0,sum=0,n=0;for(const s of list||[]){const b=by[s.k]||(by[s.k]={k:s.k,l:s.l,total:0,used:0});b.total++;if(s.u){b.used++;used++}if(s.u&&s.cn0>0){sum+=s.cn0;n++}}
 const cons=Object.values(by).sort((p,q)=>SAT_ORDER.indexOf(p.k)-SAT_ORDER.indexOf(q.k));
 return {total:(list||[]).length,used,cn0:n?sum/n:null,cons}}

/** Where a satellite sits on a sky plot of radius R: zenith in the middle, the horizon at the rim, north up */
function satXY(el,az,cx,cy,R){const e=Math.min(90,Math.max(0,el)),r=R*(90-e)/90,a=az*Math.PI/180;return {x:cx+r*Math.sin(a),y:cy-r*Math.cos(a)}}

/** One word for the signal: how good is this carrier-to-noise density */
const satSignal=c=>c===null||c===undefined?'none':c>=40?'strong':c>=30?'good':c>=20?'weak':'poor';
/*sat:end*/
if(typeof module!=='undefined')module.exports={satFromAndroid,satNmeaOk,satState,satFeedNmea,satFromNmea,satSummary,satXY,satSignal};
