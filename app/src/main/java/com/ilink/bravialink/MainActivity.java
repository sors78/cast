package com.ilink.bravialink;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.*;
import java.util.LinkedHashMap;
import java.util.Map;

public class MainActivity extends Activity {
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Map<String,TvDevice> devices=new LinkedHashMap<>();
    private LinearLayout list;
    private TextView status,net;
    private Button scan;
    private SsdpScanner scanner;
    private boolean visible;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(0xFF0B1118);
        getWindow().setNavigationBarColor(0xFF0B1118);
        buildUi();
        scanner=new SsdpScanner(this,new SsdpScanner.Listener(){
            public void onDevice(TvDevice d){runOnUiThread(()->addDevice(d));}
            public void onFinished(){runOnUiThread(()->{
                status.setText(devices.isEmpty()?"Поиск завершён. Устройства не найдены — проверьте сеть и режим телевизора.":"Найдено устройств: "+devices.size());
                scan.setText("Найти ещё раз");
            });}
            public void onError(String m){runOnUiThread(()->status.setText(m));}
        });
    }
    @Override protected void onResume(){super.onResume();visible=true;updateNetwork();handler.postDelayed(autoScan,500);}
    @Override protected void onPause(){visible=false;handler.removeCallbacks(autoScan);if(scanner!=null)scanner.stop();super.onPause();}
    @Override protected void onDestroy(){if(scanner!=null)scanner.shutdown();handler.removeCallbacksAndMessages(null);super.onDestroy();}
    private final Runnable autoScan=()->{if(visible)startScan();};

    private void buildUi(){
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); scroll.setBackgroundColor(0xFF0B1118);
        LinearLayout root=new LinearLayout(this); root.setOrientation(1); root.setPadding(dp(20),dp(22),dp(20),dp(26)); scroll.addView(root);
        TextView tag=text("WIRELESS DISPLAY ASSISTANT",11,0xFF66D9C3,true); tag.setLetterSpacing(.12f); root.addView(tag);
        root.addView(text("CAST",34,0xFFF2F6F8,true));
        TextView sub=text("Поиск телевизоров и запуск системного дублирования Samsung",14,0xFF9BAAB5,false); sub.setPadding(0,dp(5),0,dp(20)); root.addView(sub);
        LinearLayout nc=card(); nc.addView(text("СЕТЬ",11,0xFF66D9C3,true)); net=text("Проверяем Wi‑Fi…",14,0xFFEAF0F3,true); nc.addView(net); root.addView(nc,match());
        scan=button("Найти телевизор",true); scan.setOnClickListener(v->{devices.clear();list.removeAllViews();status.setText("Ищем устройства…");scan.setText("Поиск…");startScan();});
        LinearLayout.LayoutParams sp=match();sp.topMargin=dp(14);root.addView(scan,sp);
        status=text("Поиск запускается автоматически.",13,0xFF9BAAB5,false);status.setPadding(2,dp(12),2,dp(16));root.addView(status);
        root.addView(text("УСТРОЙСТВА В СЕТИ",11,0xFF66D9C3,true)); list=new LinearLayout(this);list.setOrientation(1);root.addView(list,match());
        LinearLayout cc=card();cc.addView(text("ДУБЛИРОВАНИЕ ЭКРАНА",11,0xFF66D9C3,true));
        TextView info=text("Изображение передаёт системная функция Samsung Smart View. Приложение не подменяет Miracast и не требует установки на телевизор.",14,0xFFD4DDE2,false);info.setPadding(0,dp(8),0,dp(12));cc.addView(info);
        Button connect=button("Открыть настройки подключения",true);connect.setOnClickListener(v->openCast());cc.addView(connect,match());root.addView(cc,match());
        Button help=button("Инструкция подключения",false);help.setOnClickListener(v->showHelp());LinearLayout.LayoutParams hp=match();hp.topMargin=dp(10);root.addView(help,hp);
        TextView foot=text("Локальный поиск • Без аккаунта • Без приложения на телевизоре",11,0xFF71818D,false);foot.setGravity(Gravity.CENTER);foot.setPadding(0,dp(20),0,0);root.addView(foot);
        setContentView(scroll);
    }
    private void startScan(){if(scanner!=null)scanner.scan();updateNetwork();}
    private void addDevice(TvDevice d){
        if(devices.containsKey(d.id))return;devices.put(d.id,d);
        LinearLayout item=card();item.addView(text(d.name,16,0xFFF2F6F8,true));
        item.addView(text(d.protocol+"  •  "+d.address,12,0xFF9BAAB5,false));
        if(!d.detail.isEmpty())item.addView(text(d.detail,11,0xFF71818D,false));
        list.addView(item,match());
    }
    private void openCast(){
        Intent[] intents={new Intent("android.settings.WIFI_DISPLAY_SETTINGS"),new Intent("android.settings.CAST_SETTINGS"),new Intent(Settings.ACTION_WIFI_SETTINGS)};
        for(Intent i:intents)try{if(i.resolveActivity(getPackageManager())!=null){startActivity(i);return;}}catch(Exception ignored){}
        new AlertDialog.Builder(this).setTitle("Samsung Smart View")
            .setMessage("Откройте быстрые настройки свайпом вниз два раза и нажмите Smart View. На телевизоре Sony выберите INPUT → Screen mirroring, если эта функция есть.")
            .setPositiveButton("Понятно",null).show();
    }
    private void showHelp(){
        new AlertDialog.Builder(this).setTitle("Как дублировать экран")
            .setMessage("1. На Sony BRAVIA откройте INPUT → Screen mirroring (если доступно).\n\n2. На Galaxy откройте быстрые настройки свайпом вниз дважды.\n\n3. Нажмите Smart View, выберите телевизор и подтвердите соединение.\n\nMiracast часто использует Wi‑Fi Direct, поэтому подключение не всегда идёт через общий роутер. Если телевизор не поддерживает Miracast, приложение не может добавить ему приёмник.")
            .setPositiveButton("Открыть Smart View",(d,w)->openCast()).setNegativeButton("Закрыть",null).show();
    }
    private void updateNetwork(){
        ConnectivityManager cm=(ConnectivityManager)getSystemService(Context.CONNECTIVITY_SERVICE);
        Network n=cm==null?null:cm.getActiveNetwork();NetworkCapabilities c=n==null?null:cm.getNetworkCapabilities(n);
        boolean wifi=c!=null&&c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
        if(net!=null)net.setText(wifi?"Телефон подключён к Wi‑Fi":"Подключитесь к Wi‑Fi для поиска телевизора");
    }
    private LinearLayout card(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(15),dp(14),dp(15),dp(14));GradientDrawable bg=new GradientDrawable();bg.setColor(0xFF141F29);bg.setCornerRadius(dp(17));bg.setStroke(dp(1),0xFF243541);l.setBackground(bg);LinearLayout.LayoutParams p=match();p.bottomMargin=dp(8);l.setLayoutParams(p);return l;}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,1);return t;}
    private Button button(String s,boolean primary){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(primary?0xFF071410:0xFFEAF0F3);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(primary?0xFF66D9C3:0xFF243541));return b;}
    private LinearLayout.LayoutParams match(){return new LinearLayout.LayoutParams(-1,-2);}
    private int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
}
