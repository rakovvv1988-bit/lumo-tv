package app.lumotv.lan;
import android.content.SharedPreferences;
import android.util.Base64;
import org.json.*;
import java.net.*;
import java.util.*;
import java.util.regex.*;
import java.io.*;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.SecretKeySpec;
import javax.net.ssl.*;
import java.security.cert.X509Certificate;

// JointSPACE v6 interoperability. The only TLS destination is the TV itself on loopback.
final class Philips {
 final SharedPreferences prefs;
 String id,secret,pending;
 long stamp;
 JSONObject device;
 final SSLSocketFactory factory;
 Philips(SharedPreferences p)throws Exception{
  prefs=p;id=p.getString("id",null);secret=p.getString("secret",null);
  if(id==null){id=UUID.randomUUID().toString().replace("-","");p.edit().putString("id",id).apply();}
  device=new JSONObject().put("id",id).put("app_id","app.lumotv.lan").put("app_name","Lumo").put("device_name","Lumo TV").put("device_os","Android").put("type","native");
  SSLContext c=SSLContext.getInstance("TLS");
  c.init(null,new TrustManager[]{new X509TrustManager(){
   public void checkClientTrusted(X509Certificate[] x,String a)throws java.security.cert.CertificateException{throw new java.security.cert.CertificateException();}
   public void checkServerTrusted(X509Certificate[] x,String a)throws java.security.cert.CertificateException{if(x==null||x.length==0)throw new java.security.cert.CertificateException();}
   public X509Certificate[] getAcceptedIssuers(){return new X509Certificate[0];}
  }},new SecureRandom());factory=c.getSocketFactory();
 }
 static String md(String s)throws Exception{StringBuilder out=new StringBuilder();for(byte b:MessageDigest.getInstance("MD5").digest(s.getBytes("UTF-8")))out.append(String.format(Locale.US,"%02x",b&255));return out.toString();}
 static String attr(String s,String key){Matcher m=Pattern.compile("(?i)\\b"+key+"\\s*=\\s*(?:\"([^\"]*)\"|([^, ]+))").matcher(s);return m.find()?(m.group(1)!=null?m.group(1):m.group(2)):"";}
 String cachedChallenge;
 int counter;
 String digest(String s,String uri,String pass,String method,int count)throws Exception{
  String nc=String.format(Locale.US,"%08x",count);
  String realm=attr(s,"realm"),nonce=attr(s,"nonce"),opaque=attr(s,"opaque"),cn=UUID.randomUUID().toString().replace("-","");boolean q=attr(s,"qop").contains("auth");
  String response=md(md(id+":"+realm+":"+pass)+":"+nonce+":"+(q?nc+":"+cn+":auth:":"")+md(method+":"+uri));
  return "Digest username=\""+id+"\", realm=\""+realm+"\", nonce=\""+nonce+"\", uri=\""+uri+"\", response=\""+response+"\", algorithm=MD5"+(q?", qop=auth, nc="+nc+", cnonce=\""+cn+"\"":"")+(opaque.isEmpty()?"":", opaque=\""+opaque+"\"");
 }
 JSONObject post(String path,JSONObject body,String pass)throws Exception{
  String uri="/6/"+path,auth=null;
  boolean pixels=path.equals("ambilight/cached")&&pass!=null;
  String challenge=pixels?cachedChallenge:null;
  if(challenge!=null)auth=digest(challenge,uri,pass,"POST",++counter);
  for(int n=0;n<2;n++){
   HttpsURLConnection c=(HttpsURLConnection)new URL("https://127.0.0.1:1926"+uri).openConnection(Proxy.NO_PROXY);
   try{
    c.setSSLSocketFactory(factory);c.setHostnameVerifier((host,session)->host.equals("127.0.0.1"));c.setInstanceFollowRedirects(false);
    c.setConnectTimeout(2300);c.setReadTimeout(3300);String method=body==null?"GET":"POST";c.setRequestMethod(method);c.setDoOutput(body!=null);c.setRequestProperty("Content-Type","application/json");
    if(auth!=null)c.setRequestProperty("Authorization",auth);
    if(body!=null){byte[] data=body.toString().getBytes("UTF-8");c.setFixedLengthStreamingMode(data.length);
    try(OutputStream os=c.getOutputStream()){os.write(data);}}
    int r=c.getResponseCode();
    if(r==401&&pass!=null){
     if(pixels)cachedChallenge=null;
     if(n==0){
      challenge=c.getHeaderField("WWW-Authenticate");
      if(pixels)counter=1;
      auth=digest(challenge,uri,pass,method,1);continue;
     }
    }
    if(r<200||r>=300)throw new IOException("Philips HTTP "+r);
    if(pixels&&challenge!=null&&attr(challenge,"qop").contains("auth"))cachedChallenge=challenge;
    StringBuilder sb=new StringBuilder();try(BufferedReader br=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))){String line;while((line=br.readLine())!=null)sb.append(line);}
    return sb.toString().trim().startsWith("{")?new JSONObject(sb.toString()):new JSONObject();
   }finally{c.disconnect();}
  }throw new IOException();
 }
 void pair()throws Exception{
  JSONObject r=post("pair/request",new JSONObject().put("device",device).put("access",new JSONObject().put("scope",new JSONArray().put("read").put("write").put("control"))),null);
  if(!"SUCCESS".equals(r.optString("error_id")))throw new IOException();
  stamp=r.getLong("timestamp");pending=r.getString("auth_key");
 }
 void grant(String pin)throws Exception{
  if(pending==null||!pin.matches("[0-9]{4,8}"))throw new IOException();
  Mac mac=Mac.getInstance("HmacSHA1");
  mac.init(new SecretKeySpec(Base64.decode("ZmVay1EQVFOaZhwQ4Kv81ypLAZNczV9sG4KkseXWn1NEk6cXmPKO/MCa9sryslvLCFMnNe4Z4CPXzToowvhHvA==",0),"HmacSHA1"));
  JSONObject auth=new JSONObject().put("auth_appId","1").put("auth_timestamp",stamp).put("pin",pin).put("auth_signature",Base64.encodeToString(mac.doFinal((stamp+pin).getBytes("UTF-8")),Base64.NO_WRAP));
  JSONObject r=post("pair/grant",new JSONObject().put("device",device).put("auth",auth),pending);
  if(!"SUCCESS".equals(r.optString("error_id")))throw new IOException();
  secret=pending;pending=null;prefs.edit().putString("secret",secret).apply();
 }
 long lastColor;
 void send(String action,String val)throws Exception{
  if(!action.equals("color"))lastColor=0;
  if(action.equals("key")){
   if(!val.matches("Cursor(Left|Right|Up|Down)|Home|Confirm|Back|Rewind|FastForward|PlayPause|Info|Options|ChannelStep(Up|Down)|Digit[0-9]|Standby|TV|Source|QuickMenu|AmbilightOnOff|VolumeUp|VolumeDown|Mute"))throw new IOException();
   post("input/key",new JSONObject().put("key",val),secret);
  }else if(action.equals("text")){
   if(val.length()>48)throw new IOException();
   post("input/key",new JSONObject().put("unicode",val),secret);
  }else if(action.equals("color")){
   String[] parts=val.split(":");int rgb=android.graphics.Color.parseColor(parts[0]),v=Math.max(1,Math.min(100,Integer.parseInt(parts[1])));
   if(lastColor==0||android.os.SystemClock.elapsedRealtime()-lastColor>1200)post("ambilight/mode",new JSONObject().put("current","manual"),secret);
   post("ambilight/cached",new JSONObject().put("r",((rgb>>16)&255)*v/100).put("g",((rgb>>8)&255)*v/100).put("b",(rgb&255)*v/100),secret);
   lastColor=android.os.SystemClock.elapsedRealtime();
  }else if(action.equals("light")){
   if(!val.matches("STANDARD|VIVID|NATURAL|GAME|AUDIO|OFF"))throw new IOException();
   post("ambilight/power",new JSONObject().put("power",val.equals("OFF")?"Off":"On"),secret);
   if(!val.equals("OFF")){
    boolean music=val.equals("AUDIO");
    post("ambilight/currentconfiguration",new JSONObject().put("styleName",music?"FOLLOW_AUDIO":"FOLLOW_VIDEO").put("isExpert",false).put("menuSetting",music?"ENERGY_ADAPTIVE_BRIGHTNESS":val),secret);
   }
  }else throw new IOException();
 }
}
