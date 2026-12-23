package app.lumotv.lan;
import org.json.*;
import java.util.*;
import static java.lang.Math.*;

final class Glow {
 final Philips tv;
 volatile String scene="", fault="";
 volatile int rate;
 volatile int strength=75;
 volatile long generation;
 JSONObject brightness;
 Glow(Philips t){tv=t;}
 JSONObject find(Object obj)throws Exception{
  if(obj instanceof JSONObject){
   JSONObject o=(JSONObject)obj;
   if("ambilight_brightness".equals(o.optString("context"))||o.optString("string_id").endsWith(".MAIN_AMBILIGHT_BRIGHTNESS"))return o;
   Iterator<String> keys=o.keys();while(keys.hasNext()){JSONObject match=find(o.get(keys.next()));if(match!=null)return match;}
  }else if(obj instanceof JSONArray){JSONArray a=(JSONArray)obj;for(int i=0;i<a.length();i++){JSONObject match=find(a.get(i));if(match!=null)return match;}}
  return null;
 }
 JSONObject level(String input)throws Exception{
  if(brightness==null)brightness=find(tv.post("menuitems/settings/structure",null,tv.secret));
  if(brightness==null)return Bridge.err("На этой прошивке нет доступной настройки яркости Ambilight.");
  int id=brightness.getInt("node_id");
  JSONObject range=brightness.getJSONObject("data").getJSONObject("slider_data");
  int lo=range.getInt("min"),hi=range.getInt("max"),step=max(1,range.optInt("step_size",1));
  if(hi<=lo)throw new Exception();
  if(input.startsWith("live:")){
   int target=min(hi,lo+step*round((hi-lo)*max(0,min(100,Integer.parseInt(input.substring(5))))/(100f*step)));
   JSONObject update=new JSONObject().put("Nodeid",id).put("data",new JSONObject().put("value",target));
   tv.post("menuitems/settings/update",new JSONObject().put("values",new JSONArray().put(new JSONObject().put("value",update))),tv.secret);
   return new JSONObject().put("target",target);
  }
  int want=-1;
  for(int n=0;n<2;n++){
   JSONObject entry=tv.post("menuitems/settings/current",new JSONObject().put("nodes",new JSONArray().put(new JSONObject().put("nodeid",id))),tv.secret).getJSONArray("values").getJSONObject(0);
   JSONObject obj=entry.getJSONObject("value");
   if(obj.getInt("Nodeid")!=id||!obj.optBoolean("Available",true)||!obj.optBoolean("Controllable",true))return Bridge.err("Этот режим Philips не разрешает регулировать яркость.");
   int val=(entry.has("data")?entry:obj).getJSONObject("data").getInt("value");
   if(input.isEmpty()||n==1){
    if(n==1&&val!=want)return Bridge.err("Телевизор не подтвердил новую яркость. Проверь режим Ambilight.");
    return new JSONObject().put("level",round(100f*(val-lo)/(hi-lo)));
   }
   want=min(hi,lo+step*round((hi-lo)*max(0,min(100,Integer.parseInt(input)))/(100f*step)));
   JSONObject change=new JSONObject().put("Nodeid",id).put("data",new JSONObject().put("value",want));
   tv.post("menuitems/settings/update",new JSONObject().put("values",new JSONArray().put(new JSONObject().put("value",change))),tv.secret);
   Thread.sleep(240);
  }
  throw new Exception();
 }
 void stop(){generation++;scene="";fault="";}
 static int[] rgb(String kind,double t,double x,double height,int strength){
  double wave=.5+.24*sin(t*2.7+x*8)+.16*sin(t*4.3-x*14)+.1*cos(t*6+x*20);
  double g=(.10+.90*height*height)*strength/100.;
  double u=.5+.5*cos(t*1.1+x*5);
  double r=0,b=0,y=0;
  switch(kind){
   case "fire":{
    // Broad overlapping pools of firelight, rising along the side walls.
    double rise=t-.95*height;
    double drift=x+.055*sin(1.7*t+3*x)+.025*sin(2.6*t-4*x);
    double bed=.5+.5*cos(3.1*(x-.5));
    double large=.5+.27*sin(2.6*rise+5.1*drift)+.23*cos(3.4*rise-6.7*drift);
    double tip=.5+.32*sin(5.2*rise+12*drift)+.18*cos(7.4*rise-16*drift);
    double heat=.16*bed+.61*large+.23*tip;
    double warmth=.38+.62*height;
    r=255;y=36+warmth*(106*heat+77*heat*heat);b=3+35*heat*heat*heat;
    g=strength/100.*(.39+.61*height*(2-height))*(.71+.29*heat);
    break;
   }
   case "ice":r=30+120*u;y=115+125*u;b=255;g*=.6+.4*u;break;
   case "hot":r=50+205*u;y=50+95*(1-u);b=255-185*u;break;
   case "red":r=255;y=28*wave;break;
   case "blue":b=255;y=90*wave;break;
   default:y=255;b=115*wave;
  }
  if(kind.matches("red|blue|green"))g*=.5+.5*u;
  return new int[]{(int)(r*g),(int)(y*g),(int)(b*g)};
 }
 // 32 RGB samples per frame, evenly spaced from lower left to lower right.
 static int[] sample(byte[] clip,double t,double x,int strength){
  int frames=clip.length/96;
  double pos=max(0,min(31,x*31)),phase=(t*12)%frames;
  int i=(int)pos,j=min(31,i+1),a=(int)phase*96,b=((int)phase+1)%frames*96;
  double fx=pos-i,ft=phase-floor(phase);
  int[] out=new int[3];
  for(int c=0;c<3;c++){
   int u=i*3+c,v=j*3+c;
   double first=(clip[a+u]&255)*(1-fx)+(clip[a+v]&255)*fx;
   double next=(clip[b+u]&255)*(1-fx)+(clip[b+v]&255)*fx;
   out[c]=(int)round((first*(1-ft)+next*ft)*strength/100.);
  }
  return out;
 }
 void frame(String kind,JSONObject zones,double time,byte[] clip)throws Exception{
  JSONObject layer=new JSONObject();
  for(String side:new String[]{"left","top","right"}){
   int count=zones.getInt(side);JSONObject pixel=new JSONObject();
   for(int i=0;i<count;i++){
    double f=count==1?1:i/(count-1.);
    boolean left=side.equals("left"),top=side.equals("top");
    int[] c=clip!=null?sample(clip,time,top?.25+.5*f:left?.25*f:1-.25*f,strength):rgb(kind,time,top?f:left?(f-1)*.52:1+(1-f)*.52,top?1:f,strength);
    pixel.put(""+i,new JSONObject().put("r",c[0]).put("g",c[1]).put("b",c[2]));
   }
   layer.put(side,pixel);
  }
  tv.post("ambilight/cached",new JSONObject().put("layer1",layer),tv.secret);
 }
 JSONObject start(String input)throws Exception{
  String[] p=input.split(":");String kind=p[0];
  final byte[] clip=p.length==3?android.util.Base64.decode(p[2],android.util.Base64.NO_WRAP):null;
  if(clip!=null){
   if(!kind.matches("[a-z][a-z0-9_]{0,23}")||clip.length<192||clip.length>46080||clip.length%96!=0)throw new Exception();
  }else if(!kind.matches("fire|ice|hot|red|blue|green"))throw new Exception();
  JSONObject zones=tv.post("ambilight/topology",null,tv.secret);
  for(String side:new String[]{"left","top","right"})if(zones.optInt(side)<1||zones.optInt(side)>256)return Bridge.err("Philips не сообщил зоны всех трёх сторон. Сцена не запущена.");
  stop();strength=max(1,min(100,Integer.parseInt(p[1])));
  long run=generation;
  tv.post("ambilight/power",new JSONObject().put("power","On"),tv.secret);
  tv.post("ambilight/mode",new JSONObject().put("current","manual"),tv.secret);
  rate=0;frame(kind,zones,0,clip);scene=kind;
  new Thread(()->{
   boolean fire=clip!=null||kind.equals("fire");
   long last=System.nanoTime(),sample=last;
   double phase=0;
   int frames=0;
   try{while(run==generation){
    // Include transport time in the 40 ms budget. Never queue obsolete frames.
    long wait=fire?max(4000000L,40000000L-(System.nanoTime()-last)):180000000L;
    Thread.sleep(wait/1000000L,(int)(wait%1000000L));
    synchronized(tv){
     if(run!=generation)return;
     long now=System.nanoTime();
     double elapsed=(now-last)/1e9;
     phase+=fire?min(.065,elapsed):elapsed;
     last=now;
     frame(kind,zones,phase,clip);
     frames++;
     long done=System.nanoTime();
     if(done-sample>=2000000000L){
      rate=(int)round(frames*1e9/(done-sample));sample=done;frames=0;
     }
    }
   }}catch(Exception ex){if(run==generation){scene="";fault="Philips перестал принимать команды. Выбери «Видео».";}}
  },"LumoGlow").start();
  return new JSONObject().put("scene",kind);
 }
}
