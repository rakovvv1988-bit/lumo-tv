package app.lumotv.lan;

import android.app.*;
import android.content.*;
import android.media.AudioManager;
import android.net.*;
import android.os.*;
import android.provider.Settings;
import java.io.*;
import java.net.*;
import java.security.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;
import fi.iki.elonen.NanoHTTPD;
import fi.iki.elonen.NanoHTTPD.Response.Status;

public class Bridge extends Service {
 static volatile String host="",pin="",error="Подключение к сети…";
 static final SecureRandom rng=new SecureRandom();
 static final int PORT=8787;
 Handler h=new Handler(Looper.getMainLooper());
 Server server;
 AudioManager audio;
 Updates updates;
 Philips tv; Glow glow;
 SharedPreferences prefs;
 static String code(){return String.format(Locale.US,"%06d",rng.nextInt(1000000));}
 static synchronized void reset(Context c){
  SharedPreferences p=c.getSharedPreferences("private",0);SharedPreferences.Editor ed=p.edit();
  for(String k:p.getAll().keySet())if(k.startsWith("phone.")||k.startsWith("guest."))ed.remove(k);
  ed.apply();pin=code();
 }
 public IBinder onBind(Intent intent){return null;}
 public void onCreate(){
  super.onCreate();NotificationManager nm=getSystemService(NotificationManager.class);
  nm.createNotificationChannel(new NotificationChannel("remote","Пульт",NotificationManager.IMPORTANCE_LOW));
  startForeground(21,new Notification.Builder(this,"remote").setContentTitle("Lumo TV").setContentText("Пульт доступен в домашней сети").setSmallIcon(android.R.drawable.ic_media_play).setOngoing(true).build());
  prefs=getSharedPreferences("private",0);prefs.edit().putBoolean("start",true).apply();
  pin=code();audio=getSystemService(AudioManager.class);
  try{tv=new Philips(prefs);glow=new Glow(tv);}catch(Exception ignored){}
  updates=new Updates(this);check.run();
 }
 public int onStartCommand(Intent i,int flags,int id){return START_STICKY;}
 public void onDestroy(){if(glow!=null)glow.stop();h.removeCallbacksAndMessages(null);if(server!=null)server.stop();host="";pin="";super.onDestroy();}
 String address(){
  ConnectivityManager cm=getSystemService(ConnectivityManager.class);
  Network n=cm.getActiveNetwork();if(n==null)return "";
  NetworkCapabilities caps=cm.getNetworkCapabilities(n);LinkProperties lp=cm.getLinkProperties(n);
  if(lp==null||caps==null||!(caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)||caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)))return "";
  for(LinkAddress l:lp.getLinkAddresses()){InetAddress a=l.getAddress();if(a instanceof Inet4Address&&a.isSiteLocalAddress())return a.getHostAddress();}return "";
 }
 final Runnable check=new Runnable(){public void run(){
  try{
   String a=address();if(!a.isEmpty())updates.poll(false);if(!a.equals(host)||server==null){
    if(server!=null){server.stop();server=null;}host="";
    if(a.isEmpty())error="Подключи Wi-Fi или Ethernet";
    else{Server s=new Server(a);s.start(5000,false);server=s;host=a;error="";}
   }
  }catch(Exception e){error="Проверь сеть и открой Lumo снова";}
  h.postDelayed(this,5000);
 }};
 JSONObject status()throws Exception{
  StatFs disk=new StatFs(Environment.getDataDirectory().getPath());
  return new JSONObject().put("mobile",updates.version()).put("updateState",updates.state).put("rate",glow==null?0:glow.rate).put("scene",glow==null?"":glow.scene).put("fault",glow==null?"":glow.fault).put("strength",glow==null?75:glow.strength).put("model",Build.MODEL).put("os",Build.VERSION.RELEASE).put("player",Main.player)
   .put("volume",audio.getStreamVolume(3)).put("muted",audio.isStreamMute(3)).put("paired",tv!=null&&tv.secret!=null)
   .put("total",disk.getTotalBytes()).put("free",disk.getAvailableBytes());
 }
 static JSONObject err(String e)throws JSONException{return new JSONObject().put("error",e);}
 <T> T ui(Callable<T> c)throws Exception{FutureTask<T> f=new FutureTask<>(c);h.post(f);return f.get(3,TimeUnit.SECONDS);}
 JSONObject command(String a,String v)throws Exception{
  Main old=Main.active.get();
  if(a.equals("checkWeb")){updates.poll(true);return status();}
  if(a.equals("status"))return status();
  if(a.equals("answer")){if(Main.answer.equals("error"))return err("Приёмник не поддерживает поток");return new JSONObject().put("answer",Main.answer);}
  if(a.equals("stop")){if(old!=null)ui(()->{if(old.video!=null||old.web!=null)old.home();return true;});return status();}
  if(a.matches("video|offer|apps|settings|storage|youtube")&&!Main.visible&&tv!=null&&tv.secret!=null){
   try{
    JSONObject component=new JSONObject().put("packageName",getPackageName()).put("className",Main.class.getName());
    synchronized(tv){tv.post("activities/launch",new JSONObject().put("intent",new JSONObject().put("component",component)),tv.secret);}
    for(int i=0;i<20&&!Main.visible;i++)Thread.sleep(100);
   }catch(Exception ignored){}
  }
  Main m=Main.active.get();
  if(a.equals("video")||a.equals("offer")){
   if(m==null||!Main.visible)return err("Сначала открой Lumo на ТВ");
   if(a.equals("video")){
    Uri u=Uri.parse(v);if(!"https".equals(u.getScheme())||u.getHost()==null||u.getUserInfo()!=null||v.length()>4096)return err("Нужна прямая HTTPS-ссылка");
    ui(()->{m.play(v);return true;});
   }else{if(!v.startsWith("v=0")||!v.contains("m=video"))return err("Нет видеодорожки");ui(()->{m.receive(v);return true;});}
   return status();
  }
  if(a.matches("apps|storage|settings|youtube")){
   if(m==null||!Main.visible)return err("Открой Lumo на ТВ для запуска приложения");
   boolean ok=ui(()->{
    Intent i=a.equals("youtube")?getPackageManager().getLeanbackLaunchIntentForPackage("com.google.android.youtube.tv"):new Intent(a.equals("apps")?Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS:a.equals("storage")?Settings.ACTION_INTERNAL_STORAGE_SETTINGS:Settings.ACTION_SETTINGS);
    if(i==null)return false;
    try{m.startActivity(i);return true;}catch(Exception ex){return false;}
   });return ok?status():err("Этот раздел недоступен. Открой общие настройки ТВ.");
  }
  if(a.equals("key")){
   if(m!=null&&Main.visible&&ui(()->m.media(v)))return status();
   if(v.matches("VolumeUp|VolumeDown|Mute")&&!audio.isVolumeFixed()){
    audio.adjustStreamVolume(3,v.equals("VolumeUp")?1:v.equals("VolumeDown")?-1:AudioManager.ADJUST_TOGGLE_MUTE,AudioManager.FLAG_SHOW_UI);return status();
   }
  }
  if(tv==null)return err("Модуль Philips недоступен");
  synchronized(tv){
   try{
    if(a.equals("pair"))tv.pair();
    else if(a.equals("grant"))tv.grant(v);
    else if(tv.secret==null)return new JSONObject().put("needPair",true);
    else if(a.equals("level"))return glow.level("");
    else if(a.equals("dim"))return glow.level("live:"+v);
    else if(a.equals("scene")){tv.lastColor=0;return glow.start(v);}
    else if(a.equals("strength"))glow.strength=Math.min(100,Math.max(1,Integer.parseInt(v)));
    else{if(a.equals("light")||a.equals("color")||v.equals("Standby")||v.equals("AmbilightOnOff"))glow.stop();tv.send(a,v);}
   }catch(Exception e){return err(a.equals("grant")?"Проверь код Philips или запроси новый PIN.":a.equals("pair")?"Philips не ответил на запрос PIN. Проверь доступность JointSPACE v6 на этой прошивке.":"Philips не подтвердил команду. Проверь сопряжение и поддержку этой функции.");}
  }
  return status();
 }
 final class Server extends NanoHTTPD {
  int attempts;long until;
  final String authority;
  Server(String ip){super(ip,PORT);authority=ip+":"+PORT;}
  Response reply(Status s,JSONObject o){
   Response r=newFixedLengthResponse(s,"application/json; charset=utf-8",o.toString());r.addHeader("Cache-Control","no-store");return r;
  }
  synchronized Response login(String v)throws Exception{
   long now=SystemClock.elapsedRealtime();
   if(!Main.visible||pin.isEmpty())return reply(Status.FORBIDDEN,err("Открой Lumo на ТВ"));
   if(now<until)return reply(Status.FORBIDDEN,err("Подожди минуту перед новой попыткой"));
   if(!pin.equals(v)){if(++attempts>=5){attempts=0;until=now+60000;pin=code();}return reply(Status.FORBIDDEN,err("Неверный код. Посмотри на экран ТВ."));}
   pin=code();attempts=0;return session(false);
  }
  String ticket="",issuer="";
  long expires;
  synchronized Response share(String a,String k,String v)throws Exception{
   synchronized(Bridge.class){
    if(a.equals("join")){
     if(k!=null&&prefs.getBoolean("phone."+k,false))return reply(Status.OK,new JSONObject());
     if(ticket.isEmpty()||!ticket.equals(v)||SystemClock.elapsedRealtime()>=expires||!prefs.getBoolean("phone."+issuer,false))
      return reply(Status.FORBIDDEN,err("Код недействителен. Покажи новый QR на первом телефоне."));
     ticket="";
     return session(true);
    }
    if(!prefs.getBoolean("phone."+k,false)||prefs.getBoolean("guest."+k,false))
     return reply(Status.FORBIDDEN,err("Нужен основной пульт"));
    if(a.equals("cancel")){
     if(k.equals(issuer)&&ticket.equals(v))ticket="";
     return reply(Status.OK,new JSONObject());
    }
    if(a.equals("revoke")){
     ticket="";
     SharedPreferences.Editor ed=prefs.edit();
     for(String key:prefs.getAll().keySet())if(key.startsWith("guest.")&&prefs.getBoolean(key,false))ed.remove(key).remove("phone."+key.substring(6));
     ed.apply();return reply(Status.OK,new JSONObject());
    }
    issuer=k;ticket=UUID.randomUUID().toString();expires=SystemClock.elapsedRealtime()+120000;
    com.google.zxing.common.BitMatrix m=new com.google.zxing.MultiFormatWriter().encode("http://"+authority+"/#join="+ticket,com.google.zxing.BarcodeFormat.QR_CODE,1,1);
    StringBuilder bits=new StringBuilder();
    for(int y=0;y<m.getHeight();y++)for(int x=0;x<m.getWidth();x++)bits.append(m.get(x,y)?'1':'0');
    return reply(Status.OK,new JSONObject().put("bits",bits.toString()).put("ticket",ticket));
   }
  }
  Response session(boolean guest)throws Exception{
   String k=UUID.randomUUID().toString()+UUID.randomUUID();prefs.edit().putBoolean("phone."+k,true).putBoolean("guest."+k,guest).apply();
   Response r=reply(Status.OK,new JSONObject().put("ok",true));
   r.addHeader("Set-Cookie","lumo="+k+"; HttpOnly; SameSite=Strict; Path=/; Max-Age=31536000");return r;
  }
  public Response serve(IHTTPSession s){
   try{
    Map<String,String> headers=s.getHeaders();String path=s.getUri();
    if(!authority.equals(headers.get("host"))||!InetAddress.getByName(s.getRemoteIpAddress()).isSiteLocalAddress())return reply(Status.FORBIDDEN,err("Только локальная сеть"));
    if(s.getMethod()==Method.GET){
     if(path.equals("/"))path="/index.html";
     if(!path.matches("/(index[.]html|style[.]css|app[.]js|icon[.]svg|icon[.]png|small[.]png|app[.]webmanifest)"))return reply(Status.NOT_FOUND,err("Нет файла"));
     InputStream in=updates.asset(path.substring(1),path.equals("/index.html")?null:s.getParms().get("rev"));String mime=path.endsWith("html")?"text/html; charset=utf-8":path.endsWith("css")?"text/css; charset=utf-8":path.endsWith("js")?"application/javascript; charset=utf-8":path.endsWith("svg")?"image/svg+xml":path.endsWith("png")?"image/png":"application/manifest+json";
     Response r=newFixedLengthResponse(Status.OK,mime,in,in.available());r.addHeader("Cache-Control","no-store");r.addHeader("X-Frame-Options","DENY");r.addHeader("Referrer-Policy","no-referrer");r.addHeader("Content-Security-Policy","default-src 'self'; style-src 'self' 'unsafe-inline'; frame-ancestors 'none'; base-uri 'none'");return r;
    }
    if(!path.equals("/api")||s.getMethod()!=Method.POST||!"1".equals(headers.get("x-lumo"))||!("http://"+authority).equals(headers.get("origin")))return reply(Status.FORBIDDEN,err("Запрос отклонён"));
    int len=Integer.parseInt(headers.get("content-length"));if(len<2||len>65536)return reply(Status.BAD_REQUEST,err("Размер запроса"));
    byte[] data=new byte[len];new DataInputStream(s.getInputStream()).readFully(data);JSONObject j=new JSONObject(new String(data,"UTF-8"));
    String a=j.getString("action"),v=j.optString("value","");
    if(a.equals("login"))return login(v);
    String k=s.getCookies().read("lumo");
    if(a.equals("join"))return share(a,k,v);
    if(k==null||!prefs.getBoolean("phone."+k,false))return reply(Status.UNAUTHORIZED,err("Введи код с экрана ТВ"));
    if(a.equals("invite")||a.equals("cancel")||a.equals("revoke"))return share(a,k,v);
    boolean guest=prefs.getBoolean("guest."+k,false);
    if(guest&&(a.equals("pair")||a.equals("grant")))return reply(Status.FORBIDDEN,err("Сопряжение доступно на основном пульте"));
    if(a.equals("forget")){prefs.edit().remove("phone."+k).remove("guest."+k).apply();Response r=reply(Status.OK,new JSONObject());r.addHeader("Set-Cookie","lumo=; Max-Age=0; Path=/; HttpOnly; SameSite=Strict");return r;}
    return reply(Status.OK,command(a,v).put("guest",guest));
   }catch(Exception e){return newFixedLengthResponse(Status.BAD_REQUEST,"application/json; charset=utf-8","{\"error\":\"Не удалось выполнить команду\"}");}
  }
 }
}
