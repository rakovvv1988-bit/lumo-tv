package app.lumotv.lan;
import android.content.*;
public class Boot extends BroadcastReceiver{
 public void onReceive(Context c,Intent i){
  if(Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())&&c.getSharedPreferences("private",0).getBoolean("start",false))
   try{c.startForegroundService(new Intent(c,Bridge.class));}catch(RuntimeException ignored){}
 }
}
