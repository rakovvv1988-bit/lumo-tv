package app.lumotv.lan;
import android.content.Context;
import android.util.AtomicFile;
import android.util.Base64;
import android.os.SystemClock;
import java.io.*;
import java.net.*;
import java.security.*;
import org.json.JSONObject;

// One signed, atomic web release. No Android code is downloaded or installed.
final class Updates {
 static final int BUILTIN=700;
 static final String URL_WEB="https://rakovvv1988-bit.github.io/lumo-tv/mobile-v1.json";
 final Context ctx;
 final AtomicFile cache;
 volatile JSONObject current,previous;
 volatile String state="Ожидание сети";
 boolean busy;
 long next;
 Updates(Context c){
  ctx=c;cache=new AtomicFile(new File(c.getFilesDir(),"mobile-v1"));
  if(cache.getBaseFile().exists())try{current=verify(cache.readFully());}catch(Exception ignored){}
 }
 int version(){JSONObject o=current;return o==null?BUILTIN:o.optInt("version");}
 JSONObject verify(byte[] bytes)throws Exception{
  JSONObject envelope=new JSONObject(new String(bytes,"UTF-8"));
  byte[] data=Base64.decode(envelope.getString("payload"),Base64.DEFAULT);
  byte[] cert=ctx.getPackageManager().getPackageInfo(ctx.getPackageName(),64).signatures[0].toByteArray();
  Signature signer=Signature.getInstance("SHA256withRSA");
  signer.initVerify(java.security.cert.CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(cert)));
  signer.update("Lumo-Mobile-v1\n".getBytes("UTF-8"));signer.update(data);
  if(!signer.verify(Base64.decode(envelope.getString("signature"),Base64.DEFAULT)))throw new SecurityException();
  JSONObject o=new JSONObject(new String(data,"UTF-8"));
  if(o.getInt("api")!=1||o.getInt("version")<=BUILTIN)throw new IOException();
  for(String name:new String[]{"index.html","style.css","app.js"})if(o.getString(name).length()<100)throw new IOException();
  return o;
 }
 synchronized void poll(boolean manual){
  long now=SystemClock.elapsedRealtime();
  if(busy||(!manual&&now<next))return;
  busy=true;next=now+900000;state="Проверяю обновления…";
  new Thread(()->{
   HttpURLConnection c=null;
   try{
    c=(HttpURLConnection)new URL(URL_WEB).openConnection();
    c.setInstanceFollowRedirects(false);c.setConnectTimeout(5000);c.setReadTimeout(7000);c.setUseCaches(false);
    if(c.getResponseCode()!=200)throw new IOException();
    ByteArrayOutputStream buf=new ByteArrayOutputStream();
    try(InputStream in=c.getInputStream()){
     byte[] chunk=new byte[8192];int n;
     while((n=in.read(chunk))!=-1){if(buf.size()+n>1500000)throw new IOException();buf.write(chunk,0,n);}
    }
    byte[] bytes=buf.toByteArray();JSONObject data=verify(bytes);
    if(data.getInt("version")>version()){
     FileOutputStream out=cache.startWrite();
     try{out.write(bytes);cache.finishWrite(out);}catch(Exception err){cache.failWrite(out);throw err;}
     previous=current;current=data;
    }
    state="Обновления проверены";
   }catch(Exception e){state="Не удалось проверить обновления. Сохранённая версия доступна.";}
   finally{if(c!=null)c.disconnect();synchronized(this){busy=false;}}
  },"LumoUpdate").start();
 }
 InputStream asset(String name,String revision)throws Exception{
  JSONObject o=current;
  if(revision!=null&&(o==null||!revision.equals(""+o.optInt("version"))))o=previous;
  if(o==null||revision!=null&&!revision.equals(""+o.optInt("version"))||!o.has(name))return ctx.getAssets().open(name);
  return new ByteArrayInputStream(o.getString(name).getBytes("UTF-8"));
 }
}
