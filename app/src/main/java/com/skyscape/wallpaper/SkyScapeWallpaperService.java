package com.skyscape.wallpaper;

import android.app.WallpaperManager;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.text.SimpleDateFormat;

public final class SkyScapeWallpaperService extends WallpaperService {
  @Override public Engine onCreateEngine(){return new ScapeEngine();}
  final class ScapeEngine extends Engine {
    final SharedPreferences prefs=getSharedPreferences("skyscape",MODE_PRIVATE);
    final Handler handler=new Handler(Looper.getMainLooper());
    final Runnable update=()->drawScene();
    boolean visible=false;
    private int batteryPercent=-1;
    private long lastBattery=0;
    final SharedPreferences.OnSharedPreferenceChangeListener listener=(sp,key)->{
      if(visible)handler.post(()->{handler.removeCallbacks(update);drawScene();});
    };
    ScapeEngine(){prefs.registerOnSharedPreferenceChangeListener(listener);}
    @Override public void onVisibilityChanged(boolean v){visible=v;handler.removeCallbacks(update);if(v)drawScene();}
    @Override public void onSurfaceChanged(SurfaceHolder h,int f,int w,int hgt){super.onSurfaceChanged(h,f,w,hgt);if(visible)drawScene();}
    @Override public void onSurfaceDestroyed(SurfaceHolder h){visible=false;handler.removeCallbacks(update);super.onSurfaceDestroyed(h);}
    @Override public void onDestroy(){visible=false;handler.removeCallbacks(update);prefs.unregisterOnSharedPreferenceChangeListener(listener);super.onDestroy();}
    void drawScene(){
      if(!visible)return;
      Canvas c=null;
      try{
        c=getSurfaceHolder().lockCanvas();
        if(c!=null){
          long now=SystemClock.uptimeMillis();
          if(prefs.getBoolean("showBattery",false) && (batteryPercent<0 || now-lastBattery>60000)){
            lastBattery=now;
            Intent info=SkyScapeWallpaperService.this.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if(info!=null){
              int value=info.getIntExtra(BatteryManager.EXTRA_LEVEL,-1);
              int total=info.getIntExtra(BatteryManager.EXTRA_SCALE,100);
              if(value>=0 && total>0)batteryPercent=Math.round(value*100f/total);
            }
          }
          render(c,c.getWidth(),c.getHeight(),prefs,now,batteryPercent);
        }
      }catch(Exception ignore){}finally{
        if(c!=null){try{getSurfaceHolder().unlockCanvasAndPost(c);}catch(Exception ignore){}}
      }
      if(visible){
        long delay=!prefs.getBoolean("motion",true)?15000:prefs.getBoolean("batterySaver",false)?430:100;
        handler.postDelayed(update,delay);
      }
    }
  }
  private static void shape(Canvas c,Paint p,int color,float... xy){
    Path path=new Path();path.moveTo(xy[0],xy[1]);
    for(int i=2;i<xy.length;i+=2)path.lineTo(xy[i],xy[i+1]);
    path.close();p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawPath(path,p);
  }
  private static void dot(Canvas c,Paint p,float x,float y,float r,int color){
    p.setStyle(Paint.Style.FILL);p.setColor(color);c.drawCircle(x,y,r,p);
  }
  private static void text(Canvas c,Paint p,String s,float x,float y,float size,int color,Typeface face){
    p.reset();p.setAntiAlias(true);p.setColor(color);p.setTextSize(size);p.setTypeface(face);
    p.setTextAlign(Paint.Align.CENTER);c.drawText(s,x,y,p);
  }
  private static int parse(String color){try{return Color.parseColor(color);}catch(Exception e){return Color.WHITE;}}
  private static void tree(Canvas c,Paint p,float x,float y,float k,int color){
    c.save();c.translate(x,y);c.scale(k,k);
    shape(c,p,color,0,-85,-23,-34,23,-34);
    shape(c,p,color,0,-66,-25,-9,25,-9);
    p.setColor(0xff3c3f44);c.drawRect(-2,-10,2,6,p);c.restore();
  }
  public static void render(Canvas c,int width,int height,SharedPreferences prefs,long millis){
    render(c,width,height,prefs,millis,-1);
  }
  public static void render(Canvas c,int width,int height,SharedPreferences prefs,long millis,int batteryPercent){
    if(width<=0||height<=0)return;
    c.save();c.scale(width/400f,height/800f);
    Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    String scene=prefs.getString("scene","alpine");
    String mood=prefs.getString("mood","auto");
    String weather=prefs.getString("weather","clear");
    int hour=Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
    if("auto".equals(mood))mood=(hour<6||hour>=19)?"night":hour>=16?"sunset":"day";
    boolean night="night".equals(mood),sunset="sunset".equals(mood);
    boolean motion=prefs.getBoolean("motion",true)&&!prefs.getBoolean("batterySaver",false);
    long drift=motion?millis:0L;
    int top=night?0xff111d41:sunset?0xffd88798:0xff8dd5ea;
    int bottom=night?0xff4b5279:sunset?0xffffc9a9:0xffe4eadb;
    if("desert".equals(scene)){top=night?0xff292247:0xffe7b072;bottom=night?0xff865c76:0xffffdd9b;}
    if("moon".equals(scene)){top=night?0xff0a1638:0xff83b3c8;bottom=night?0xff354b77:0xffc4d9db;}
    if("neon".equals(scene)){top=0xff171735;bottom=0xff71518f;night=true;}
    if("sakura".equals(scene)){top=night?0xff383558:0xffdfced8;bottom=night?0xffa78da5:0xffffd9d6;}
    if("glacier".equals(scene)){top=night?0xff142647:0xff82d1e7;bottom=night?0xff607b95:0xffe1f4f0;}
    p.setShader(new LinearGradient(0,0,0,800,top,bottom,Shader.TileMode.CLAMP));
    c.drawRect(0,0,400,800,p);p.setShader(null);
    if(night||"stars".equals(weather)){
      for(int i=0;i<70;i++){
        float x=(i*61+19)%398,y=(i*37+21)%420;
        int a=(int)(100+80*Math.abs(Math.sin(drift*.0007+i)));
        dot(c,p,x,y,i%10==0?2f:.9f,Color.argb(a,250,252,242));
      }
    }
    if(night){
      dot(c,p,298,192,38,0xffffedce);
      dot(c,p,309,181,34,top);
    }else{
      dot(c,p,278,sunset?300:188,sunset?62:48,0xfff9e4ad);
      if(!"neon".equals(scene)){
        float shift=(float)Math.sin(drift/9000.0)*18;
        p.setColor(0x78ffffff);
        c.drawOval(26+shift,175,132+shift,205,p);
        c.drawOval(246-shift,244,360-shift,271,p);
      }
    }
    int far=night?0xff536486:sunset?0xffb698ac:0xffa8caca;
    int mid=night?0xff3f5276:sunset?0xff888ea7:0xff709ba7;
    int near=night?0xff273b5f:sunset?0xff70788a:0xff416d7b;
    int water=night?0xff244965:sunset?0xffad94a1:0xff7eb4c0;
    if("desert".equals(scene)){
      far=night?0xff88728e:0xffd5a06c;mid=night?0xff695377:0xffb97b60;near=night?0xff4b4264:0xff9b5c50;
    }
    if("neon".equals(scene)){
      shape(c,p,0xff554a80,-30,540,90,417,170,515,269,420,430,559);
      for(int i=0;i<14;i++){
        float x=i*30-10,h=95+(i*39)%155;
        p.setColor(i%2==0?0xff27274c:0xff353064);
        c.drawRect(x,615-h,x+27,710,p);
        p.setColor(i%3==0?0xffb2ddf3:0xffd3a5db);
        for(int r=0;r<5;r++)c.drawRect(x+8,628-h+r*25,x+13,638-h+r*25,p);
      }
      p.setColor(0xff292b53);c.drawRect(0,702,400,800,p);
    }else{
      shape(c,p,far,-45,543,85,352,179,445,294,318,449,545);
      if("alpine".equals(scene)||"glacier".equals(scene)){
        shape(c,p,0xfff2f7f4,245,386,294,318,341,400,304,373,293,340,268,376);
      }
      shape(c,p,mid,-40,612,76,440,176,568,302,415,447,635);
      shape(c,p,near,-30,689,49,533,125,670,196,484,276,659,345,482,447,687);
      if("sakura".equals(scene)){
        shape(c,p,0xffba9bb1,-20,658,110,566,218,620,351,541,450,686);
      }
      p.setColor(water);c.drawRect(0,687,400,800,p);
      p.setStrokeWidth(2);p.setColor(night?0x88a0aec8:0x99edf8fa);
      for(int i=0;i<7;i++)c.drawLine(30+(i*37)%86,708+i*13,320+i*7,708+i*13,p);
      for(int i=0;i<10;i++)tree(c,p,(i*53+12)%420,668+(i%3)*17,.54f+(i%3)*.16f,night?0xff193750:0xff315e64);
      if("sakura".equals(scene)){
        for(int i=0;i<70;i++){
          float x=(i%2==0?22:383)+(i*17%79)-39;
          float y=510+(i*29%154);
          dot(c,p,x,y,2+i%4,i%3==0?0xffffe1e8:0xfff2adc2);
        }
      }
      if("alpine".equals(scene)||"moon".equals(scene)){
        p.setColor(0xff334358);c.drawRect(92,635,137,680,p);
        shape(c,p,0xff263748,83,637,115,608,145,637);
        p.setColor(0xffffe4a1);c.drawRect(107,648,119,662,p);
      }
    }
    if("rain".equals(weather)||"snow".equals(weather)){
      for(int i=0;i<(prefs.getBoolean("batterySaver",false)?20:65);i++){
        float x=(i*83+7)%440-20;
        float y=(i*61+(drift/("rain".equals(weather)?12:43)))%880-30;
        if("snow".equals(weather))dot(c,p,x,y,1.4f+i%3,0xe9ffffff);
        else {
          p.setStyle(Paint.Style.STROKE);p.setColor(0x9ab9efff);p.setStrokeWidth(1.4f);
          c.drawLine(x,y,x-6,y+20,p);p.setStyle(Paint.Style.FILL);
        }
      }
    }
    if(prefs.getBoolean("showClock",true)){
      String clock=prefs.getString("clock","slim");
      float scale=prefs.getFloat("scale",1f);
      int col=parse(prefs.getString("clockColor","#ffffff"));
      float y="bottom".equals(prefs.getString("position","top"))?612:"middle".equals(prefs.getString("position","top"))?400:210;
      String face="sans-serif-light";int style=Typeface.NORMAL;
      if(clock.equals("bold")||clock.equals("punch")||clock.equals("ink")||clock.equals("noir")){face="sans-serif";style=Typeface.BOLD;}
      if(clock.equals("serif")||clock.equals("copper")||clock.equals("lavender")||clock.equals("artdeco")||clock.equals("typewriter"))face="serif";
      if(clock.equals("mono")||clock.equals("pixel")||clock.equals("terminal")||clock.equals("retro")||clock.equals("digital"))face="monospace";
      if(clock.equals("italic")||clock.equals("horizon"))style=Typeface.ITALIC;
      if(clock.equals("neon")||clock.equals("glow")||clock.equals("aurora"))col=0xffb8efff;
      if(clock.equals("copper"))col=0xffffdda7;
      if(clock.equals("lavender"))col=0xffd8b9ff;
      if(clock.equals("retro"))col=0xffc3f5ae;
      Typeface font=Typeface.create(face,style);
      if(prefs.getBoolean("showDate",true))
        text(c,p,new SimpleDateFormat("EEE, d MMM yyyy",Locale.US).format(new Date()).toUpperCase(Locale.US),200,y-105,14,col,Typeface.DEFAULT_BOLD);
      String time=new SimpleDateFormat("HH:mm",Locale.US).format(new Date());
      p.reset();p.setAntiAlias(true);p.setColor(col);p.setTextSize(90*scale);
      p.setTextAlign(Paint.Align.CENTER);p.setTypeface(font);
      if(clock.equals("outline")||clock.equals("wireframe")){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);}
      if(clock.equals("neon")||clock.equals("glow"))p.setShadowLayer(14,0,0,col);
      if(clock.equals("shadow")||clock.equals("chrome"))p.setShadowLayer(6,3,5,0xff192235);
      if(clock.equals("orbit")){
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1);
        c.drawCircle(200,y-27,72*scale,p);
        p.setStyle(Paint.Style.FILL);
      }
      if(clock.equals("split"))c.drawText(time.substring(0,2)+" : "+time.substring(3),200,y,p);
      else c.drawText(time,200,y,p);
      p.clearShadowLayer();
      if(prefs.getBoolean("showSeconds",false))text(c,p,new SimpleDateFormat("ss",Locale.US).format(new Date())+" SEC",200,y+29,13,col,Typeface.MONOSPACE);
      text(c,p,"S K Y S C A P E",200,y+51,11,col,Typeface.DEFAULT_BOLD);
      if(prefs.getBoolean("showBattery",false)&&batteryPercent>=0){
        text(c,p,"BATTERY  "+batteryPercent+"%",200,780,13,col,Typeface.DEFAULT_BOLD);
      }
    }
    c.restore();
  }
}
