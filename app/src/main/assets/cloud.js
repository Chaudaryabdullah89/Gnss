/*cloud:start*/
// SurveyX account cloud save: what goes up, and how a copy from another phone is merged with this one.
// Pure functions; index.html carries an exact copy between the cloud:start and cloud:end marks
// (python3 tools/sync-blocks.py).

/** The phone storage that is saved to the account (the ArcGIS key stays on the phone) */
const CLOUD_KEYS=['surveyx-v2-points','surveyx-v2-settings','surveyx-codes','surveyx-lines','surveyx-cad','surveyx-road','surveyx-targets'];
const CLOUD_PRIVATE=['esriKey'];
const cloudParse=s=>{if(s==null||s==='')return null;try{return JSON.parse(s)}catch{return null}};
/** A point's lasting identity: its key, or for very old points its number, project and time */
const cloudPointKey=p=>p&&(p.key||`${p.project||''}|${p.id||''}|${p.recordedAt||p.time||''}`);
/** What this phone would save, from a storage reader get(key) -> string|null */
function cloudSnapshot(get){const data={};for(const k of CLOUD_KEYS)data[k]=cloudParse(get(k));
 if(data['surveyx-v2-settings']&&typeof data['surveyx-v2-settings']==='object'){const s={...data['surveyx-v2-settings']};for(const p of CLOUD_PRIVATE)delete s[p];data['surveyx-v2-settings']=s}
 return {v:1,data}}
const cloudPoints=snap=>{const p=snap?.data?.['surveyx-v2-points'];return Array.isArray(p)?p:[]};
const cloudKeysOf=snap=>cloudPoints(snap).map(cloudPointKey).filter(Boolean);
const isObj=x=>x&&typeof x==='object'&&!Array.isArray(x);
/**
 * Merge this phone's copy with the account's. `base` lists the point keys both had at the last
 * save from this phone ([] the first time), so a point deleted on one side stays deleted:
 * - points: on either side and not deleted on the other are kept; this phone's version wins
 * - roads, CAD drawings, open lines and stake targets (per project): both sides' projects, this phone's wins
 * - feature codes: both lists, by code, this phone's wins
 * - settings: this phone's, except on a phone with nothing saved yet, which takes the account's
 * Returns { snap, pointKeys, added, removed } (added/removed: points that change on this phone)
 */
function cloudMerge(local,remote,base){const L=local?.data||{},R=remote?.data||{},B=new Set(base||[]),out={};
 const lp=cloudPoints(local),rp=cloudPoints(remote),lk=new Set(lp.map(cloudPointKey)),rk=new Set(rp.map(cloudPointKey));
 const pts=lp.filter(p=>rk.has(cloudPointKey(p))||!B.has(cloudPointKey(p)));
 const add=rp.filter(p=>!lk.has(cloudPointKey(p))&&!B.has(cloudPointKey(p))).sort((a,b)=>String(a.recordedAt||'').localeCompare(String(b.recordedAt||'')));
 out['surveyx-v2-points']=pts.concat(add);
 const fresh=lp.length===0&&B.size===0;
 for(const k of CLOUD_KEYS){if(k==='surveyx-v2-points')continue;const a=L[k],b=R[k];
  if(k==='surveyx-v2-settings')out[k]=fresh&&isObj(b)?{...b,...Object.fromEntries(CLOUD_PRIVATE.filter(p=>isObj(a)&&p in a).map(p=>[p,a[p]]))}:(a??b??null);
  else if(k==='surveyx-codes'&&Array.isArray(a)&&Array.isArray(b)){const seen=new Set(a.map(c=>c&&c.code));out[k]=a.concat(b.filter(c=>c&&!seen.has(c.code)))}
  else if(isObj(a)&&isObj(b))out[k]={...b,...a};
  else out[k]=a??b??null}
 return {snap:{v:1,data:out},pointKeys:out['surveyx-v2-points'].map(cloudPointKey),added:add.length,removed:lp.length-pts.length}}
/** Whether a merged copy differs from what this phone holds (so the screen must be reloaded) */
function cloudChanged(local,merged){for(const k of CLOUD_KEYS)if(JSON.stringify(local?.data?.[k]??null)!==JSON.stringify(merged?.data?.[k]??null))return true;return false}
/*cloud:end*/
if(typeof module!=='undefined')module.exports={CLOUD_KEYS,CLOUD_PRIVATE,cloudPointKey,cloudSnapshot,cloudMerge,cloudChanged,cloudKeysOf};
