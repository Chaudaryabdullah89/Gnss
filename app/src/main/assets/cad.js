/*cad:start*/
// Field codes, feature lines and CAD files for SurveyX GNSS. Pure functions: no page, no storage.
// index.html carries an exact copy between the cad:start and cad:end marks (tests/cad.test.js checks it).
const CAD_DEFAULT_CODES=[
 {code:'CL',name:'Road centreline',kind:'line',color:1},
 {code:'EP-L',name:'Edge of pavement, left',kind:'line',color:2},
 {code:'EP-R',name:'Edge of pavement, right',kind:'line',color:2},
 {code:'SH-L',name:'Shoulder edge, left',kind:'line',color:3},
 {code:'SH-R',name:'Shoulder edge, right',kind:'line',color:3},
 {code:'DR',name:'Drain / ditch',kind:'line',color:5},
 {code:'FN',name:'Fence',kind:'line',color:6},
 {code:'BLD',name:'Building',kind:'line',color:8},
 {code:'TBM',name:'Benchmark / control',kind:'point',color:1},
 {code:'GS',name:'Ground shot',kind:'point',color:7},
 {code:'POLE',name:'Pole / post',kind:'point',color:4},
 {code:'TREE',name:'Tree',kind:'point',color:3}];
// AutoCAD colour index → screen colour (the ones the code list offers)
const CAD_ACI={1:'#e5484d',2:'#d4a300',3:'#2f9e44',4:'#0ea5b7',5:'#2563eb',6:'#c026d3',7:'#475569',8:'#8b8b8b',30:'#ea7a1a'};
const cadSafe=s=>String(s??'').replace(/[\r\n]+/g,' ').trim();
// A DXF layer name: letters, digits and - _ $ only
const cadLayer=s=>(cadSafe(s).toUpperCase().replace(/[^A-Z0-9_$-]+/g,'_').replace(/^_+|_+$/g,'')||'POINTS').slice(0,31);

/** Survey points to feature lines: points that share a string key ("EP-L#2") are joined in record order */
function cadStrings(points){const map=new Map();for(const p of points){if(!p.str)continue;if(!map.has(p.str))map.set(p.str,{key:p.str,code:p.code||p.str.split('#')[0],pts:[],closed:false});const s=map.get(p.str);s.pts.push(p);if(p.close)s.closed=true}return [...map.values()].filter(s=>s.pts.length>=2)}

/** The next string number for a code in a list of points */
function cadNextString(points,code){let n=0;for(const p of points){if(p.str&&p.str.split('#')[0]===code){const k=+p.str.split('#')[1];if(k>n)n=k}}return n+1}

/** A DXF (R12, read by every CAD program) of points, feature lines and labels */
function cadDxf(points,opt={}){const o={labels:true,levels:true,codes:false,height:0.5,threeD:true,decimals:3,codes_:[],...opt};const L=[],g=(c,v)=>{L.push(String(c),String(v))},f=x=>Number(x).toFixed(4);const colorOf=c=>{const k=o.codes_.find(x=>x.code===c);return k?k.color:7};const strings=cadStrings(points);const layers=new Map([['0',7],['SX_POINTS',7],['SX_ID',7],['SX_LEVEL',8],['SX_CODE',8]]);for(const p of points)layers.set(cadLayer(p.code||'SX_POINTS'),colorOf(p.code));for(const s of strings)layers.set(cadLayer(s.code),colorOf(s.code));
 let minE=Infinity,minN=Infinity,maxE=-Infinity,maxN=-Infinity;for(const p of points){minE=Math.min(minE,p.e);maxE=Math.max(maxE,p.e);minN=Math.min(minN,p.n);maxN=Math.max(maxN,p.n)}if(!points.length){minE=minN=0;maxE=maxN=1}
 g(0,'SECTION');g(2,'HEADER');g(9,'$ACADVER');g(1,'AC1009');g(9,'$INSBASE');g(10,'0.0');g(20,'0.0');g(30,'0.0');g(9,'$EXTMIN');g(10,f(minE));g(20,f(minN));g(30,'0.0');g(9,'$EXTMAX');g(10,f(maxE));g(20,f(maxN));g(30,'0.0');g(9,'$PDMODE');g(70,35);g(9,'$PDSIZE');g(40,f(o.height*0.6));g(0,'ENDSEC');
 g(0,'SECTION');g(2,'TABLES');g(0,'TABLE');g(2,'LTYPE');g(70,1);g(0,'LTYPE');g(2,'CONTINUOUS');g(70,0);g(3,'Solid line');g(72,65);g(73,0);g(40,'0.0');g(0,'ENDTAB');
 g(0,'TABLE');g(2,'LAYER');g(70,layers.size);for(const [name,color] of layers){g(0,'LAYER');g(2,name);g(70,0);g(62,color);g(6,'CONTINUOUS')}g(0,'ENDTAB');
 g(0,'TABLE');g(2,'STYLE');g(70,1);g(0,'STYLE');g(2,'STANDARD');g(70,0);g(40,'0.0');g(41,'1.0');g(50,'0.0');g(71,0);g(42,f(o.height));g(3,'txt');g(4,'');g(0,'ENDTAB');g(0,'ENDSEC');
 g(0,'SECTION');g(2,'ENTITIES');const z=p=>Number.isFinite(p.z)?p.z:0,h=o.height;
 for(const p of points){const lay=cadLayer(p.code||'SX_POINTS');g(0,'POINT');g(8,lay);g(10,f(p.e));g(20,f(p.n));g(30,f(z(p)));
  if(o.labels){g(0,'TEXT');g(8,'SX_ID');g(10,f(p.e+h*0.6));g(20,f(p.n+h*0.3));g(30,f(z(p)));g(40,f(h));g(1,cadSafe(p.id))}
  if(o.levels&&Number.isFinite(p.z)){g(0,'TEXT');g(8,'SX_LEVEL');g(10,f(p.e+h*0.6));g(20,f(p.n-h*1.2));g(30,f(z(p)));g(40,f(h*0.8));g(1,p.z.toFixed(o.decimals))}
  if(o.codes&&p.code){g(0,'TEXT');g(8,'SX_CODE');g(10,f(p.e+h*0.6));g(20,f(p.n-h*(o.levels?2.4:1.2)));g(30,f(z(p)));g(40,f(h*0.8));g(1,cadSafe(p.code))}}
 for(const s of strings){g(0,'POLYLINE');g(8,cadLayer(s.code));g(66,1);g(10,'0.0');g(20,'0.0');g(30,'0.0');g(70,(o.threeD?8:0)|(s.closed?1:0));for(const p of s.pts){g(0,'VERTEX');g(8,cadLayer(s.code));g(10,f(p.e));g(20,f(p.n));g(30,f(o.threeD?z(p):0));g(70,o.threeD?32:0)}g(0,'SEQEND');g(8,cadLayer(s.code))}
 g(0,'ENDSEC');g(0,'EOF');return L.join('\r\n')+'\r\n'}

/** A polyline with bulges (arcs between vertices) as points along it, an arc every 5° or less */
function cadBulgePts(raw,closed,z=0){const out=[],n=raw.length,segs=closed?n:n-1;for(let i=0;i<segs;i++){const a=raw[i],b=raw[(i+1)%n],bu=+a[2]||0;if(!out.length)out.push([a[0],a[1],z]);if(Math.abs(bu)<1e-9){out.push([b[0],b[1],z]);continue}
 const dx=b[0]-a[0],dy=b[1]-a[1],c=Math.hypot(dx,dy);if(c<1e-12)continue;const th=4*Math.atan(Math.abs(bu)),r=c/(2*Math.sin(th/2)),h=r*Math.cos(th/2)*Math.sign(bu),cx=(a[0]+b[0])/2-dy/c*h,cy=(a[1]+b[1])/2+dx/c*h,a0=Math.atan2(a[1]-cy,a[0]-cx),sw=th*Math.sign(bu),k=Math.max(2,Math.ceil(th*180/Math.PI/5));
 for(let j=1;j<=k;j++){const t=a0+sw*j/k;out.push(j===k?[b[0],b[1],z]:[cx+r*Math.cos(t),cy+r*Math.sin(t),z])}}return out}

/** Reads an ASCII DXF: points, lines, polylines, circles, arcs, text and block insertions, with their layers */
function cadParseDxf(text,limit=60000){if(/^AutoCAD Binary DXF/.test(text))throw Error('Binary DXF is not supported. Save the drawing as ASCII DXF.');if(/^AC10\d\d/.test(text))throw Error('This is a DWG file. Save it as DXF in your CAD program first.');
 const lines=text.replace(/^﻿/,'').split(/\r?\n/);if(lines.length<4)throw Error('Empty or invalid DXF');const pairs=[];for(let i=0;i+1<lines.length;i+=2){const c=parseInt(lines[i].trim(),10);if(!Number.isFinite(c))throw Error('Not a DXF file (line '+(i+1)+')');pairs.push([c,lines[i+1].trim()])}
 let units=null;for(let i=0;i<pairs.length-1;i++){if(pairs[i][0]===9&&pairs[i][1]==='$INSUNITS'){units=parseInt(pairs[i+1][1],10);break}if(pairs[i][0]===2&&pairs[i][1]==='ENTITIES')break}
 let i=pairs.findIndex((p,k)=>p[0]===2&&p[1]==='ENTITIES'&&pairs[k-1]&&pairs[k-1][1]==='SECTION');if(i<0)throw Error('No ENTITIES section in the DXF');i++;
 const out=[],skipped={},layers=new Set();let vertices=0;const num=v=>{const n=Number(v);return Number.isFinite(n)?n:0};
 const read=()=>{const type=pairs[i][1];i++;const d={type,layer:'0',g:[]};while(i<pairs.length&&pairs[i][0]!==0){const [c,v]=pairs[i];if(c===8)d.layer=v;d.g.push([c,v]);i++}return d};
 const first=(d,c)=>{const x=d.g.find(p=>p[0]===c);return x?x[1]:undefined};
 const push=e=>{if(vertices>=limit)throw Error('The drawing has more than '+limit+' points. Remove what you do not need in CAD and save again.');vertices+=e.pts.length;layers.add(e.layer);out.push(e)};
 while(i<pairs.length){if(pairs[i][0]!==0){i++;continue}const t=pairs[i][1];if(t==='ENDSEC'||t==='EOF')break;const d=read();
  if(d.type==='POINT')push({t:'pt',layer:d.layer,pts:[[num(first(d,10)),num(first(d,20)),num(first(d,30))]]});
  else if(d.type==='LINE')push({t:'ln',layer:d.layer,pts:[[num(first(d,10)),num(first(d,20)),num(first(d,30))],[num(first(d,11)),num(first(d,21)),num(first(d,31))]]});
  else if(d.type==='LWPOLYLINE'){const pts=[],bul=[];const el=num(first(d,38));for(const [c,v] of d.g){if(c===10){pts.push([num(v),0,el]);bul.push(0)}else if(c===20&&pts.length)pts[pts.length-1][1]=num(v);else if(c===42&&pts.length)bul[bul.length-1]=num(v)}const closed=(num(first(d,70))&1)===1;if(pts.length>=2){if(bul.some(b=>Math.abs(b)>1e-9)){const raw=pts.map((q,k)=>[q[0],q[1],bul[k]]);push({t:'ln',layer:d.layer,pts:cadBulgePts(raw,closed,el),closed,raw})}else push({t:'ln',layer:d.layer,pts,closed})}}
  else if(d.type==='POLYLINE'){const flags=num(first(d,70)),pts=[],bul=[];while(i<pairs.length&&pairs[i][0]===0&&pairs[i][1]==='VERTEX'){const v=read();const vf=num(first(v,70));if(!(vf&16)){pts.push([num(first(v,10)),num(first(v,20)),num(first(v,30))]);bul.push(num(first(v,42)))}}if(i<pairs.length&&pairs[i][1]==='SEQEND')read();if(!(flags&16)&&!(flags&64)&&pts.length>=2){const closed=(flags&1)===1;if(bul.some(b=>Math.abs(b)>1e-9)){const raw=pts.map((q,k)=>[q[0],q[1],bul[k]]);push({t:'ln',layer:d.layer,pts:cadBulgePts(raw,closed,pts[0][2]),closed,raw})}else push({t:'ln',layer:d.layer,pts,closed})}else if(pts.length<2)skipped.POLYLINE=(skipped.POLYLINE||0)+1;else skipped.MESH=(skipped.MESH||0)+1}
  else if(d.type==='CIRCLE'||d.type==='ARC'){const cx=num(first(d,10)),cy=num(first(d,20)),cz=num(first(d,30)),r=num(first(d,40));let a0=0,a1=360;if(d.type==='ARC'){a0=num(first(d,50));a1=num(first(d,51));if(a1<=a0)a1+=360}const n=Math.max(8,Math.min(72,Math.ceil((a1-a0)/5))),pts=[];for(let k=0;k<=n;k++){const a=(a0+(a1-a0)*k/n)*Math.PI/180;pts.push([cx+r*Math.cos(a),cy+r*Math.sin(a),cz])}if(r>0)push({t:'ln',layer:d.layer,pts,closed:d.type==='CIRCLE',centre:[cx,cy,cz]})}
  else if(d.type==='TEXT'||d.type==='MTEXT'){const s=cadSafe((first(d,1)||'').replace(/\\P/g,' ').replace(/\\[A-Za-z][^;]*;/g,'').replace(/[{}]/g,''));push({t:'pt',layer:d.layer,pts:[[num(first(d,10)),num(first(d,20)),num(first(d,30))]],text:s.slice(0,60)})}
  else if(d.type==='INSERT')push({t:'pt',layer:d.layer,pts:[[num(first(d,10)),num(first(d,20)),num(first(d,30))]],text:cadSafe(first(d,2)).slice(0,40)});
  else skipped[d.type]=(skipped[d.type]||0)+1}
 if(!out.length)throw Error('No points, lines or text found in the DXF');return {entities:out,layers:[...layers].sort(),units,skipped,vertices}}

/** Points that can be staked from an imported drawing: its points, block insertions, text, circle centres and line vertices */
function cadTargets(drawing,withVertices){const t=[];if(!drawing)return t;for(const e of drawing.entities){if(e.t==='pt')t.push({e:e.pts[0][0],n:e.pts[0][1],z:e.pts[0][2],label:(e.text?e.text+' · ':'')+e.layer});else if(e.centre)t.push({e:e.centre[0],n:e.centre[1],z:e.centre[2],label:'Centre · '+e.layer});else if(withVertices)e.pts.forEach((p,k)=>t.push({e:p[0],n:p[1],z:p[2],label:e.layer+' · vertex '+(k+1)}))}return t}

/** A text file of points with the columns, order, separator and decimals chosen */
const CAD_COLUMNS={P:['Point',p=>p.id],N:['Northing',(p,d)=>Number.isFinite(p.n)?p.n.toFixed(d):''],E:['Easting',(p,d)=>Number.isFinite(p.e)?p.e.toFixed(d):''],Z:['Elevation',(p,d)=>Number.isFinite(p.z)?p.z.toFixed(d):''],D:['Code',p=>p.code||''],L:['Line',p=>p.str||''],LAT:['Latitude',p=>Number.isFinite(p.lat)?p.lat.toFixed(9):''],LON:['Longitude',p=>Number.isFinite(p.lon)?p.lon.toFixed(9):''],ACC:['H_accuracy_m',p=>Number.isFinite(p.acc)?p.acc.toFixed(3):''],FIX:['Fix',p=>p.source==='receiver'?({1:'SINGLE',2:'DGNSS',4:'RTK FIX',5:'RTK FLOAT'}[p.quality]||'GGA '+p.quality):(p.source||'')],T:['Time',p=>p.recordedAt||''],CH:['Chainage',(p,d)=>Number.isFinite(p.ch)?p.ch.toFixed(d):''],OFF:['Offset',(p,d)=>Number.isFinite(p.off)?p.off.toFixed(d):'']};
function cadText(points,columns,opt={}){const o={sep:',',header:true,decimals:3,...opt};const cols=columns.filter(c=>CAD_COLUMNS[c]);if(!cols.length)throw Error('Pick at least one column');const cell=v=>{v=String(v??'');if(o.sep===','&&/[",\r\n]/.test(v))return '"'+v.replace(/"/g,'""')+'"';return o.sep===','?v:v.replace(/\s+/g,'_')};const rows=points.map(p=>cols.map(c=>cell(CAD_COLUMNS[c][1](p,o.decimals))).join(o.sep));if(o.header)rows.unshift(cols.map(c=>CAD_COLUMNS[c][0]).join(o.sep));return rows.join('\r\n')+'\r\n'}
/*cad:end*/
if(typeof module!=='undefined')module.exports={cadBulgePts,CAD_DEFAULT_CODES,CAD_ACI,CAD_COLUMNS,cadLayer,cadStrings,cadNextString,cadDxf,cadParseDxf,cadTargets,cadText};
