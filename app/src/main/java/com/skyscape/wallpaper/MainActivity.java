package com.skyscape.wallpaper;

import android.app.Activity;
import android.app.WallpaperManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.AdapterView;

public final class MainActivity extends Activity {
    private SharedPreferences prefs;
    private View preview;
    private LinearLayout layout;
    private int px(float dp){return (int)(dp*getResources().getDisplayMetrics().density+0.5f);}
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().setStatusBarColor(0xff111524);
        getWindow().setNavigationBarColor(0xff111524);
        prefs=getSharedPreferences("skyscape", MODE_PRIVATE);
        ScrollView scroll=new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(0xff111524);
        layout=new LinearLayout(this); layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(px(18),px(18),px(18),px(48)); scroll.addView(layout);
        setContentView(scroll);
        heading("SKYSCAPE",28,0xfff8f5f0);
        heading("Your sky. Your time. Your wallpaper.",13,0xffaab5d2);
        preview=new View(this){
            @Override protected void onDraw(Canvas c) {
                super.onDraw(c);
                SkyScapeWallpaperService.render(c,getWidth(),getHeight(),prefs,SystemClock.uptimeMillis(),batteryPercent());
                postInvalidateDelayed(230);
            }
        };
        GradientDrawable frame=new GradientDrawable();frame.setColor(0xff24304d);frame.setCornerRadius(px(20));
        preview.setBackground(frame);
        preview.setClipToOutline(true);
        LinearLayout.LayoutParams display=new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,px(350));
        display.setMargins(0,px(20),0,px(18));
        layout.addView(preview,display);
        heading("CUSTOMIZE YOUR WORLD",14,0xffd8dff3);
        spinner("Landscape","scene",
            new String[]{"Alpine Lake","Glacier Peaks","Sakura Valley","Golden Desert","Moonlit Lake","Neon City"},
            new String[]{"alpine","glacier","sakura","desert","moon","neon"},"alpine");
        spinner("Time of day","mood",
            new String[]{"Automatic","Day","Sunset","Night"},
            new String[]{"auto","day","sunset","night"},"auto");
        spinner("Weather effect","weather",
            new String[]{"Clear","Rain","Snow","Stars"},
            new String[]{"clear","rain","snow","stars"},"clear");
        String[] clocks={"Slim","Bold","Serif","Neon","Digital","Rounded","Terminal","Retro","Outline","Glass",
            "Aurora","Copper","Pixel","Noir","Sunrise","Typewriter","Art Deco","Shadow","Chrome","Lavender",
            "Mono","Horizon","Italic","Orbit","Split","Vapor","Glow","Punch","Ink","Wireframe"};
        spinner("Clock design (30 styles)","clock",clocks,
            new String[]{"slim","bold","serif","neon","digital","rounded","terminal","retro","outline","glass",
            "aurora","copper","pixel","noir","sunrise","typewriter","artdeco","shadow","chrome","lavender",
            "mono","horizon","italic","orbit","split","vapor","glow","punch","ink","wireframe"},"slim");
        spinner("Clock color","clockColor",
            new String[]{"Cloud White","Ice Blue","Warm Gold","Coral","Mint"},
            new String[]{"#ffffff","#b9f2ff","#ffdfac","#ffc2b1","#baf5d4"},"#ffffff");
        spinner("Clock position","position",
            new String[]{"Top","Middle","Bottom"},
            new String[]{"top","middle","bottom"},"top");
        heading("Clock size",13,0xffd8dff3);
        SeekBar scale=new SeekBar(this);scale.setMax(60);
        scale.setProgress((int)((prefs.getFloat("scale",1f)-.7f)*100));
        scale.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar v){}
            public void onStopTrackingTouch(SeekBar v){}
            public void onProgressChanged(SeekBar v,int progress,boolean user){
                if(user) {prefs.edit().putFloat("scale",.7f+progress/100f).apply();preview.invalidate();}
            }
        });
        layout.addView(scale);
        toggle("Show clock","showClock",true);
        toggle("Show date","showDate",true);
        toggle("Show seconds","showSeconds",false);
        toggle("Show battery percentage","showBattery",false);
        toggle("Animate scenery","motion",true);
        toggle("Battery saving mode","batterySaver",false);
        Button apply=new Button(this);apply.setText("APPLY LIVE WALLPAPER");
        apply.setAllCaps(false);apply.setTextSize(16);apply.setTextColor(Color.WHITE);
        GradientDrawable button=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xff4666df,0xff8a61d6});
        button.setCornerRadius(px(17));apply.setBackground(button);
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,px(58));
        bp.setMargins(0,px(22),0,px(18));layout.addView(apply,bp);
        apply.setOnClickListener(v->applyWallpaper());
        heading("Choose Home screen or Home + Lock screen in Android's wallpaper picker. Live weather needs a future permission-based integration.",12,0xff929cb8);
    }
    private void heading(String t,int size,int color){
        TextView text=new TextView(this);
        text.setText(t);text.setTextSize(size);text.setTextColor(color);
        text.setPadding(0,px(8),0,px(5));layout.addView(text);
    }
    private void spinner(String title,String key,String[] names,String[] values,String def){
        heading(title,13,0xffccd5ee);
        Spinner spinner=new Spinner(this);
        ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,names);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        int selected=0;
        for(int i=0;i<values.length;i++)if(values[i].equals(prefs.getString(key,def)))selected=i;
        spinner.setSelection(selected);
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(AdapterView<?> p){}
            public void onItemSelected(AdapterView<?> p,View v,int index,long id){
                prefs.edit().putString(key,values[index]).apply();
                if(preview!=null)preview.invalidate();
            }
        });
        layout.addView(spinner,new LinearLayout.LayoutParams(-1,px(48)));
    }
    private void toggle(String title,String key,boolean def){
        CheckBox box=new CheckBox(this);box.setText(title);box.setTextColor(0xffe2e5f2);box.setTextSize(14);
        box.setChecked(prefs.getBoolean(key,def));
        box.setOnCheckedChangeListener((button,checked)->{
            prefs.edit().putBoolean(key,checked).apply();preview.invalidate();
        });
        layout.addView(box);
    }
    private int batteryPercent(){
        try{
            android.os.BatteryManager manager=(android.os.BatteryManager)getSystemService(BATTERY_SERVICE);
            return manager==null?-1:manager.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY);
        }catch(Exception ignored){return -1;}
    }
    private void applyWallpaper(){
        Intent intent=new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER);
        intent.putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
            new ComponentName(this,SkyScapeWallpaperService.class));
        try {startActivity(intent);}
        catch(Exception error){
            try {startActivity(new Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER));}
            catch(Exception unavailable){android.widget.Toast.makeText(this,"Live wallpaper picker unavailable",android.widget.Toast.LENGTH_LONG).show();}
        }
    }
}
