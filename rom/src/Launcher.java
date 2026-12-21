package org.nexusvr.home;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;

public class Launcher extends Activity {
    static final int PICK=31, PERMIT=32;
    static final String APK="application/vnd.android.package-archive";
    static final int MINT=0xff83f4cd, INK=0xff091419, CARD=0xff16262d;
    final List<ResolveInfo> apps=new ArrayList<>();
    SharedPreferences prefs;
    GridView grid;
    TextView summary;
    boolean pinned=false;
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    GradientDrawable tile(int color){
        GradientDrawable b=new GradientDrawable();
        b.setColor(color); b.setCornerRadius(dp(14)); return b;
    }
    TextView label(String text,int size,int color){
        TextView v=new TextView(this);
        v.setText(text); v.setTextSize(size); v.setTextColor(color);
        v.setGravity(Gravity.CENTER_VERTICAL);
        return v;
    }
    Button action(String title,Runnable task,boolean primary){
        Button b=new Button(this);
        b.setAllCaps(false); b.setText(title); b.setTextSize(14);
        b.setTextColor(primary?INK:0xffe4f3f7);
        b.setBackground(tile(primary?MINT:CARD));
        b.setPadding(dp(16),0,dp(16),0);
        b.setOnClickListener(v->task.run());
        return b;
    }
    void message(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    boolean open(Intent i,int code){
        try{
            if(code<0) startActivity(i); else startActivityForResult(i,code);
            return true;
        }catch(ActivityNotFoundException|SecurityException e){
            message("Android could not open this item. Check app permissions or try Files.");
            return false;
        }
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        prefs=getSharedPreferences("library",MODE_PRIVATE);
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(INK);
        root.setPadding(dp(18),dp(10),dp(18),dp(8));
        root.setOnApplyWindowInsetsListener((v,ins)->{
            android.graphics.Insets a=ins.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(dp(18)+a.left,dp(10)+a.top,dp(18)+a.right,dp(8)+a.bottom);
            return ins;
        });
        getWindow().setDecorFitsSystemWindows(false);
        LinearLayout row=new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(label("N E X U S",21,MINT),new LinearLayout.LayoutParams(dp(140),-1,1));
        row.addView(action("All / Pinned",()->{pinned=!pinned;refresh();},false));
        row.addView(action("Optics",()->open(new Intent(this,Home.class),-1),false));
        row.addView(action("Settings",this::settings,false));
        row.addView(action("+ Install APK",this::install,true));
        HorizontalScrollView nav=new HorizontalScrollView(this);
        nav.setFillViewport(true);nav.addView(row);root.addView(nav,-1,dp(50));
        summary=label("",13,0xffafc7cc);
        root.addView(summary,-1,dp(38));
        grid=new GridView(this);
        grid.setNumColumns(GridView.AUTO_FIT);grid.setColumnWidth(dp(115));
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setHorizontalSpacing(dp(10));grid.setVerticalSpacing(dp(10));
        grid.setAdapter(new Tiles());
        grid.setOnItemClickListener((p,v,i,id)->{
            ResolveInfo r=apps.get(i);
            open(Intent.makeMainActivity(component(r)),-1);
        });
        grid.setOnItemLongClickListener((p,v,i,id)->{
            String key=key(apps.get(i));
            prefs.edit().putBoolean(key,!prefs.getBoolean(key,false)).apply();
            refresh();return true;
        });
        root.addView(grid,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);
    }
    ComponentName component(ResolveInfo r){return new ComponentName(r.activityInfo.packageName,r.activityInfo.name);}
    String key(ResolveInfo r){return component(r).flattenToString();}
    boolean saved(ResolveInfo r){return prefs.getBoolean(key(r),false);}
    void refresh(){
        int pos=grid.getFirstVisiblePosition();
        apps.clear();
        Intent q=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        PackageManager pm=getPackageManager();
        for(ResolveInfo r:pm.queryIntentActivities(q,0)){
            if(!getPackageName().equals(r.activityInfo.packageName)&&r.activityInfo.exported&&(!pinned||saved(r)))apps.add(r);
        }
        apps.sort(new ResolveInfo.DisplayNameComparator(pm));
        summary.setText((pinned?"Pinned":"All apps")+"   /   "+apps.size()+"      ·      Hold an app to pin or unpin");
        ((BaseAdapter)grid.getAdapter()).notifyDataSetChanged();
        grid.setSelection(pos<apps.size()?pos:0);
    }
    @Override protected void onResume(){super.onResume();refresh();}
    @Override public void onBackPressed(){if(pinned){pinned=false;refresh();}else if(!isTaskRoot())super.onBackPressed();else moveTaskToBack(true);}
    class Tiles extends BaseAdapter {
        public int getCount(){return apps.size();}
        public ResolveInfo getItem(int i){return apps.get(i);}
        public long getItemId(int i){return i;}
        public View getView(int i,View reuse,ViewGroup parent){
            ResolveInfo r=getItem(i);
            TextView t=reuse==null?label("",13,0xfff1f5f6):(TextView)reuse;
            t.setGravity(Gravity.CENTER);t.setMaxLines(1);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            t.setLayoutParams(new AbsListView.LayoutParams(-1,dp(100)));
            t.setPadding(dp(6),dp(14),dp(6),dp(6));
            t.setText((saved(r)?"★  ":"")+r.loadLabel(getPackageManager()));
            android.graphics.drawable.Drawable icon=r.loadIcon(getPackageManager());
            icon.setBounds(0,0,dp(44),dp(44));
            t.setCompoundDrawables(null,icon,null,null);
            t.setCompoundDrawablePadding(dp(7));
            GradientDrawable b=tile(saved(r)?0xff1c3839:CARD);
            android.graphics.drawable.StateListDrawable states=new android.graphics.drawable.StateListDrawable();
            states.addState(new int[]{android.R.attr.state_pressed},tile(0xff35776d));
            states.addState(new int[]{android.R.attr.state_selected},tile(0xff27554f));
            states.addState(new int[]{},b);
            t.setBackground(states);
            return t;
        }
    }
    Uri self(){return Uri.parse("package:"+getPackageName());}
    void settings(){
        Intent[] choices={new Intent(Settings.ACTION_HOME_SETTINGS),new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,self()),new Intent(Settings.ACTION_SETTINGS)};
        new AlertDialog.Builder(this).setTitle("Settings")
            .setItems(new String[]{"Choose default launcher","APK installation permission","Android settings"},(d,i)->open(choices[i],-1)).show();
    }
    void install(){
        if(getPackageManager().canRequestPackageInstalls()){pick();return;}
        new AlertDialog.Builder(this).setTitle("Install a local APK")
            .setMessage("Only install apps you trust. Allow Nexus Home as an install source, then return here to select one APK. Android asks before installing. You can revoke access in Settings.")
            .setNegativeButton("Cancel",null)
            .setPositiveButton("Open settings",(d,i)->open(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,self()),PERMIT)).show();
    }
    void pick(){
        open(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType("*/*").putExtra(Intent.EXTRA_MIME_TYPES,new String[]{APK,"application/octet-stream"})
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),PICK);
    }
    @Override protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(code==PERMIT){
            if(getPackageManager().canRequestPackageInstalls())pick();
            else message("Installation permission is off.");
        }else if(code==PICK&&result==RESULT_OK&&data!=null){
            Uri uri=data.getData();
            if(uri==null||!"content".equals(uri.getScheme())){message("Choose a local APK.");return;}
            try(android.database.Cursor c=getContentResolver().query(uri,new String[]{android.provider.OpenableColumns.DISPLAY_NAME},null,null,null)){
                if(c==null||!c.moveToFirst()||c.isNull(0)||!c.getString(0).toLowerCase(Locale.ROOT).endsWith(".apk")){
                    message("Choose one .apk file. Split bundles are unsupported.");return;
                }
            }catch(RuntimeException e){message("Can't read the APK. Try the Downloads folder.");return;}
            open(new Intent(Intent.ACTION_VIEW).setDataAndType(uri,APK)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),-1);
        }
    }
}