package org.nexusvr.home;
import android.app.Activity;
import android.content.Intent;
import android.graphics.*;
import android.hardware.*;
import android.os.Bundle;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public class Home extends Activity implements SensorEventListener {
    SensorManager sm;
    Sensor sensor;
    Bench bench;
    TextView status;
    float ipd, focal, panel=149.56f, diameter=40;
    boolean align;
    ScrollView scroll;
    void diagnostics(){
        android.content.Intent battery=registerReceiver(null,new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int temp=battery==null?-999:battery.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE,-999);
        android.util.DisplayMetrics dm=getResources().getDisplayMetrics();
        String details=android.os.Build.MODEL+" / "+android.os.Build.DEVICE+"\n"+
            android.os.Build.BOOTLOADER+"\n"+dm.widthPixels+" x "+dm.heightPixels+" px  /  "+
            Math.round(getDisplay().getRefreshRate())+" Hz\nBattery temperature  "+
            (temp==-999?"unavailable":(temp/10f)+"  deg C")+"\nRotation  "+
            (sensor==null?"missing":sensor.getName())+"\nGyroscope  "+
            (sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE)==null?"missing":"detected");
        new android.app.AlertDialog.Builder(this).setTitle("Hardware").setMessage(details)
            .setPositiveButton("Close",null).show();
    }
    float[] raw=new float[9], pose=new float[9], center=new float[9];
    boolean zero=true, testing=false, live=false;
    LinearLayout menu;
    void button(String name, Runnable action) {
        Button b=new Button(this);
        b.setText(name);
        b.setOnClickListener(v->action.run());
        menu.addView(b);
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ipd=64; focal=55;
        try {
            org.json.JSONObject profile=new org.json.JSONObject(new String(java.nio.file.Files.readAllBytes(
                java.nio.file.Paths.get("/product/etc/nexus-optics.json")),java.nio.charset.StandardCharsets.UTF_8));
            panel=(float)profile.getDouble("panelWidthMm");
            diameter=(float)profile.getDouble("lensDiameterMm");
            focal=(float)profile.getDouble("focalMm");
            ipd=(float)profile.getDouble("defaultIpdMm");
        } catch(Exception e){android.util.Log.w("Nexus","Using built-in A53 profile",e);}
        ipd=getPreferences(0).getFloat("ipd",ipd);
        focal=getPreferences(0).getFloat("lens",focal);
        sm=getSystemService(SensorManager.class);
        sensor=sm.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR);
        if(sensor==null) sensor=sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        scroll=new ScrollView(this);
        scroll.setFillViewport(true);
        menu=new LinearLayout(this);
        scroll.addView(menu);
        menu.setGravity(Gravity.CENTER);
        menu.setOrientation(LinearLayout.VERTICAL);
        menu.setBackgroundColor(0xff091116);
        TextView title=new TextView(this);
        title.setText("N E X U S    /    02");
        title.setTextColor(0xff80ffcf);
        title.setTextSize(26);
        menu.addView(title);
        status=new TextView(this);
        status.setGravity(Gravity.CENTER);
        menu.addView(status);
        button("Back to apps",this::finish);
        button("Stereo test",()->startBench(false));
        button("Lens alignment",()->startBench(true));
        button("Hardware",this::diagnostics);
        
            SeekBar bar=new SeekBar(this);
        bar.setMin(52); bar.setMax(76); bar.setProgress(Math.round(ipd));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int value,boolean user){
                ipd=value; update();
            }
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){
                getPreferences(0).edit().putFloat("ipd",ipd).apply();
            }
        });
        menu.addView(bar,(int)(300*getResources().getDisplayMetrics().density),-2);
        button("Switch lens preset",()->{
            focal=focal==55?45:55;
            getPreferences(0).edit().putFloat("lens",focal).apply();update();
        });
        button("Android settings",()->startActivity(new Intent(Settings.ACTION_SETTINGS)));
        button("Choose home app",()->startActivity(new Intent(Settings.ACTION_HOME_SETTINGS)));
        bench=new Bench();
        bench.setOnClickListener(v->zero=true);
        bench.setOnLongClickListener(v->{showMenu();return true;});
        showMenu();
    }
    void startBench(boolean grid){
        align=grid; testing=true;
        setContentView(bench);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getInsetsController().hide(WindowInsets.Type.systemBars());
        track();
    }
    void update(){
        status.setText("IPD  "+(int)ipd+" mm     /     "+(int)focal+" mm lens     /     "+
            (sensor==null?"Static only":"Rotation sensor available")+"\nTap to center during test  /  Hold to exit");
    }
    void showMenu(){
        testing=false;
        sm.unregisterListener(this);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(scroll);
        getWindow().getInsetsController().show(WindowInsets.Type.systemBars());
        update();
    }
    void track(){
        zero=true;
        live=!align && sensor!=null && sm.registerListener(this,sensor,SensorManager.SENSOR_DELAY_GAME);
        bench.invalidate();
    }
    @Override protected void onResume(){super.onResume();if(testing)track();}
    @Override protected void onPause(){sm.unregisterListener(this);super.onPause();}
    @Override public void onAccuracyChanged(Sensor s,int a){}
    @Override public void onSensorChanged(SensorEvent e){
        SensorManager.getRotationMatrixFromVector(raw,e.values);
        boolean left=getDisplay().getRotation()==Surface.ROTATION_90;
        SensorManager.remapCoordinateSystem(raw,left?SensorManager.AXIS_Y:SensorManager.AXIS_MINUS_Y,
            left?SensorManager.AXIS_MINUS_X:SensorManager.AXIS_X,pose);
        if(zero){System.arraycopy(pose,0,center,0,9);zero=false;}
        bench.invalidate();
    }
    class Bench extends View {
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Bench(){super(Home.this);p.setTextAlign(Paint.Align.CENTER);}
        float dot(int i,int j){
            if(zero||!live)return i==j?1:0;
            return pose[i]*center[j]+pose[i+3]*center[j+3]+pose[i+6]*center[j+6];
        }
        @Override protected void onDraw(Canvas c){
            c.drawColor(0xff071016);
            float w=getWidth(),h=getHeight(), f=w*focal/panel;
            for(int eye=-1;eye<=1;eye+=2){
                c.save();
                c.clipRect(eye<0?0:w/2,0,eye<0?w/2:w,h);
                c.translate(w/2+eye*w*ipd/(2*panel),h/2);
                p.setStyle(Paint.Style.STROKE);
                if(align){
                    float mm=w/panel, r=mm*diameter/2;
                    p.setStrokeWidth(2);p.setColor(0xff37535d);
                    for(int k=-4;k<=4;k++){
                        float t=k*5*mm;
                        c.drawLine(-r,t,r,t,p);c.drawLine(t,-r,t,r,p);
                    }
                    p.setColor(0xff79ffcf);p.setStrokeWidth(3);
                    c.drawCircle(0,0,r,p);c.drawCircle(0,0,mm,p);
                    c.drawLine(-r,0,r,0,p);c.drawLine(0,-r,0,r,p);
                    c.restore(); continue;
                }
                for(int i=-20;i<20;i++)for(int j=-4;j<=4;j++){
                    double a=i*Math.PI/20;
                    float x=(float)Math.sin(a),y=j*.15f,z=-(float)Math.cos(a);
                    float depth=-(dot(2,0)*x+dot(2,1)*y+dot(2,2)*z);
                    if(depth<.15f)continue;
                    float u=f*(dot(0,0)*x+dot(0,1)*y+dot(0,2)*z-eye*ipd/4000)/depth;
                    float v=-f*(dot(1,0)*x+dot(1,1)*y+dot(1,2)*z)/depth;
                    boolean origin=i==0&&j==0;
                    p.setColor(origin?0xff75ffd0:0xff6187a4);
                    p.setStrokeWidth(origin?5:2);
                    c.drawCircle(u,v,(origin?.045f:.008f)*f/depth,p);
                }
                p.setStyle(Paint.Style.FILL);p.setColor(Color.WHITE);
                c.drawCircle(0,0,4,p);p.setTextSize(h*.032f);
                c.drawText((eye<0?"L":"R")+(live?"   /   2 m":"   /   STATIC"),0,h*.31f,p);
                c.restore();
            }
        }
    }
}
