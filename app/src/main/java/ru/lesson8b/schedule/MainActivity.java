package ru.lesson8b.schedule;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Environment;
import android.provider.Settings;
import androidx.core.content.FileProvider;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Switch;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class MainActivity extends Activity {
    private final Handler handler = new Handler();
    private LinearLayout root, content, nav;
    private int page = 0;
    private boolean brightAccent, compact;
    private SharedPreferences prefs;
    private long pendingDownload = -1;
    private BroadcastReceiver downloadReceiver;
    private final int bg = Color.rgb(10, 14, 21);
    private final int white = Color.rgb(241, 245, 252);
    private final int muted = Color.rgb(164, 176, 194);
    private int accent;
    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (page == 0 && content != null) showHome(false);
            handler.postDelayed(this, 30000);
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("appearance", MODE_PRIVATE);
        brightAccent = prefs.getBoolean("bright", false);
        compact = prefs.getBoolean("compact", false);
        accent = brightAccent ? Color.rgb(215, 224, 239) : Color.rgb(174, 198, 229);
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        getWindow().getDecorView().setSystemUiVisibility(0);
        buildShell();
        registerDownloadReceiver();
        showHome(true);
    }

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }
    private GradientDrawable shape(int color, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Color.argb(165,Math.min(255,Color.red(color)+24),Math.min(255,Color.green(color)+26),Math.min(255,Color.blue(color)+30)),Color.argb(145,Color.red(color),Color.green(color),Color.blue(color))});
        d.setCornerRadius(dp(radius));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }
    private TextView label(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(color);
        t.setLetterSpacing(size <= 11 ? .08f : 0f);
        if (bold) t.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        else t.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        return t;
    }
    private LinearLayout column() { LinearLayout l=new LinearLayout(this); l.setOrientation(1); return l; }
    private LinearLayout row() { LinearLayout l=new LinearLayout(this); l.setOrientation(0); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    private void space(LinearLayout p,int h) { View v=new View(this); p.addView(v,new LinearLayout.LayoutParams(1,dp(h))); }
    private LinearLayout.LayoutParams lp(int w,int h) { return new LinearLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h)); }
    private LinearLayout glass() {
        LinearLayout c=column(); c.setPadding(dp(17),dp(16),dp(17),dp(16));
        c.setBackground(shape(Color.rgb(29,36,49),Color.argb(48,235,243,255),24));
        c.setElevation(dp(5));
        c.setForeground(shape(Color.TRANSPARENT,Color.argb(24,255,255,255),24));
        return c;
    }
    private void buildShell() {
        root=column();
        GradientDrawable backdrop=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{Color.rgb(19,27,40),Color.rgb(9,13,20),Color.rgb(14,20,30)});
        root.setBackground(backdrop);
        root.setPadding(dp(20),dp(22),dp(20),dp(12));
        setContentView(root);
        LinearLayout header=row();
        LinearLayout brand=column();
        brand.addView(label("8Б  /  SCHOOL",10,accent,true));
        TextView title=label("Расписание",27,white,true);
        LinearLayout.LayoutParams t=lp(-2,-2); t.topMargin=dp(4); brand.addView(title,t);
        header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        TextView date=label(LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM",new Locale("ru"))).toUpperCase(),11,muted,true);
        date.setPadding(dp(12),dp(9),dp(12),dp(9)); date.setBackground(shape(Color.rgb(29,36,49),Color.argb(45,235,243,255),30));
        header.addView(date);
        root.addView(header);
        content=column(); LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,0,1); cp.topMargin=dp(18); cp.bottomMargin=dp(10); root.addView(content,cp);
        nav=row(); nav.setPadding(dp(5),dp(6),dp(5),dp(6)); nav.setBackground(shape(Color.rgb(22,28,39),Color.argb(38,235,243,255),25));
        root.addView(nav,lp(-1,60)); updateNav();
    }
    private void updateNav() {
        nav.removeAllViews();
        String[] names={"Сегодня","Неделя","Настройки","О приложении"};
        String[] icons={"◷","▦","⚙","✦"};
        for(int i=0;i<4;i++) {
            final int index=i;
            LinearLayout item=column(); item.setGravity(Gravity.CENTER);
            TextView tx=label(icons[i]+"  "+names[i],11,page==i?accent:muted,true);
            tx.setGravity(Gravity.CENTER); item.addView(tx);
            if(page==i) { item.setBackground(shape(Color.rgb(43,54,72),Color.argb(65,210,222,242),18)); }
            item.setOnClickListener(v->{page=index; updateNav(); if(index==0)showHome(true); else if(index==1)showWeek(); else if(index==2)showSettings(); else showAbout();});
            nav.addView(item,new LinearLayout.LayoutParams(0,-1,1));
        }
    }
    private void startContent(boolean animate) {
        content.removeAllViews();
        if(animate){content.setAlpha(0f);content.setTranslationY(dp(12));content.animate().alpha(1f).translationY(0).setDuration(280).setInterpolator(new DecelerateInterpolator()).start();}
    }
    private void showHome(boolean animate) {
        startContent(animate);
        DayOfWeek day=LocalDate.now().getDayOfWeek(); LocalTime now=LocalTime.now();
        LinearLayout hero=glass();
        TextView eyebrow=label(ScheduleData.dayName(day).toUpperCase(Locale.ROOT)+"  ·  СЕГОДНЯ",10,accent,true);
        hero.addView(eyebrow); space(hero,12);
        hero.addView(label(ScheduleData.currentSubject(day,now),25,white,true)); space(hero,7);
        hero.addView(label(ScheduleData.statusNow(day,now),13,muted,false)); space(hero,15);
        TextView remain=label(ScheduleData.remaining(day,now),13,accent,true);
        remain.setPadding(dp(11),dp(8),dp(11),dp(8)); remain.setBackground(shape(Color.rgb(40,52,70),Color.argb(55,210,222,242),14)); hero.addView(remain);
        content.addView(hero,lp(-1,-2));
        LinearLayout top=row(); top.setGravity(Gravity.CENTER_VERTICAL);
        TextView heading=label("ТВОИ УРОКИ",12,white,true); top.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
        top.addView(label(String.format(Locale.getDefault(),"%d занятий",ScheduleData.subjects(day).length),11,muted,false));
        LinearLayout.LayoutParams tp=lp(-1,-2);tp.topMargin=dp(22);tp.bottomMargin=dp(11);content.addView(top,tp);
        addDayList(day);
        TextView footer=label("РАСПИСАНИЕ 8Б",10,muted,false); footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams fp=lp(-1,-2);fp.topMargin=dp(12);content.addView(footer,fp);
    }
    private void addDayList(DayOfWeek day) {
        ScrollView sc=new ScrollView(this); sc.setFillViewport(false);
        LinearLayout list=column(); String[] subjects=ScheduleData.subjects(day);
        if(subjects.length==0){LinearLayout c=glass();c.addView(label("Выходной. Время перезагрузиться.",16,white,true));list.addView(c);}
        for(int i=0;i<subjects.length;i++) {
            final int n=i;
            LinearLayout item=row(); item.setPadding(dp(14),dp(compact?10:13),dp(14),dp(compact?10:13));
            item.setBackground(shape(isCurrent(day,i)?Color.rgb(43,56,76):Color.rgb(27,35,49),isCurrent(day,i)?accent:Color.argb(42,235,243,255),18));
            LinearLayout num=column();num.setGravity(Gravity.CENTER);
            TextView number=label(String.format(Locale.US,"%02d",i+1),14,isCurrent(day,i)?accent:muted,true);num.addView(number);
            item.addView(num,lp(32,-2));
            LinearLayout info=column();info.setPadding(dp(12),0,0,0);
            info.addView(label(subjects[i],15,white,true));
            TextView time=label(ScheduleData.start(day,i)+" — "+ScheduleData.end(day,i),11,muted,false);
            LinearLayout.LayoutParams q=lp(-2,-2);q.topMargin=dp(4);info.addView(time,q);
            item.addView(info,new LinearLayout.LayoutParams(0,-2,1));
            if(isCurrent(day,i))item.addView(label("СЕЙЧАС",9,accent,true));
            LinearLayout.LayoutParams p=lp(-1,-2);p.bottomMargin=dp(8);list.addView(item,p);
        }
        sc.addView(list);content.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
    }
    private boolean isCurrent(DayOfWeek d,int i){LocalTime n=LocalTime.now();return d==LocalDate.now().getDayOfWeek()&&!n.isBefore(LocalTime.parse(ScheduleData.start(d,i)))&&n.isBefore(LocalTime.parse(ScheduleData.end(d,i)));}
    private void showWeek() {
        startContent(true);
        content.addView(label("ПЯТЬ ДНЕЙ — ОДИН ПЛАН",10,accent,true));space(content,7);
        content.addView(label("Неделя 8Б",25,white,true));space(content,15);
        ScrollView sc=new ScrollView(this);LinearLayout list=column();
        for(int i=0;i<5;i++){
            final int ix=i; DayOfWeek d=DayOfWeek.of(i+1);
            LinearLayout card=glass(); LinearLayout head=row();
            head.addView(label(ScheduleData.dayName(d),16,white,true),new LinearLayout.LayoutParams(0,-2,1));
            head.addView(label(String.format(Locale.getDefault(),"%d уроков",ScheduleData.subjects(d).length),10,accent,true));
            card.addView(head);space(card,10);
            String[] ss=ScheduleData.subjects(d);
            for(int j=0;j<ss.length;j++){
                card.addView(label((j+1)+".  "+ss[j]+"     "+ScheduleData.start(d,j),12,muted,false));
                if(j<ss.length-1)space(card,7);
            }
            LinearLayout.LayoutParams p=lp(-1,-2);p.bottomMargin=dp(10);list.addView(card,p);
        }
        sc.addView(list);content.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
    }
    private void showSettings() {
        startContent(true);
        content.addView(label("ПЕРСОНАЛИЗАЦИЯ",10,accent,true));space(content,7);
        content.addView(label("Настройки",25,white,true));space(content,16);
        LinearLayout a=glass();a.addView(label("Внешний вид",17,white,true));space(a,5);
        a.addView(label("Настрой приложение под себя",12,muted,false));space(a,13);
        addToggle(a,"Светлый акцент","Мягкий холодный оттенок",brightAccent,v->{brightAccent=v;savePrefs();});
        addToggle(a,"Компактные уроки","Показывать расписание плотнее",compact,v->{compact=v;savePrefs();});
        content.addView(a,lp(-1,-2));space(content,12);
        LinearLayout b=glass();b.addView(label("О приложении",17,white,true));space(b,8);
        b.addView(label("Расписание 8Б · версия 1.1",13,muted,false));space(b,5);
        b.addView(label("Виджет обновляется автоматически. Настройки сохраняются на устройстве.",12,muted,false));
        space(b,13);
        TextView update=label("↻   ПРОВЕРИТЬ ОБНОВЛЕНИЯ",12,accent,true);
        update.setGravity(Gravity.CENTER);update.setPadding(dp(12),dp(13),dp(12),dp(13));
        update.setBackground(shape(Color.rgb(48,63,83),Color.argb(95,210,226,248),18));
        update.setOnClickListener(v->checkForUpdates());b.addView(update);
        content.addView(b,lp(-1,-2));space(content,12);
        LinearLayout admin=glass();
        admin.addView(label("Администрирование",17,white,true));space(admin,6);
        admin.addView(label("Изменение общего расписания и история правок",12,muted,false));space(admin,12);
        TextView openAdmin=label("ОТКРЫТЬ АДМИН-ПАНЕЛЬ  →",12,accent,true);
        openAdmin.setPadding(dp(12),dp(13),dp(12),dp(13));
        openAdmin.setBackground(shape(Color.rgb(42,54,72),Color.argb(75,210,222,242),16));
        openAdmin.setOnClickListener(v->startActivity(new android.content.Intent(this,AdminActivity.class)));
        admin.addView(openAdmin);content.addView(admin,lp(-1,-2));
    }
    private interface Toggle { void changed(boolean value); }
    private void addToggle(LinearLayout box,String title,String desc,boolean checked,Toggle callback) {
        LinearLayout r=row();LinearLayout txt=column();
        txt.addView(label(title,14,white,true));TextView sub=label(desc,10,muted,false);LinearLayout.LayoutParams sp=lp(-2,-2);sp.topMargin=dp(3);txt.addView(sub,sp);
        r.addView(txt,new LinearLayout.LayoutParams(0,-2,1));
        Switch sw=new Switch(this);sw.setButtonTintList(null);sw.setChecked(checked);sw.setOnCheckedChangeListener((v,on)->callback.changed(on));r.addView(sw);
        LinearLayout.LayoutParams p=lp(-1,-2);p.topMargin=dp(10);box.addView(r,p);
    }
    private void savePrefs(){prefs.edit().putBoolean("bright",brightAccent).putBoolean("compact",compact).apply();accent=brightAccent?Color.rgb(215,224,239):Color.rgb(174,198,229);updateNav();showSettings();}
    private void showAbout() {
        startContent(true);
        LinearLayout card=glass();card.setGravity(Gravity.CENTER_HORIZONTAL);card.setPadding(dp(22),dp(28),dp(22),dp(28));
        TextView logo=label("8Б",54,accent,true);logo.setGravity(Gravity.CENTER);card.addView(logo);space(card,8);
        card.addView(label("РАСПИСАНИЕ 8Б",11,muted,true));space(card,18);
        card.addView(label("Расписание восьмого б",22,white,true));space(card,8);
        TextView desc=label("Уроки и виджет на каждый день.",13,muted,false);desc.setGravity(Gravity.CENTER);card.addView(desc);
        content.addView(card,lp(-1,-2));space(content,14);
        TextView version=label("ВЕРСИЯ 1.1",10,muted,true);version.setGravity(Gravity.CENTER);content.addView(version);
    }
    private void syncScheduleFromCloud(){
        SupabaseClient.fetchSchedule("",new SupabaseClient.Callback<org.json.JSONArray>(){
            @Override public void onSuccess(org.json.JSONArray rows){
                java.util.ArrayList<String>[] subjects=new java.util.ArrayList[5];
                java.util.ArrayList<String>[] starts=new java.util.ArrayList[5];
                java.util.ArrayList<String>[] ends=new java.util.ArrayList[5];
                for(int d=0;d<5;d++){subjects[d]=new java.util.ArrayList<>();starts[d]=new java.util.ArrayList<>();ends[d]=new java.util.ArrayList<>();}
                for(int i=0;i<rows.length();i++)try{org.json.JSONObject r=rows.getJSONObject(i);int d=r.getInt("weekday")-1;if(d>=0&&d<5){while(subjects[d].size()<r.getInt("lesson_number")){subjects[d].add("");starts[d].add("08:00");ends[d].add("08:40");}int n=r.getInt("lesson_number")-1;subjects[d].set(n,r.getString("subject"));starts[d].set(n,r.optString("starts_at","08:00:00").substring(0,5));ends[d].set(n,r.optString("ends_at","08:40:00").substring(0,5));}}catch(Exception ignored){}
                for(int d=0;d<5;d++){ScheduleData.DAYS[d]=subjects[d].toArray(new String[0]);ScheduleData.START_BY_DAY[d]=starts[d].toArray(new String[0]);ScheduleData.END_BY_DAY[d]=ends[d].toArray(new String[0]);}
                if(page==0)showHome(false);else if(page==1)showWeek();
            }
            @Override public void onError(String error){}
        });
    }
    @Override protected void onResume(){super.onResume();syncScheduleFromCloud();handler.removeCallbacks(ticker);handler.post(ticker);}
    private void checkForUpdates(){
        android.widget.Toast.makeText(this,"Проверяем обновления…",android.widget.Toast.LENGTH_SHORT).show();
        new Thread(()->{try{
            java.net.HttpURLConnection c=(java.net.HttpURLConnection)new java.net.URL("https://api.github.com/repos/fasted222112-cmd/raspisanie-8b/releases/latest").openConnection();
            c.setConnectTimeout(12000);c.setReadTimeout(12000);c.setRequestProperty("Accept","application/vnd.github+json");
            int code=c.getResponseCode();if(code==404)throw new Exception("Пока нет опубликованного релиза. Попробуй позже.");if(code<200||code>=300)throw new Exception("Ошибка проверки ("+code+")");
            java.io.BufferedReader br=new java.io.BufferedReader(new java.io.InputStreamReader(c.getInputStream(),java.nio.charset.StandardCharsets.UTF_8));StringBuilder sb=new StringBuilder();String line;while((line=br.readLine())!=null)sb.append(line);br.close();c.disconnect();
            org.json.JSONObject release=new org.json.JSONObject(sb.toString());String tag=release.optString("tag_name","");int latest=Integer.parseInt(tag.substring(tag.lastIndexOf(".")+1).replaceAll("[^0-9]",""));
            PackageInfo pi=getPackageManager().getPackageInfo(getPackageName(),0);long installed=android.os.Build.VERSION.SDK_INT>=28?pi.getLongVersionCode():pi.versionCode;
            if(latest<=installed){runOnUiThread(()->android.widget.Toast.makeText(this,"У тебя уже последняя версия.",android.widget.Toast.LENGTH_LONG).show());return;}
            org.json.JSONArray assets=release.optJSONArray("assets");String apk=null;if(assets!=null)for(int i=0;i<assets.length();i++){org.json.JSONObject a=assets.getJSONObject(i);if(a.optString("name").endsWith(".apk")){apk=a.optString("browser_download_url");break;}}
            if(apk==null||apk.isEmpty())throw new Exception("В релизе пока нет APK-файла.");String url=apk;
            runOnUiThread(()->new android.app.AlertDialog.Builder(this).setTitle("Доступно обновление").setMessage("Найдена новая версия "+tag+". Скачать и установить её?").setNegativeButton("Позже",null).setPositiveButton("Обновить",(d,w)->downloadUpdate(url)).show());
        }catch(Exception e){runOnUiThread(()->android.widget.Toast.makeText(this,e.getMessage()==null?"Ошибка обновления":e.getMessage(),android.widget.Toast.LENGTH_LONG).show());}}).start();
    }
    private void downloadUpdate(String url){try{DownloadManager dm=(DownloadManager)getSystemService(DOWNLOAD_SERVICE);DownloadManager.Request req=new DownloadManager.Request(Uri.parse(url));req.setTitle("Расписание 8Б — обновление");req.setDescription("Загрузка новой версии");req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);req.setDestinationInExternalFilesDir(this,Environment.DIRECTORY_DOWNLOADS,"raspisanie-8b-update.apk");pendingDownload=dm.enqueue(req);android.widget.Toast.makeText(this,"Загрузка обновления началась.",android.widget.Toast.LENGTH_LONG).show();}catch(Exception e){android.widget.Toast.makeText(this,"Ошибка загрузки: "+e.getMessage(),android.widget.Toast.LENGTH_LONG).show();}}
    private void registerDownloadReceiver(){
        downloadReceiver=new BroadcastReceiver(){@Override public void onReceive(Context context,Intent intent){if(!DownloadManager.ACTION_DOWNLOAD_COMPLETE.equals(intent.getAction()))return;long id=intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID,-1);if(id!=pendingDownload)return;DownloadManager dm=(DownloadManager)getSystemService(DOWNLOAD_SERVICE);try(android.database.Cursor cur=dm.query(new DownloadManager.Query().setFilterById(id))){if(cur==null||!cur.moveToFirst()||cur.getInt(cur.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))!=DownloadManager.STATUS_SUCCESSFUL){android.widget.Toast.makeText(MainActivity.this,"Не удалось скачать APK.",android.widget.Toast.LENGTH_LONG).show();return;}
            Uri uri=FileProvider.getUriForFile(MainActivity.this,getPackageName()+".fileprovider",new java.io.File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),"raspisanie-8b-update.apk"));
            if(android.os.Build.VERSION.SDK_INT>=26&&!getPackageManager().canRequestPackageInstalls()){startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())));android.widget.Toast.makeText(MainActivity.this,"Разреши установку приложений для Расписания 8Б, затем повтори обновление.",android.widget.Toast.LENGTH_LONG).show();return;}
            Intent install=new Intent(Intent.ACTION_VIEW);install.setDataAndType(uri,"application/vnd.android.package-archive");install.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(install);
        }catch(Exception e){android.widget.Toast.makeText(MainActivity.this,"Ошибка установщика: "+e.getMessage(),android.widget.Toast.LENGTH_LONG).show();}}};
        IntentFilter filter=new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);if(android.os.Build.VERSION.SDK_INT>=33)registerReceiver(downloadReceiver,filter,Context.RECEIVER_NOT_EXPORTED);else registerReceiver(downloadReceiver,filter);
    }
    @Override protected void onDestroy(){if(downloadReceiver!=null)try{unregisterReceiver(downloadReceiver);}catch(Exception ignored){}super.onDestroy();}
    @Override protected void onPause(){handler.removeCallbacks(ticker);super.onPause();}
}