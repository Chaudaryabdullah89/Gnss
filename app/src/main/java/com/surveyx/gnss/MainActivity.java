package com.surveyx.gnss;
import android.Manifest;
import android.app.Activity;
import android.bluetooth.*;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.*;
import android.database.Cursor;
import android.net.Uri;
import android.provider.MediaStore;
import android.os.*;
import android.webkit.*;
import android.view.WindowInsets;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.*;
import javax.net.ssl.*;
public class MainActivity extends Activity {
 private WebView web; private LocationManager lm; private boolean gpsOn=false; private volatile boolean active=true;
 private static final int LOC=1,BT=2,SAVE=3,OPEN=4;
 private static final String ENTRY="file:///android_asset/index.html";
 private final ExecutorService workers=Executors.newCachedThreadPool();
 private final ExecutorService tiles=Executors.newFixedThreadPool(4);
 /* Updates: every release on GitHub carries latest.json (versionCode, versionName, url, sha256, size, notes) and the
 APK, signed with the same release key. The app checks it, downloads the APK, checks its SHA-256 and hands it to
 Android's PackageInstaller, which asks the user to confirm. */
 private static final String UPDATE_FEED="https://github.com/Chaudaryabdullah89/Gnss/releases/latest/download/latest.json";
 private static final String UPDATE_FROM="https://github.com/Chaudaryabdullah89/Gnss/releases/download/";
 private static final String INSTALL_ACTION="com.surveyx.gnss.INSTALL_STATUS";
 private volatile String updUrl,updSha,updName; private volatile long updSize; private volatile boolean updBusy;
 private android.content.BroadcastReceiver installDone;
 private long myVersion(){try{return getPackageManager().getPackageInfo(getPackageName(),0).getLongVersionCode();}catch(Exception e){return 0;}}
 private static byte[] readAll(InputStream in)throws IOException{try(InputStream i=in;ByteArrayOutputStream o=new ByteArrayOutputStream()){byte[] buf=new byte[16384];int r;while((r=i.read(buf))>0){o.write(buf,0,r);if(o.size()>3000000)throw new IOException("too large");}return o.toByteArray();}}
 private static void count(File f,long[] n){File[] k=f.listFiles();if(k==null)return;for(File c:k){if(c.isDirectory())count(c,n);else{n[0]++;n[1]+=c.length();}}}
 private static void delete(File f){File[] k=f.listFiles();if(k!=null)for(File c:k)delete(c);f.delete();}
 private volatile BluetoothSocket receiver; private volatile OutputStream receiverOut; private volatile Socket correction;
 private volatile String latestGga; private volatile long ggaAt;
 private volatile int receiverGeneration=0, correctionGeneration=0;
 private final Object writeLock=new Object(); private String pendingText,pendingAddress;
 @Override public void onCreate(Bundle state){super.onCreate(state);lm=(LocationManager)getSystemService(LOCATION_SERVICE);web=new WebView(this);web.setBackgroundColor(0xffeef2f7);web.getSettings().setJavaScriptEnabled(true);web.getSettings().setDomStorageEnabled(true);web.getSettings().setAllowFileAccess(false);web.getSettings().setAllowContentAccess(false);web.getSettings().setAllowFileAccessFromFileURLs(false);web.getSettings().setAllowUniversalAccessFromFileURLs(false);web.getSettings().setBlockNetworkLoads(true);web.getSettings().setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);web.setWebChromeClient(new WebChromeClient());web.setWebViewClient(new WebViewClient(){@Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return !r.getUrl().toString().startsWith(ENTRY+"#")&&!r.getUrl().toString().equals(ENTRY);}});web.addJavascriptInterface(new Bridge(),"Android");/* Keep the app out from under the status bar, camera cut-out and navigation bar on every Android version
 (edge-to-edge is forced on Android 15+ and some phones do it earlier). The WebView sits in a frame and the
 frame gets the padding: a WebView ignores its own padding when it draws the page, so padding the WebView
 left the header (fix and accuracy at the top right) under the status bar. The strip is the header's navy. */
 android.widget.FrameLayout root=new android.widget.FrameLayout(this);root.setBackgroundColor(0xff0b2a35);root.addView(web,new android.widget.FrameLayout.LayoutParams(-1,-1));setContentView(root);getWindow().getDecorView().setBackgroundColor(0xff0b2a35);
 root.setOnApplyWindowInsetsListener((v,insets)->{int l,t,r,b;if(Build.VERSION.SDK_INT>=30){android.graphics.Insets i=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());l=i.left;t=i.top;r=i.right;b=i.bottom;}else{l=insets.getSystemWindowInsetLeft();t=insets.getSystemWindowInsetTop();r=insets.getSystemWindowInsetRight();b=insets.getSystemWindowInsetBottom();}v.setPadding(l,t,r,b);/* used here, so the page's env(safe-area-inset-*) stays 0 and nothing is added twice */return Build.VERSION.SDK_INT>=30?WindowInsets.CONSUMED:insets.consumeSystemWindowInsets();});
 root.requestApplyInsets();
 installDone=new android.content.BroadcastReceiver(){@Override public void onReceive(android.content.Context ctx,Intent it){int st=it.getIntExtra(android.content.pm.PackageInstaller.EXTRA_STATUS,-999);
  if(st==android.content.pm.PackageInstaller.STATUS_PENDING_USER_ACTION){Intent confirm=it.getParcelableExtra(Intent.EXTRA_INTENT);if(confirm!=null){confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);try{startActivity(confirm);}catch(Exception e){status("updateStatus","Could not open the installer.");}}}
  else if(st==android.content.pm.PackageInstaller.STATUS_SUCCESS)status("updateStatus","Updated.");
  else if(st==android.content.pm.PackageInstaller.STATUS_FAILURE_ABORTED)status("updateStatus","Update cancelled.");
  else if(st==android.content.pm.PackageInstaller.STATUS_FAILURE_CONFLICT||st==android.content.pm.PackageInstaller.STATUS_FAILURE_INCOMPATIBLE)status("updateStatus","This copy was installed from a test build signed with another key, so Android will not update it. Sign in under More › Account (or save a backup with Map › Export & import › Backup (JSON)), uninstall the app once, install the new version from GitHub Releases, and sign in again (or import the backup). Later updates then install over it.");
  else status("updateStatus","Update not installed: "+it.getStringExtra(android.content.pm.PackageInstaller.EXTRA_STATUS_MESSAGE));}};
 android.content.IntentFilter inf=new android.content.IntentFilter(INSTALL_ACTION);if(Build.VERSION.SDK_INT>=33)registerReceiver(installDone,inf,android.content.Context.RECEIVER_NOT_EXPORTED);else registerReceiver(installDone,inf);
 web.loadUrl(ENTRY);}
 private void call(String method,String json){runOnUiThread(()->{if(web!=null&&!isFinishing())web.evaluateJavascript("window."+method+" && window."+method+"("+json+")",null);});}
 private void status(String method,String s){call(method,JSONObject.quote(s));}
 private boolean has(String permission){return checkSelfPermission(permission)==PackageManager.PERMISSION_GRANTED;}
 private boolean btAllowed(){return Build.VERSION.SDK_INT<31||has(Manifest.permission.BLUETOOTH_CONNECT);}
 private final LocationListener listener=new LocationListener(){@Override public void onLocationChanged(Location p){if(!gpsOn)return;try{JSONObject j=new JSONObject();j.put("lat",p.getLatitude());j.put("lon",p.getLongitude());j.put("alt",p.hasAltitude()?p.getAltitude():JSONObject.NULL);j.put("acc",p.hasAccuracy()?p.getAccuracy():JSONObject.NULL);j.put("time",p.getTime());j.put("quality",1);j.put("source","phone");j.put("heightRef","phone ellipsoidal");call("phoneFix",j.toString());}catch(JSONException ignored){}}@Override public void onProviderDisabled(String p){status("phoneError","Location provider disabled");}@Override public void onProviderEnabled(String p){}@Override public void onStatusChanged(String p,int s,Bundle b){}};
 /** The satellites the phone's GNSS chip sees (also before it has a fix): system, id, signal, elevation, azimuth, used in the fix */
 private final GnssStatus.Callback gnssStatus=new GnssStatus.Callback(){@Override public void onSatelliteStatusChanged(GnssStatus st){if(!gpsOn)return;try{JSONArray arr=new JSONArray();for(int i=0;i<st.getSatelliteCount();i++){JSONObject j=new JSONObject();j.put("c",st.getConstellationType(i));j.put("id",st.getSvid(i));j.put("cn0",st.getCn0DbHz(i));j.put("el",st.getElevationDegrees(i));j.put("az",st.getAzimuthDegrees(i));j.put("u",st.usedInFix(i));arr.put(j);}call("satStatus",arr.toString());}catch(JSONException ignored){}}};
 private void startGps(){if(!active)return;if(!has(Manifest.permission.ACCESS_FINE_LOCATION)){requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},LOC);return;}stopGps();try{if(!lm.isProviderEnabled(LocationManager.GPS_PROVIDER)){status("phoneError","Enable precise location / GPS in Android settings");return;}gpsOn=true;lm.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000,0f,listener,Looper.getMainLooper());try{lm.registerGnssStatusCallback(gnssStatus,new Handler(Looper.getMainLooper()));}catch(Exception ignored){}status("phoneError","Waiting for phone GNSS fix");}catch(Exception e){gpsOn=false;status("phoneError","Cannot start GPS: "+e.getMessage());}}
 private void stopGps(){gpsOn=false;try{lm.removeUpdates(listener);}catch(Exception ignored){}try{lm.unregisterGnssStatusCallback(gnssStatus);}catch(Exception ignored){}}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==LOC){if(has(Manifest.permission.ACCESS_FINE_LOCATION))startGps();else status("phoneError","Precise location permission is required");}else if(r==BT){if(btAllowed()){if(pendingAddress!=null){String a=pendingAddress;pendingAddress=null;connect(a);}else list();}else{pendingAddress=null;status("receiverStatus","Bluetooth permission denied");}}}
 private BluetoothAdapter adapter(){BluetoothManager m=(BluetoothManager)getSystemService(BLUETOOTH_SERVICE);return m==null?null:m.getAdapter();}
 private void list(){if(!btAllowed()){pendingAddress=null;requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT},BT);return;}try{BluetoothAdapter b=adapter();if(b==null||!b.isEnabled()){status("receiverStatus","Enable Bluetooth first");return;}JSONArray arr=new JSONArray();for(BluetoothDevice d:b.getBondedDevices()){JSONObject j=new JSONObject();j.put("name",d.getName()==null?"Receiver":d.getName());j.put("address",d.getAddress());arr.put(j);}call("pairedDevices",arr.toString());}catch(Exception e){status("receiverStatus","Bluetooth unavailable: "+e.getMessage());}}
 private static void close(Closeable s){try{if(s!=null)s.close();}catch(IOException ignored){}}
 private synchronized void disconnect(){receiverGeneration++;stopCorrections(false);BluetoothSocket s=receiver;receiver=null;receiverOut=null;latestGga=null;close(s);status("receiverStatus","Disconnected");}
 private void connect(String address){if(!active)return;if(!btAllowed()){pendingAddress=address;requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT},BT);return;}disconnect();int gen=receiverGeneration;status("receiverStatus","Connecting");workers.execute(()->{BluetoothSocket s=null;try{BluetoothAdapter b=adapter();if(b==null||!b.isEnabled())throw new IOException("Bluetooth is off");BluetoothDevice d=b.getRemoteDevice(address);s=d.createRfcommSocketToServiceRecord(UUID.fromString("00001101-0000-1000-8000-00805F9B34FB"));synchronized(this){if(gen!=receiverGeneration)return;receiver=s;}s.connect();synchronized(this){if(gen!=receiverGeneration)return;receiverOut=s.getOutputStream();}status("receiverStatus","Connected");BufferedReader in=new BufferedReader(new InputStreamReader(s.getInputStream(),StandardCharsets.US_ASCII));String line;while(gen==receiverGeneration&&(line=in.readLine())!=null){if(line.length()>300||!validNmea(line))continue;if(line.matches("^\\$[A-Z]{2}GGA,.*")){latestGga=line;ggaAt=SystemClock.elapsedRealtime();}status("receiverLine",line);}if(gen==receiverGeneration)throw new EOFException("Receiver disconnected");}catch(Exception e){if(gen==receiverGeneration){receiverOut=null;stopCorrections(false);status("receiverStatus","Disconnected: "+e.getMessage());}}finally{close(s);synchronized(this){if(gen==receiverGeneration){receiver=null;receiverOut=null;latestGga=null;}}}});}
 private static boolean validNmea(String s){if(!s.startsWith("$")||s.length()<5||s.charAt(s.length()-3)!='*')return false;int x=0;for(int i=1;i<s.length()-3;i++)x^=s.charAt(i);try{return x==Integer.parseInt(s.substring(s.length()-2),16);}catch(Exception e){return false;}}
 private synchronized void stopCorrections(boolean announce){correctionGeneration++;Socket s=correction;correction=null;close(s);if(announce)status("correctionStatus","Corrections stopped");}
 private static String readLine(InputStream in)throws IOException{ByteArrayOutputStream b=new ByteArrayOutputStream();while(b.size()<8192){int x=in.read();if(x<0)throw new EOFException("Caster closed handshake");if(x=='\n')return b.toString("US-ASCII").replace("\r","");b.write(x);}throw new IOException("Caster header too long");}
 private void startCorrections(String host,int port,String mount,String user,String pass,boolean tls){if(!active||receiverOut==null){status("correctionStatus","Connect receiver first");return;}if(!host.matches("[A-Za-z0-9.-]+")||!mount.matches("[-A-Za-z0-9_.~]+")||port<1||port>65535){status("correctionStatus","Invalid caster settings");return;}stopCorrections(false);int gen=correctionGeneration;status("correctionStatus","Connecting to caster");workers.execute(()->{Socket s=null;try{Socket plain=new Socket();s=plain;synchronized(this){if(gen!=correctionGeneration)return;correction=s;}plain.connect(new InetSocketAddress(host,port),10000);plain.setSoTimeout(15000);if(tls){SSLSocket ssl=(SSLSocket)((SSLSocketFactory)SSLSocketFactory.getDefault()).createSocket(plain,host,port,true);SSLParameters params=ssl.getSSLParameters();params.setEndpointIdentificationAlgorithm("HTTPS");ssl.setSSLParameters(params);ssl.startHandshake();s=ssl;synchronized(this){if(gen!=correctionGeneration)return;correction=s;}}if(gen!=correctionGeneration)return;InputStream in=new BufferedInputStream(s.getInputStream());OutputStream out=s.getOutputStream();String auth=android.util.Base64.encodeToString((user+":"+pass).getBytes(StandardCharsets.UTF_8),android.util.Base64.NO_WRAP);String req="GET /"+mount+" HTTP/1.0\r\nUser-Agent: NTRIP SurveyX/2.0\r\nHost: "+host+":"+port+"\r\nAuthorization: Basic "+auth+"\r\nConnection: close\r\n\r\n";out.write(req.getBytes(StandardCharsets.US_ASCII));out.flush();String response=readLine(in);if(response.startsWith("HTTP/")){if(!response.matches("HTTP/\\S+ 200(?: .*)?"))throw new IOException("Caster rejected request: "+response);String h;int count=0;while(!(h=readLine(in)).isEmpty()){if(++count>100)throw new IOException("Too many headers");String lower=h.toLowerCase(java.util.Locale.ROOT);if(lower.startsWith("transfer-encoding:")&&lower.contains("chunked"))throw new IOException("Chunked NTRIP v2 not supported");if(lower.startsWith("content-type:")&&lower.contains("text/"))throw new IOException("Caster returned text, not corrections");}}else if(!response.equals("ICY 200 OK"))throw new IOException("Caster rejected request: "+response);s.setSoTimeout(1000);status("correctionStatus","Caster accepted; waiting for correction bytes");byte[] buf=new byte[4096];long bytes=0,lastGga=0,lastReport=0,lastData=SystemClock.elapsedRealtime();while(gen==correctionGeneration&&receiverOut!=null){long now=SystemClock.elapsedRealtime();String gga=latestGga;if(gga!=null&&now-ggaAt<15000&&now-lastGga>=5000){out.write((gga+"\r\n").getBytes(StandardCharsets.US_ASCII));out.flush();lastGga=now;}try{int n=in.read(buf);if(n<0)throw new EOFException("Caster stream ended");if(gen!=correctionGeneration)break;OutputStream target=receiverOut;if(target==null)throw new IOException("Receiver disconnected");synchronized(writeLock){target.write(buf,0,n);target.flush();}bytes+=n;lastData=now;if(now-lastReport>2000){status("correctionStatus","Forwarded "+bytes+" correction bytes; verify receiver fix status");lastReport=now;}}catch(SocketTimeoutException timeout){if(now-lastData>30000)throw new IOException("No corrections received for 30 seconds");}}}catch(Exception e){if(gen==correctionGeneration)status("correctionStatus","Corrections ended: "+e.getMessage());}finally{close(s);if(gen==correctionGeneration)correction=null;}});}
 public class Bridge{
 /* Satellite imagery for the Map plan: Esri World Imagery tiles from the free public service (no key), fetched once and kept
 in the app's files (imagery/z/x/y.jpg) so they show offline in the field. The page asks with tile(); the answer comes
 back as window.tileReady({z,x,y,data|error}), data being a data: URL (the WebView itself loads nothing from the network). */
 @JavascriptInterface public void tile(int z,int x,int y,String key){if(z<1||z>20||x<0||y<0||x>=(1<<z)||y>=(1<<z))return;tiles.execute(()->{JSONObject j=new JSONObject();try{j.put("z",z);j.put("x",x);j.put("y",y);File f=tileFile(z,x,y);byte[] b=null;
  if(f.isFile()&&f.length()>0){b=readAll(new FileInputStream(f));if(isNoData("",b)){f.delete();b=null;}}/* grey tiles kept by 2.9.0-2.10.2 */
  if(b==null){b=fetchTile(z,x,y);
   /* Esri has no picture here at this zoom (its grey "Map data not yet available" tile): enlarge the matching part of a
   less detailed tile instead, up to 5 levels up, as web maps do past their last zoom. */
   for(int d=1;b==null&&d<=5&&z-d>=1;d++){int pz=z-d,px=x>>d,py=y>>d;File pf=tileFile(pz,px,py);byte[] pb=pf.isFile()&&pf.length()>0?readAll(new FileInputStream(pf)):null;if(pb!=null&&isNoData("",pb)){pf.delete();pb=null;}if(pb==null)pb=fetchTile(pz,px,py);if(pb==null)continue;
    if(!pf.isFile())save(pf,pb);b=enlarge(pb,d,x-(px<<d),y-(py<<d));}
   if(b==null)j.put("error","No imagery here");else save(f,b);}
  if(b!=null&&b.length>0)j.put("data","data:image/jpeg;base64,"+android.util.Base64.encodeToString(b,android.util.Base64.NO_WRAP));}catch(Exception e){try{j.put("error",e instanceof IOException?"offline":"Imagery: "+e.getClass().getSimpleName());}catch(JSONException ignored){}}call("tileReady",j.toString());});}
 private File tileFile(int z,int x,int y){return new File(getFilesDir(),"imagery/"+z+"/"+x+"/"+y+".jpg");}
 /** One Esri World Imagery tile from the free public service; null for its "no data" tile */
 private byte[] fetchTile(int z,int x,int y)throws IOException{HttpURLConnection c=(HttpURLConnection)new URL("https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/"+z+"/"+y+"/"+x).openConnection();c.setConnectTimeout(10000);c.setReadTimeout(15000);c.setRequestProperty("User-Agent","SurveyX-GNSS");
  try{int code=c.getResponseCode();if(code==404)return null;String type=String.valueOf(c.getContentType());if(code!=200||!type.startsWith("image/"))throw new IOException("Imagery service error "+code);
   byte[] b=readAll(c.getInputStream());if(b.length==0||b.length>3000000)return null;if(isNoData(String.valueOf(c.getHeaderField("ETag")),b))return null;return b;}finally{c.disconnect();}}
 private static final String NO_DATA_SHA="9eafd300d61393184a4abc1d458564cfd1cd9b6f9c4e9c74687045c0a0e5b858";
 static boolean isNoData(String etag,byte[] b){if(etag.replace("\"","").matches("v{8,}f"))return true;if(b.length>4000)return false;try{byte[] h=java.security.MessageDigest.getInstance("SHA-256").digest(b);StringBuilder sb=new StringBuilder();for(byte v:h)sb.append(String.format("%02x",v));return NO_DATA_SHA.equals(sb.toString());}catch(Exception e){return false;}}
 /** The (qx,qy) part, 1/2^d of the width, of a 256 px tile, enlarged to 256 px */
 private static byte[] enlarge(byte[] jpg,int d,int qx,int qy){android.graphics.Bitmap src=android.graphics.BitmapFactory.decodeByteArray(jpg,0,jpg.length);if(src==null)return null;
  try{int n=1<<d,w=src.getWidth()/n,h=src.getHeight()/n;if(w<1||h<1)return null;android.graphics.Bitmap part=android.graphics.Bitmap.createBitmap(src,qx*w,qy*h,w,h);android.graphics.Bitmap big=android.graphics.Bitmap.createScaledBitmap(part,256,256,true);
   ByteArrayOutputStream o=new ByteArrayOutputStream();big.compress(android.graphics.Bitmap.CompressFormat.JPEG,88,o);if(big!=part)big.recycle();if(part!=src)part.recycle();return o.toByteArray();}finally{src.recycle();}}
 private static void save(File f,byte[] b){try{File d=f.getParentFile();if(d!=null)d.mkdirs();File t=new File(f.getPath()+".part");try(FileOutputStream o=new FileOutputStream(t)){o.write(b);}if(!t.renameTo(f))t.delete();}catch(IOException ignored){}}
 @JavascriptInterface public String imageryInfo(){long[] n=new long[2];count(new File(getFilesDir(),"imagery"),n);return n[0]+","+n[1];}
 @JavascriptInterface public void clearImagery(){workers.execute(()->{delete(new File(getFilesDir(),"imagery"));status("imageryCleared","ok");});}
 @JavascriptInterface public void checkUpdate(boolean quiet){workers.execute(()->{JSONObject r=new JSONObject();try{r.put("quiet",quiet);HttpURLConnection c=(HttpURLConnection)new URL(UPDATE_FEED).openConnection();c.setUseCaches(false);c.setConnectTimeout(10000);c.setReadTimeout(15000);c.setRequestProperty("User-Agent","SurveyX-GNSS");
  try{int code=c.getResponseCode();if(code==404){r.put("error","No release has been published yet.");call("updateInfo",r.toString());return;}if(code!=200)throw new IOException("HTTP "+code);
   byte[] b=readAll(c.getInputStream());if(b.length>100000)throw new IOException("feed too large");JSONObject j=new JSONObject(new String(b,StandardCharsets.UTF_8));
   long vc=j.getLong("versionCode");String url=j.getString("url"),sha=j.getString("sha256").toLowerCase(java.util.Locale.ROOT);long size=j.optLong("size",0);
   if(!url.startsWith(UPDATE_FROM)||!sha.matches("[0-9a-f]{64}"))throw new IOException("The update feed is not valid");
   boolean newer=vc>myVersion();if(newer){updUrl=url;updSha=sha;updSize=size;updName=j.optString("versionName","");}
   r.put("available",newer);r.put("latest",j.optString("versionName",""));r.put("notes",j.optString("notes",""));r.put("size",size);}finally{c.disconnect();}}
  catch(Exception e){try{r.put("error",e instanceof IOException&&e.getMessage()!=null&&e.getMessage().startsWith("The")?e.getMessage():"Could not check for updates (no internet?)");}catch(JSONException ignored){}}
  call("updateInfo",r.toString());});}
 @JavascriptInterface public void installUpdate(){workers.execute(()->{if(updBusy)return;if(updUrl==null){status("updateStatus","Check for updates first.");return;}
  if(!getPackageManager().canRequestPackageInstalls()){status("updateStatus","Allow SurveyX GNSS to install updates (the switch on the screen that opened), then come back and press Install again.");runOnUiThread(()->{try{startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())));}catch(Exception ignored){}});return;}
  updBusy=true;File f=new File(getCacheDir(),"update.apk");try{HttpURLConnection c=(HttpURLConnection)new URL(updUrl).openConnection();c.setConnectTimeout(15000);c.setReadTimeout(30000);c.setRequestProperty("User-Agent","SurveyX-GNSS");
   java.security.MessageDigest md=java.security.MessageDigest.getInstance("SHA-256");long got=0,total=updSize;int last=-1;
   try{if(c.getResponseCode()!=200)throw new IOException("Download failed (HTTP "+c.getResponseCode()+")");if(total<=0)total=c.getContentLengthLong();
    try(InputStream in=c.getInputStream();OutputStream o=new FileOutputStream(f)){byte[] buf=new byte[65536];int r;while((r=in.read(buf))>0){o.write(buf,0,r);md.update(buf,0,r);got+=r;if(got>150000000L)throw new IOException("Download too large");int pc=total>0?(int)(got*100/total):-1;if(pc/5!=last/5){last=pc;status("updateStatus","Downloading "+updName+"… "+(pc>=0?pc+" %":(got/1048576)+" MB"));}}}}finally{c.disconnect();}
   StringBuilder hex=new StringBuilder();for(byte x:md.digest())hex.append(String.format("%02x",x));if(!hex.toString().equals(updSha)){f.delete();throw new IOException("The download is damaged (checksum differs). Try again.");}
   status("updateStatus","Opening the installer…");android.content.pm.PackageInstaller pi=getPackageManager().getPackageInstaller();android.content.pm.PackageInstaller.SessionParams sp=new android.content.pm.PackageInstaller.SessionParams(android.content.pm.PackageInstaller.SessionParams.MODE_FULL_INSTALL);sp.setAppPackageName(getPackageName());sp.setSize(f.length());
   int id=pi.createSession(sp);try(android.content.pm.PackageInstaller.Session ss=pi.openSession(id)){try(InputStream in=new FileInputStream(f);OutputStream o=ss.openWrite("base.apk",0,f.length())){byte[] buf=new byte[65536];int r;while((r=in.read(buf))>0)o.write(buf,0,r);ss.fsync(o);}
    Intent i=new Intent(INSTALL_ACTION).setPackage(getPackageName());android.app.PendingIntent pend=android.app.PendingIntent.getBroadcast(MainActivity.this,id,i,android.app.PendingIntent.FLAG_UPDATE_CURRENT|android.app.PendingIntent.FLAG_MUTABLE);ss.commit(pend.getIntentSender());}}
  catch(Exception e){status("updateStatus",e instanceof IOException&&e.getMessage()!=null?e.getMessage():"Update failed: "+e.getClass().getSimpleName());}finally{updBusy=false;}});}
 // ---- SurveyX account and cloud save (website: /api/auth/device/*, /api/gnss/cloud). The session token stays in this app's private storage.
private static final String SITE="https://www.surveyxdigital.com";
private final ExecutorService cloudQ=Executors.newSingleThreadExecutor();
private volatile boolean signInCancel=false;
private android.content.SharedPreferences acct(){return getSharedPreferences("surveyx-account",MODE_PRIVATE);}
private static final class Http{int status;byte[] body=new byte[0];HttpURLConnection c;String text(){return new String(body,StandardCharsets.UTF_8);}JSONObject json(){try{return new JSONObject(text());}catch(Exception e){return new JSONObject();}}}
private Http http(String method,String path,byte[] body,String type,String[] headers,boolean auth)throws IOException{HttpURLConnection c=(HttpURLConnection)new URL(SITE+path).openConnection();c.setRequestMethod(method);c.setConnectTimeout(15000);c.setReadTimeout(60000);c.setInstanceFollowRedirects(false);c.setRequestProperty("User-Agent","SurveyX-GNSS/"+appVersion());c.setRequestProperty("Accept","application/json");
 String tok=acct().getString("token","");if(auth&&!tok.isEmpty())c.setRequestProperty("Authorization","Bearer "+tok);if(headers!=null)for(int i=0;i+1<headers.length;i+=2)c.setRequestProperty(headers[i],headers[i+1]);
 if(body!=null){c.setDoOutput(true);c.setRequestProperty("Content-Type",type);c.setFixedLengthStreamingMode(body.length);try(OutputStream o=c.getOutputStream()){o.write(body);}}
 Http h=new Http();h.c=c;h.status=c.getResponseCode();InputStream in=h.status>=400?c.getErrorStream():c.getInputStream();if(in!=null)try(InputStream i=in){h.body=readCapped(i,24_000_000);}return h;}
private static byte[] readCapped(InputStream in,int max)throws IOException{ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] buf=new byte[16384];int n;while((n=in.read(buf))>0){b.write(buf,0,n);if(b.size()>max)throw new IOException("Too large");}return b.toByteArray();}
private void signedOutHere(){acct().edit().clear().apply();}
@JavascriptInterface public String cloudAccount(){JSONObject j=new JSONObject();try{android.content.SharedPreferences a=acct();j.put("signedIn",!a.getString("token","").isEmpty());j.put("email",a.getString("email",""));j.put("name",a.getString("name",""));}catch(Exception ignored){}return j.toString();}
@JavascriptInterface public void cloudSignIn(){signInCancel=false;cloudQ.execute(()->{JSONObject out=new JSONObject();try{
 Http h=http("POST","/api/auth/device/start","{\"app\":\"SurveyX GNSS (Android)\"}".getBytes(StandardCharsets.UTF_8),"application/json",null,false);JSONObject r=h.json();
 if(h.status!=200||!r.has("poll")){out.put("error",r.optString("error","Couldn't reach surveyxdigital.com. Check the internet connection."));call("cloudSignInFailed",out.toString());return;}
 String code=r.getString("code"),poll=r.getString("poll");long until=System.currentTimeMillis()+Math.min(900,r.optInt("expiresIn",600))*1000L;
 out.put("code",code);call("cloudSignInCode",out.toString());
 String link=SITE+"/link?code="+code.replaceAll("[^A-Za-z0-9]","");runOnUiThread(()->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(link)));}catch(Exception ignored){}});
 JSONObject pb=new JSONObject();pb.put("poll",poll);byte[] pbody=pb.toString().getBytes(StandardCharsets.UTF_8);
 while(!signInCancel&&System.currentTimeMillis()<until){Thread.sleep(3000);if(signInCancel)break;Http p;try{p=http("POST","/api/auth/device/poll",pbody,"application/json",null,false);}catch(IOException e){continue;}
  JSONObject q=p.json();if(q.has("token")){JSONObject u=q.optJSONObject("user");if(u==null)u=new JSONObject();acct().edit().putString("token",q.getString("token")).putString("email",u.optString("email","")).putString("name",u.optString("name","")).apply();
   JSONObject ok=new JSONObject();ok.put("email",u.optString("email",""));ok.put("name",u.optString("name",""));call("cloudSignedIn",ok.toString());return;}
  if("expired".equals(q.optString("state"))||p.status==403){JSONObject f=new JSONObject();f.put("error",q.optString("error","The code expired. Press Sign in to get a new one."));call("cloudSignInFailed",f.toString());return;}}
 JSONObject f=new JSONObject();f.put("error",signInCancel?"Sign-in cancelled.":"The code expired. Press Sign in to get a new one.");call("cloudSignInFailed",f.toString());
}catch(Exception e){try{out.put("error","Couldn't reach surveyxdigital.com. Check the internet connection.");}catch(Exception ignored){}call("cloudSignInFailed",out.toString());}});}
/** Email and password sign-in in the app: op login {email,password}, register {name,email,password}, verify {challenge,code},
 *  resend {challenge}, forgot {email}. A reply with a session keeps its token here; the page only hears signedIn, email and name. */
@JavascriptInterface public void cloudAuth(String op,String json){final String path;switch(String.valueOf(op)){case "login":path="/api/auth/login";break;case "register":path="/api/auth/register";break;case "verify":path="/api/auth/verify-email";break;case "resend":path="/api/auth/resend-verify";break;case "forgot":path="/api/auth/forgot-password";break;default:return;}
 cloudQ.execute(()->{JSONObject out=new JSONObject();try{out.put("op",op);JSONObject body=new JSONObject(json==null?"{}":json);Http h=http("POST",path,body.toString().getBytes(StandardCharsets.UTF_8),"application/json",null,false);JSONObject r=h.json();
  out.put("status",h.status);for(String k:new String[]{"error","message","verifyRequired","challenge","sentTo","twoFactor","admin","googleOnly","restart","expired"})if(r.has(k))out.put(k,r.get(k));
  String tok=r.optString("token","");if(h.status==200&&!tok.isEmpty()){JSONObject u=r.optJSONObject("user");if(u==null)u=new JSONObject();acct().edit().putString("token",tok).putString("email",u.optString("email","")).putString("name",u.optString("name","")).apply();out.put("signedIn",true);out.put("email",u.optString("email",""));out.put("name",u.optString("name",""));}
 }catch(Exception e){try{out.put("status",0);out.put("error","Couldn't reach surveyxdigital.com. Check the internet connection.");}catch(Exception ignored){}}call("authResult",out.toString());});}
@JavascriptInterface public void cloudCancelSignIn(){signInCancel=true;}
@JavascriptInterface public void cloudSignOut(){cloudQ.execute(()->{try{http("POST","/api/auth/logout",new byte[0],"application/json",null,true);}catch(Exception ignored){}signedOutHere();call("cloudSignedOut","{}");});}
private void cloudReply(String op,Http h,JSONObject extra){try{JSONObject r=h==null?new JSONObject():h.json();r.put("op",op);r.put("status",h==null?0:h.status);if(extra!=null)for(java.util.Iterator<String> k=extra.keys();k.hasNext();){String n=k.next();r.put(n,extra.get(n));}
 if(h!=null&&h.status==401)signedOutHere();call("cloudResult",r.toString());}catch(Exception ignored){}}
private void cloudFailed(String op){try{JSONObject r=new JSONObject();r.put("op",op);r.put("status",0);r.put("error","offline");call("cloudResult",r.toString());}catch(Exception ignored){}}
/** The account's latest save: { revision, savedAt, device, points } (revision 0: nothing saved yet) */
@JavascriptInterface public void cloudHead(){cloudQ.execute(()->{try{cloudReply("head",http("GET","/api/gnss/cloud",null,null,null,true),null);}catch(Exception e){cloudFailed("head");}});}
/** The account's latest save itself (unzipped JSON text) and its revision */
@JavascriptInterface public void cloudPull(){cloudQ.execute(()->{try{Http h=http("GET","/api/gnss/cloud?data=1",null,null,null,true);if(h.status!=200){cloudReply("pull",h,null);return;}
 byte[] raw;try(java.util.zip.GZIPInputStream g=new java.util.zip.GZIPInputStream(new ByteArrayInputStream(h.body))){raw=readCapped(g,60_000_000);}
 JSONObject x=new JSONObject();x.put("revision",Integer.parseInt(h.c.getHeaderField("X-Revision")));x.put("data",new String(raw,StandardCharsets.UTF_8));x.put("device",URLDecoder.decode(String.valueOf(h.c.getHeaderField("X-Device")),"UTF-8"));
 JSONObject r=new JSONObject();r.put("op","pull");r.put("status",200);for(java.util.Iterator<String> k=x.keys();k.hasNext();){String n=k.next();r.put(n,x.get(n));}call("cloudResult",r.toString());
}catch(Exception e){cloudFailed("pull");}});}
/** Save this phone's copy, made from revision `base`: 200 { head } or 409 { conflict } */
@JavascriptInterface public void cloudPush(String json,int base,int points){cloudQ.execute(()->{try{ByteArrayOutputStream b=new ByteArrayOutputStream();try(java.util.zip.GZIPOutputStream g=new java.util.zip.GZIPOutputStream(b)){g.write(json.getBytes(StandardCharsets.UTF_8));}
 String dev=(Build.MANUFACTURER+" "+Build.MODEL).trim();
 cloudReply("push",http("PUT","/api/gnss/cloud",b.toByteArray(),"application/gzip",new String[]{"X-Base-Revision",String.valueOf(base),"X-Points",String.valueOf(points),"X-Device",URLEncoder.encode(dev,"UTF-8")},true),null);
}catch(Exception e){cloudFailed("push");}});}
/** Remove the account's cloud copy (the points on this phone stay) */
@JavascriptInterface public void cloudDelete(){cloudQ.execute(()->{try{cloudReply("delete",http("DELETE","/api/gnss/cloud",null,null,null,true),null);}catch(Exception e){cloudFailed("delete");}});}
@JavascriptInterface public String appVersion(){try{return getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(Exception e){return "";}}
 @JavascriptInterface public void startPhone(){runOnUiThread(()->startGps());}
 @JavascriptInterface public void stopPhone(){runOnUiThread(()->stopGps());}
 @JavascriptInterface public void listPaired(){runOnUiThread(()->list());}
 @JavascriptInterface public void connectReceiver(String address){runOnUiThread(()->connect(address));}
 @JavascriptInterface public void disconnectReceiver(){runOnUiThread(()->disconnect());}
 @JavascriptInterface public void startNtrip(String h,int p,String m,String u,String pw,boolean tls){runOnUiThread(()->startCorrections(h,p,m,u,pw,tls));}
 @JavascriptInterface public void stopNtrip(){runOnUiThread(()->stopCorrections(true));}
 @JavascriptInterface public void saveFile(String name,String mime,String text){runOnUiThread(()->{if(pendingText!=null){status("fileStatus","Finish the current export first");return;}if(text.length()>10000000){status("fileStatus","Export too large");return;}pendingText=text;try{Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType(mime);i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_TITLE,name);startActivityForResult(i,SAVE);}catch(Exception e){pendingText=null;status("fileStatus","Cannot open save dialog");}});}
 /** The file type for a name, so Android keeps the name as it is (no extra .txt) */
 private static String mimeFor(String name){int d=name.lastIndexOf('.');if(d>=0){String m=MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substring(d+1).toLowerCase(java.util.Locale.ROOT));if(m!=null)return m;}return "application/octet-stream";}
 /** Saves a file straight into Downloads/SurveyX on the phone (no permission and no dialog), then optionally offers it to other apps */
 @JavascriptInterface public void saveToDevice(String name,String mime,String text,boolean share){workers.execute(()->{if(text==null){status("fileStatus","Nothing to save");return;}if(text.length()>10000000){status("fileStatus","Export too large");return;}
  String safe=(name==null?"SurveyX.txt":name).replaceAll("[^A-Za-z0-9._-]","_");if(safe.isEmpty()||safe.startsWith("."))safe="SurveyX_"+safe;final String type=mimeFor(safe);Uri uri=null;
  try{ContentValues v=new ContentValues();v.put(MediaStore.MediaColumns.DISPLAY_NAME,safe);v.put(MediaStore.MediaColumns.MIME_TYPE,type);v.put(MediaStore.MediaColumns.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS+"/SurveyX");v.put(MediaStore.MediaColumns.IS_PENDING,1);
   uri=getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,v);if(uri==null)throw new IOException("Android would not create the file");
   try(OutputStream o=getContentResolver().openOutputStream(uri,"wt")){if(o==null)throw new IOException("No output stream");o.write(text.getBytes(StandardCharsets.UTF_8));}
   ContentValues done=new ContentValues();done.put(MediaStore.MediaColumns.IS_PENDING,0);getContentResolver().update(uri,done,null,null);
   String shown=safe;try(Cursor c=getContentResolver().query(uri,new String[]{MediaStore.MediaColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst()&&c.getString(0)!=null)shown=c.getString(0);}
   final String fileName=shown;final Uri saved=uri;
   status("fileStatus","Saved: Downloads › SurveyX › "+fileName+(share?"":". Find it in the Files app."));
   if(share)runOnUiThread(()->{if(isFinishing())return;try{Intent i=new Intent(Intent.ACTION_SEND);i.setType(type);i.putExtra(Intent.EXTRA_STREAM,saved);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(i,"Share "+fileName));}catch(Exception e){status("fileStatus","Saved, but cannot open the share list: "+e.getMessage());}});
  }catch(Exception e){if(uri!=null){try{getContentResolver().delete(uri,null,null);}catch(Exception ignored){}}status("fileStatus","Could not save: "+e.getMessage());}});}
 @JavascriptInterface public void openUrl(String u){if(u==null||!u.startsWith("https://www.surveyxdigital.com/")||u.length()>500)return;runOnUiThread(()->{try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(u)));}catch(Exception ignored){}});}
 @JavascriptInterface public void openFile(){runOnUiThread(()->{try{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,OPEN);}catch(Exception e){status("fileStatus","Cannot open file picker");}});}
 }
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==SAVE){String text=pendingText;pendingText=null;if(c!=RESULT_OK||d==null||text==null)return;Uri uri=d.getData();workers.execute(()->{try(OutputStream o=getContentResolver().openOutputStream(uri,"wt")){if(o==null)throw new IOException("No output stream");o.write(text.getBytes(StandardCharsets.UTF_8));status("fileStatus","Export saved");}catch(Exception e){status("fileStatus","Export failed: "+e.getMessage());}});}else if(r==OPEN&&c==RESULT_OK&&d!=null){Uri uri=d.getData();workers.execute(()->{try(InputStream in=getContentResolver().openInputStream(uri);ByteArrayOutputStream b=new ByteArrayOutputStream()){if(in==null)throw new IOException("No input stream");byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){if(b.size()+n>15000000)throw new IOException("File exceeds 15 MB");b.write(buf,0,n);}call("importText",JSONObject.quote(b.toString("UTF-8")));}catch(Exception e){status("fileStatus","Import failed: "+e.getMessage());}});}}
 @Override protected void onResume(){super.onResume();active=true;}
 @Override protected void onStop(){active=false;stopGps();disconnect();if(web!=null)web.evaluateJavascript("window.foregroundStopped && window.foregroundStopped()",null);super.onStop();}
 @Override protected void onDestroy(){if(installDone!=null){try{unregisterReceiver(installDone);}catch(Exception ignored){}installDone=null;}stopGps();disconnect();workers.shutdownNow();if(web!=null){web.removeJavascriptInterface("Android");web.destroy();web=null;}super.onDestroy();}
}
