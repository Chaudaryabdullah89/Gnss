/*geo:start*/
// Other export formats for SurveyX GNSS: KML (Google Earth), GeoJSON (GIS) and LandXML 1.2 points
// (Civil 3D, Carlson, Trimble). Pure functions; index.html carries an exact copy between the geo:start
// and geo:end marks (python3 tools/sync-blocks.py). Points are {id, e, n, z, crs, code, str, lat, lon}.
// crs is "33N" / "31S" for UTM; a custom projection ("TM…") cannot be turned back into latitude/longitude here.

/** WGS 84 latitude/longitude (degrees) of a UTM position: the inverse of utm() */
function utmInverse(e,n,zone,hem){const a=6378137,f=1/298.257223563,k0=.9996,e2=f*(2-f),ep2=e2/(1-e2);
 if(![e,n,zone].every(Number.isFinite)||zone<1||zone>60||(hem!=='N'&&hem!=='S'))throw Error('Not a UTM position');
 const x=e-500000,y=hem==='S'?n-1e7:n,mu=(y/k0)/(a*(1-e2/4-3*e2**2/64-5*e2**3/256)),r=Math.sqrt(1-e2),e1=(1-r)/(1+r);
 const p1=mu+(3*e1/2-27*e1**3/32)*Math.sin(2*mu)+(21*e1**2/16-55*e1**4/32)*Math.sin(4*mu)+(151*e1**3/96)*Math.sin(6*mu)+(1097*e1**4/512)*Math.sin(8*mu);
 const sn=Math.sin(p1),cs=Math.cos(p1),tn=Math.tan(p1),N1=a/Math.sqrt(1-e2*sn*sn),T1=tn*tn,C1=ep2*cs*cs,R1=a*(1-e2)/Math.pow(1-e2*sn*sn,1.5),D=x/(N1*k0);
 const lat=p1-(N1*tn/R1)*(D*D/2-(5+3*T1+10*C1-4*C1*C1-9*ep2)*D**4/24+(61+90*T1+298*C1+45*T1*T1-252*ep2-3*C1*C1)*D**6/720);
 const lon=((zone-1)*6-180+3)*Math.PI/180+(D-(1+2*T1+C1)*D**3/6+(5-2*C1+28*T1-3*C1*C1+8*ep2+24*T1*T1)*D**5/120)/cs;
 return {lat:lat*180/Math.PI,lon:lon*180/Math.PI}}

/** Splits "33N" into {zone:33, hem:'N'}; null for anything else (custom projections) */
function geoZone(crs){const m=/^([1-9]|[1-5][0-9]|60)([NS])/.exec(String(crs||''));return m?{zone:+m[1],hem:m[2]}:null}

/** A point's position on the earth: the fix it was recorded from, else its UTM coordinates turned back. null when neither is possible. */
function geoLatLon(p){if(Number.isFinite(p.lat)&&Number.isFinite(p.lon))return {lat:p.lat,lon:p.lon};const z=geoZone(p.crs);if(!z||!Number.isFinite(p.e)||!Number.isFinite(p.n))return null;try{return utmInverse(p.e,p.n,z.zone,z.hem)}catch{return null}}

const geoEsc=s=>String(s??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const geoNum=(v,d)=>Number.isFinite(v)?v.toFixed(d):'';
/** Points grouped by feature line, in the order recorded */
function geoLines(points){const m=new Map();for(const p of points)if(p.str){if(!m.has(p.str))m.set(p.str,[]);m.get(p.str).push(p)}return [...m.entries()].filter(([,v])=>v.length>1)}

/** KML for Google Earth: a placemark per point and a path per feature line. Returns {text, skipped} (points without a position). */
function geoKml(points,name){let skipped=0;const pm=[],ll=new Map();for(const p of points){const g=geoLatLon(p);if(!g){skipped++;continue}ll.set(p,g);
  pm.push(`<Placemark><name>${geoEsc(p.id)}</name><description>${geoEsc(`E ${geoNum(p.e,3)}  N ${geoNum(p.n,3)}  Z ${geoNum(p.z,3)}${p.code?'  '+p.code:''}  (${p.crs})`)}</description><Point><coordinates>${g.lon.toFixed(9)},${g.lat.toFixed(9)},${Number.isFinite(p.z)?p.z.toFixed(3):0}</coordinates></Point></Placemark>`)}
 const ln=[];for(const [k,pts] of geoLines(points)){const c=pts.filter(p=>ll.has(p)).map(p=>{const g=ll.get(p);return `${g.lon.toFixed(9)},${g.lat.toFixed(9)},${Number.isFinite(p.z)?p.z.toFixed(3):0}`});if(c.length>1)ln.push(`<Placemark><name>${geoEsc(k)}</name><LineString><tessellate>1</tessellate><altitudeMode>absolute</altitudeMode><coordinates>${c.join(' ')}</coordinates></LineString></Placemark>`)}
 return {text:`<?xml version="1.0" encoding="UTF-8"?>\n<kml xmlns="http://www.opengis.net/kml/2.2"><Document><name>${geoEsc(name||'SurveyX points')}</name>${pm.join('')}${ln.join('')}</Document></kml>\n`,skipped}}

/** GeoJSON (RFC 7946, WGS 84 longitude/latitude/height): a Point per survey point and a LineString per feature line. Returns {text, skipped}. */
function geoJson(points,name){let skipped=0;const feats=[],ll=new Map();for(const p of points){const g=geoLatLon(p);if(!g){skipped++;continue}ll.set(p,g);
  feats.push({type:'Feature',geometry:{type:'Point',coordinates:[+g.lon.toFixed(9),+g.lat.toFixed(9),...(Number.isFinite(p.z)?[+p.z.toFixed(3)]:[])]},properties:{id:p.id,code:p.code||'',easting:p.e,northing:p.n,elevation:Number.isFinite(p.z)?p.z:null,crs:p.crs,line:p.str||''}})}
 for(const [k,pts] of geoLines(points)){const c=pts.filter(p=>ll.has(p)).map(p=>{const g=ll.get(p);return [+g.lon.toFixed(9),+g.lat.toFixed(9),...(Number.isFinite(p.z)?[+p.z.toFixed(3)]:[])]});if(c.length>1)feats.push({type:'Feature',geometry:{type:'LineString',coordinates:c},properties:{line:k}})}
 return {text:JSON.stringify({type:'FeatureCollection',name:name||'SurveyX points',features:feats},null,1)+'\n',skipped}}

/** LandXML 1.2 with the points as CgPoints (northing easting elevation, metres) in WGS 84 / UTM */
function geoLandXml(points,name,project){const z=geoZone(points.find(p=>geoZone(p.crs))?.crs),epsg=z?(z.hem==='N'?32600:32700)+z.zone:null,
 cs=z?`<CoordinateSystem name="WGS 84 / UTM zone ${z.zone}${z.hem}" datum="WGS84" horizontalDatum="WGS84" projectedCoordinateSystemName="UTM" epsgCode="${epsg}" horizontalCoordinateSystemName="WGS 84 / UTM zone ${z.zone}${z.hem}"/>`:'';
 const rows=points.map(p=>`<CgPoint name="${geoEsc(p.id)}"${p.code?` code="${geoEsc(p.code)}"`:''}${p.str?` desc="${geoEsc(p.str)}"`:''}>${geoNum(p.n,3)} ${geoNum(p.e,3)}${Number.isFinite(p.z)?' '+geoNum(p.z,3):''}</CgPoint>`).join('\n  ');
 return `<?xml version="1.0" encoding="UTF-8"?>\n<LandXML xmlns="http://www.landxml.org/schema/LandXML-1.2" version="1.2" date="${new Date().toISOString().slice(0,10)}" time="${new Date().toISOString().slice(11,19)}">\n <Units><Metric areaUnit="squareMeter" linearUnit="meter" volumeUnit="cubicMeter" temperatureUnit="celsius" pressureUnit="HPA" angularUnit="decimal degrees" directionUnit="decimal degrees"/></Units>\n ${cs}\n <Project name="${geoEsc(project||name||'SurveyX')}"/>\n <Application name="SurveyX GNSS Pro" manufacturer="SurveyX Digital"/>\n <CgPoints name="${geoEsc(name||'SurveyX points')}">\n  ${rows}\n </CgPoints>\n</LandXML>\n`}
/*geo:end*/
if(typeof module!=='undefined')module.exports={utmInverse,geoZone,geoLatLon,geoLines,geoKml,geoJson,geoLandXml};
