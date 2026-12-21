package app.lumotv.lan;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import android.net.Uri;
import com.google.zxing.*;
import com.google.zxing.common.BitMatrix;
import java.lang.ref.WeakReference;

public class Main extends Activity {
 static WeakReference<Main> active=new WeakReference<>(null);
 static volatile String player="",answer="";
 static volatile boolean visible;
 VideoView video;
 WebView web;
 TextView ip,code;
 ImageView qr;
 String last="";
 Handler h=new Handler(Looper.getMainLooper());
 final Runnable tick=new Runnable(){public void run(){
  if(ip!=null){
   String addr=Bridge.host, pin=Bridge.pin;
   if(!last.equals(addr+pin+Bridge.error)){
    last=addr+pin+Bridge.error;
    ip.setText(Bridge.error.isEmpty()?"http://"+addr+":8787":Bridge.error);
    code.setText("Код   "+pin);
    if(!addr.isEmpty()&&!pin.isEmpty())try{
     BitMatrix m=new MultiFormatWriter().encode("http://"+addr+":8787/#"+pin,BarcodeFormat.QR_CODE,512,512);
     Bitmap b=Bitmap.createBitmap(512,512,Bitmap.Config.ARGB_8888);
     for(int y=0;y<512;y++)for(int x=0;x<512;x++)b.setPixel(x,y,m.get(x,y)?Color.BLACK:Color.WHITE);
     qr.setImageBitmap(b);
    }catch(Exception e){qr.setImageDrawable(null);}
   }
  }
  h.postDelayed(this,1000);
 }};
 public void onCreate(Bundle b){
  super.onCreate(b);active=new WeakReference<>(this);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  startForegroundService(new Intent(this,Bridge.class));home();tick.run();
 }
 protected void onResume(){super.onResume();visible=true;if(Bridge.host.isEmpty())startForegroundService(new Intent(this,Bridge.class));}
 protected void onPause(){visible=false;super.onPause();}
 protected void onDestroy(){h.removeCallbacksAndMessages(null);release();if(active.get()==this)active.clear();super.onDestroy();}
 public void onBackPressed(){if(web!=null||video!=null)home();else moveTaskToBack(true);}
 int dp(int d){return (int)(d*getResources().getDisplayMetrics().density);}
 TextView label(LinearLayout col,String text,int size,int color){
  TextView t=new TextView(this);t.setText(text);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(4),0,dp(5));col.addView(t);return t;
 }
 void release(){if(video!=null){video.stopPlayback();video=null;}if(web!=null){web.removeJavascriptInterface("Lumo");web.destroy();web=null;}answer="";player="";}
 void home(){
  release();last="!";
  LinearLayout root=new LinearLayout(this),col=new LinearLayout(this);
  root.setBackgroundColor(0xff0f1729);root.setGravity(Gravity.CENTER);col.setOrientation(LinearLayout.VERTICAL);
  int width=getResources().getDisplayMetrics().widthPixels;
  root.addView(col,new LinearLayout.LayoutParams((int)(width*.52),-2));
  label(col,"Lumo    /    Пульт для iPhone",26,0xff93e7fb);
  label(col,"Открой камеру iPhone и наведи на QR-код. Подключи оба устройства к одной домашней сети.",16,Color.WHITE);
  ip=label(col,"Подключение…",18,0xffadc3ef);code=label(col,"",26,Color.WHITE);
  label(col,"Используй только доверенную сеть. На iPhone добавь локальный пульт на экран «Домой». Для видео оставь Lumo открытым.",14,0xffbac7dc);
  LinearLayout row=new LinearLayout(this);col.addView(row);
  Button reset=new Button(this);reset.setText("Отключить телефоны");row.addView(reset);
  reset.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Отключить все телефоны?").setMessage("Для подключения понадобится новый код с экрана ТВ.").setNegativeButton("Отмена",null).setPositiveButton("Отключить",(d,w)->{Bridge.reset(this);toast("Код изменён");}).show());
  Button exit=new Button(this);exit.setText("Остановить");row.addView(exit);
  exit.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Остановить пульт и автозапуск?").setMessage("Чтобы снова подключиться, потребуется открыть Lumo на ТВ. Привязка сохранится.").setNegativeButton("Отмена",null).setPositiveButton("Остановить",(d,w)->{getSharedPreferences("private",0).edit().putBoolean("start",false).apply();stopService(new Intent(this,Bridge.class));finish();}).show());
  qr=new ImageView(this);int side=(int)(width*.30);root.addView(qr,new LinearLayout.LayoutParams(side,side));setContentView(root);
 }
 void toast(String text){Toast.makeText(this,text,Toast.LENGTH_LONG).show();}
 void play(String url){
  release();ip=null;player="Загрузка видео…";
  FrameLayout f=new FrameLayout(this);video=new VideoView(this);f.addView(video,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));setContentView(f);
  MediaController mc=new MediaController(this);video.setMediaController(mc);mc.setAnchorView(video);
  video.setOnErrorListener((m,a,b)->{home();player="Не удалось открыть поток. Проверь ссылку и формат.";toast(player);return true;});
  video.setOnPreparedListener(m->{player="Идёт воспроизведение";m.start();});video.setOnCompletionListener(m->home());video.setVideoURI(Uri.parse(url));video.requestFocus();
 }
 boolean media(String k){
  if(k.equals("Back")&&(video!=null||web!=null)){home();return true;}
  if(video==null)return false;
  if(k.equals("PlayPause")||k.equals("Confirm")){if(video.isPlaying()){video.pause();player="Пауза";}else{video.start();player="Идёт воспроизведение";}return true;}
  if(k.equals("Rewind")||k.equals("FastForward")){video.seekTo(Math.max(0,video.getCurrentPosition()+(k.equals("Rewind")?-10000:10000)));return true;}
  return false;
 }
 void receive(String sdp){
  release();ip=null;player="Повтор экрана";
  web=new WebView(this);web.getSettings().setJavaScriptEnabled(true);web.getSettings().setMediaPlaybackRequiresUserGesture(false);
  web.getSettings().setAllowFileAccess(false);web.getSettings().setAllowContentAccess(false);
  web.addJavascriptInterface(new Object(){
   @JavascriptInterface public String offer(){return sdp;}
   @JavascriptInterface public void answer(String a){answer=a;}
   @JavascriptInterface public void closeScreen(){runOnUiThread(()->{if(web!=null)home();});}
  },"Lumo");setContentView(web);
  try(java.io.InputStream in=getAssets().open("receive.html")){byte[] bytes=new byte[in.available()];new java.io.DataInputStream(in).readFully(bytes);web.loadDataWithBaseURL("https://lumo.invalid/",new String(bytes,"UTF-8"),"text/html","UTF-8",null);}catch(Exception e){home();toast("Не удалось открыть приёмник");}
 }
}
