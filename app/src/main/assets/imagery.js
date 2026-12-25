/*img:start*/
// Satellite imagery under the Map plan: Esri World Imagery tiles (Web Mercator, 256 px) placed in the
// project's own grid (UTM, custom TM, site calibration). Pure functions; index.html carries an exact copy
// between the img:start and img:end marks (python3 tools/sync-blocks.py).

const IMG_MAX_Z=19,IMG_MAX_TILES=48;
/** Esri World Imagery tile address; the key is the user's own ArcGIS API key */
function imgUrl(z,x,y,key){return `https://ibasemaps-api.arcgis.com/arcgis/rest/services/World_Imagery/MapServer/tile/${z}/${y}/${x}?token=${encodeURIComponent(key||'')}`}
/** Fractional tile position of a latitude/longitude at zoom z */
function imgTileXY(lat,lon,z){const n=2**z,la=Math.max(-85.05112878,Math.min(85.05112878,lat))*Math.PI/180;return {x:(lon+180)/360*n,y:(1-Math.log(Math.tan(la)+1/Math.cos(la))/Math.PI)/2*n}}
/** Latitude/longitude of a tile corner (x, y may be fractional) */
function imgLatLon(x,y,z){const n=2**z;return {lat:Math.atan(Math.sinh(Math.PI*(1-2*y/n)))*180/Math.PI,lon:x/n*360-180}}
/** Ground size of one tile pixel (m) at a latitude */
const imgMPerPx=(lat,z)=>156543.03392*Math.cos(lat*Math.PI/180)/2**z;
/** The zoom whose pixels are about as small as the screen's (mPerPx: metres per screen pixel) */
function imgZoom(lat,mPerPx){if(!(mPerPx>0)||!Number.isFinite(lat))return null;const z=Math.ceil(Math.log2(156543.03392*Math.cos(lat*Math.PI/180)/mPerPx));return Math.max(1,Math.min(IMG_MAX_Z,z))}
/** Latitude/longitude of a grid position, by Newton's method on fwd(lat, lon) -> {e, n}; null if it does not converge */
function imgInverse(fwd,e,n,guess){let {lat,lon}=guess;for(let i=0;i<25;i++){let p;try{p=fwd(lat,lon)}catch{return null}const de=e-p.e,dn=n-p.n;if(Math.hypot(de,dn)<0.001)return {lat,lon};const h=1e-6;let pa,pb;try{pa=fwd(lat+h,lon);pb=fwd(lat,lon+h)}catch{return null}
  const a=(pa.e-p.e)/h,b=(pb.e-p.e)/h,c=(pa.n-p.n)/h,d=(pb.n-p.n)/h,det=a*d-b*c;if(!Number.isFinite(det)||Math.abs(det)<1e-9)return null;let dlat=(d*de-b*dn)/det,dlon=(a*dn-c*de)/det;const m=Math.max(Math.abs(dlat),Math.abs(dlon));if(m>2){dlat*=2/m;dlon*=2/m}lat+=dlat;lon+=dlon;if(!Number.isFinite(lat)||!Number.isFinite(lon))return null}return null}
/** The tiles covering the corners' latitude/longitude box at zoom z; [] when more than max */
function imgTiles(corners,z,max=IMG_MAX_TILES){const xy=corners.map(c=>imgTileXY(c.lat,c.lon,z)),n=2**z,x0=Math.max(0,Math.floor(Math.min(...xy.map(p=>p.x)))),x1=Math.min(n-1,Math.floor(Math.max(...xy.map(p=>p.x)))),y0=Math.max(0,Math.floor(Math.min(...xy.map(p=>p.y)))),y1=Math.min(n-1,Math.floor(Math.max(...xy.map(p=>p.y))));
 if(!(x1>=x0&&y1>=y0)||(x1-x0+1)*(y1-y0+1)>max)return [];const out=[];for(let y=y0;y<=y1;y++)for(let x=x0;x<=x1;x++)out.push({z,x,y});return out}
/** SVG matrix(a b c d e f) that puts a 256 px tile with its corners NW, NE, SW at these screen points */
function imgMatrix(nw,ne,sw){return [(ne.x-nw.x)/256,(ne.y-nw.y)/256,(sw.x-nw.x)/256,(sw.y-nw.y)/256,nw.x,nw.y]}
/*img:end*/
if(typeof module!=='undefined')module.exports={IMG_MAX_Z,IMG_MAX_TILES,imgUrl,imgTileXY,imgLatLon,imgMPerPx,imgZoom,imgInverse,imgTiles,imgMatrix};
