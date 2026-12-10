package ru.lesson8b.schedule;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.text.Editable;
import android.text.TextWatcher;
import java.util.ArrayList;
import java.util.TreeMap;

import org.json.JSONArray;
import org.json.JSONObject;

import java.time.DayOfWeek;
import java.util.Locale;

public class AdminActivity extends Activity {
    private final int bg=Color.rgb(10,14,21), white=Color.rgb(241,245,252), muted=Color.rgb(164,176,194);
    private int accent=Color.rgb(174,198,229);
    private final int[] accents={
        Color.rgb(104,169,245),Color.rgb(167,139,250),Color.rgb(240,138,184),
        Color.rgb(242,140,117),Color.rgb(232,180,93),Color.rgb(98,205,176),
        Color.rgb(85,185,138),Color.rgb(85,199,217),Color.rgb(120,140,235),
        Color.rgb(174,198,229)
    };
    private LinearLayout root, body;
    private ScrollView bodyScroll;
    private final StringBuilder pinInput = new StringBuilder();
    private TextView pinDots;
    private static String sessionAdminPin="";
    private static boolean sessionAuthorized=false;
    private String adminPin="";
    private boolean authorized=false;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        int accentIndex=getSharedPreferences("appearance",MODE_PRIVATE).getInt("accent_index",9);
        if(accentIndex>=0&&accentIndex<accents.length)accent=accents[accentIndex];
        shell();
        if (sessionAuthorized && sessionAdminPin != null && !sessionAdminPin.isEmpty()) {
            adminPin = sessionAdminPin;
            authorized = true;
            showDashboard();
        } else {
            askPin();
        }
    }
    private int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    private GradientDrawable shape(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(18));d.setStroke(dp(1),Color.argb(45,235,243,255));return d;}
    private TextView text(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;
    }
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    private void shell(){
        root=col();root.setPadding(dp(20),dp(22),dp(20),dp(20));root.setBackgroundColor(bg);setContentView(root);
        root.addView(text("АДМИНИСТРИРОВАНИЕ",10,accent,true));
        TextView title=text("Панель 8Б",27,white,true);LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(-1,-2);tp.topMargin=dp(5);root.addView(title,tp);
        bodyScroll=new ScrollView(this);
        bodyScroll.setFillViewport(true);
        bodyScroll.setClipToPadding(false);
        bodyScroll.setVerticalScrollBarEnabled(false);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,0,1);p.topMargin=dp(18);
        root.addView(bodyScroll,p);
        body=col();body.setPadding(0,0,0,dp(28));
        bodyScroll.addView(body,new ScrollView.LayoutParams(-1,-2));
    }
    private void askPin(){
        pinInput.setLength(0);
        body.removeAllViews();
        LinearLayout panel=col();
        panel.setGravity(Gravity.CENTER_HORIZONTAL);
        panel.setPadding(dp(8),dp(18),dp(8),dp(20));

        TextView icon=text("⌑",34,accent,true);
        icon.setGravity(Gravity.CENTER);
        GradientDrawable iconBg=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.argb(45,174,198,229),Color.argb(18,174,198,229)});
        iconBg.setCornerRadius(dp(24));iconBg.setStroke(dp(1),Color.argb(55,235,243,255));
        icon.setBackground(iconBg);
        panel.addView(icon,new LinearLayout.LayoutParams(dp(72),dp(72)));

        TextView heading=text("Вход в админ-панель",22,white,true);
        heading.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2);hp.topMargin=dp(20);panel.addView(heading,hp);
        TextView hint=text("Введи один из двух действующих PIN-кодов",13,muted,false);
        hint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(-1,-2);mp.topMargin=dp(8);panel.addView(hint,mp);

        pinDots=text("○  ○  ○  ○  ○  ○",25,accent,true);
        pinDots.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dpms=new LinearLayout.LayoutParams(-1,dp(54));dpms.topMargin=dp(22);panel.addView(pinDots,dpms);

        LinearLayout keypad=col();
        keypad.setPadding(dp(8),dp(8),dp(8),dp(8));
        keypad.setBackground(shape(Color.rgb(20,28,41)));
        String[][] keys={{"1","2","3"},{"4","5","6"},{"7","8","9"},{"⌫","0","Очистить"}};
        for(String[] keyRow:keys){
            LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER);
            for(String key:keyRow){
                TextView keyView=text(key,key.length()>1?13:23,white,true);
                keyView.setGravity(Gravity.CENTER);
                GradientDrawable keyBg=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                        new int[]{Color.argb(34,255,255,255),Color.argb(16,255,255,255)});
                keyBg.setCornerRadius(dp(18));keyBg.setStroke(dp(1),Color.argb(30,235,243,255));
                keyView.setBackground(keyBg);
                LinearLayout.LayoutParams kp=new LinearLayout.LayoutParams(0,dp(58),1);
                kp.setMargins(dp(5),dp(5),dp(5),dp(5));row.addView(keyView,kp);
                keyView.setOnClickListener(v->{
                    if(key.equals("⌫")){
                        if(pinInput.length()>0)pinInput.deleteCharAt(pinInput.length()-1);
                    }else if(key.equals("Очистить")){
                        pinInput.setLength(0);
                    }else if(pinInput.length()<8){
                        pinInput.append(key);
                    }
                    refreshPinDots();
                });
            }
            keypad.addView(row,new LinearLayout.LayoutParams(-1,-2));
        }
        LinearLayout.LayoutParams keyp=new LinearLayout.LayoutParams(-1,-2);keyp.topMargin=dp(20);
        panel.addView(keypad,keyp);

        TextView submit=text("Продолжить",15,Color.rgb(10,14,21),true);
        submit.setGravity(Gravity.CENTER);
        GradientDrawable submitBg=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{accent,Color.rgb(210,224,242)});
        submitBg.setCornerRadius(dp(18));submit.setBackground(submitBg);
        LinearLayout.LayoutParams sbp=new LinearLayout.LayoutParams(-1,dp(54));sbp.topMargin=dp(16);panel.addView(submit,sbp);
        submit.setOnClickListener(v->submitPin());

        TextView cancel=text("Отмена",14,muted,true);
        cancel.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,dp(46));cp.topMargin=dp(4);panel.addView(cancel,cp);
        cancel.setOnClickListener(v->finish());
        body.addView(panel,new LinearLayout.LayoutParams(-1,-2));
        refreshPinDots();
    }

    private void refreshPinDots(){
        if(pinDots==null)return;
        StringBuilder dots=new StringBuilder();
        int count=Math.max(6,pinInput.length());
        for(int i=0;i<count;i++){
            if(i>0)dots.append("  ");
            dots.append(i<pinInput.length()?"●":"○");
        }
        pinDots.setText(dots.toString());
    }

    private void submitPin(){
        if(pinInput.length()==0){toast("Введи PIN-код");return;}
        final String value=pinInput.toString();
        SupabaseClient.validateAdminPin(value,new SupabaseClient.Callback<Boolean>(){
            @Override public void onSuccess(Boolean valid){
                if(isFinishing())return;
                if(Boolean.TRUE.equals(valid)){
                    adminPin=value;authorized=true;sessionAdminPin=value;sessionAuthorized=true;
                    showDashboard();
                }else{
                    pinInput.setLength(0);refreshPinDots();toast("Неверный PIN-код");
                }
            }
            @Override public void onError(String error){
                if(isFinishing())return;
                toast("Не удалось проверить PIN: "+error);
            }
        });
    }
    private void showDashboard(){
        if(!authorized)return;body.removeAllViews();
        TextView status=text("ДОСТУП ПО PIN-КОДУ",11,accent,true);body.addView(status);
        addAction("Устройства и пользователи","Список телефонов, активность, баны",this::showDevices);
        addAction("Диагностика устройств","Автоматически проверить производителей и модели",this::showDeviceDiagnostics);
        addAction("Рассылка уведомлений","Отправить объявление всем пользователям приложения",this::showBroadcastComposer);
        addAction("Статистика","Всего устройств, активность за 24 часа, баны",this::showStats);
        addAction("Журнал администрирования","История блокировок и разблокировок",this::showAudit);
        addAction("Экспорт устройств","Поделиться списком зарегистрированных телефонов",this::exportDevices);
        addAction("Экспорт журнала","Поделиться историей действий администратора",this::exportAudit);
        addAction("Диагностика приложения","Версия, модель телефона и сведения об установке",this::showDiagnostics);
        addAction("Расписание","Редактирование уроков и времени",this::loadSchedule);
        addAction("История расписания","Последние 50 изменений",this::showHistory);
        addAction("Выйти","Завершить административную сессию",()->{
            adminPin="";authorized=false;sessionAdminPin="";sessionAuthorized=false;finish();
        });
    }
    private void addAction(String title,String sub,Runnable action){
        LinearLayout c=col();c.setPadding(dp(16),dp(15),dp(16),dp(15));c.setBackground(shape(Color.rgb(29,36,49)));
        c.addView(text(title,16,white,true));TextView s=text(sub,12,muted,false);LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2);sp.topMargin=dp(5);c.addView(s,sp);
        c.setOnClickListener(v->action.run());LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(10);body.addView(c,p);
    }

    private void showBroadcastComposer() {
        if (!authorized) return;
        LinearLayout form=col();
        form.setPadding(dp(8),dp(8),dp(8),dp(4));
        TextView hint=text("Сообщение получат все устройства, зарегистрированные в приложении. Оно появится при следующем открытии приложения.",12,muted,false);
        form.addView(hint);
        EditText titleInput=new EditText(this);
        titleInput.setSingleLine(true);
        titleInput.setTextColor(white);
        titleInput.setHintTextColor(muted);
        titleInput.setHint("Заголовок уведомления");
        LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(-1,dp(54));ep.topMargin=dp(12);form.addView(titleInput,ep);
        EditText messageInput=new EditText(this);
        messageInput.setTextColor(white);
        messageInput.setHintTextColor(muted);
        messageInput.setHint("Текст уведомления");
        messageInput.setGravity(Gravity.TOP|Gravity.START);
        messageInput.setMinLines(3);
        messageInput.setMaxLines(6);
        LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(-1,dp(120));mp.topMargin=dp(8);form.addView(messageInput,mp);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Новая рассылка").setView(form)
                .setNegativeButton("Отмена",null).setPositiveButton("Отправить",null).create();
        dialog.setOnShowListener(ignored->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String title=titleInput.getText().toString().trim();
            String message=messageInput.getText().toString().trim();
            if(title.isEmpty()||message.isEmpty()){toast("Заполни заголовок и текст");return;}
            if(title.length()>100||message.length()>1000){toast("Заголовок до 100, текст до 1000 символов");return;}
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
            SupabaseClient.sendAdminNotification(adminPin,title,message,new SupabaseClient.Callback<JSONObject>(){
                @Override public void onSuccess(JSONObject result){
                    if(isFinishing())return;
                    dialog.dismiss();
                    toast("Рассылка сохранена. Получателей: "+result.optInt("recipients",0));
                }
                @Override public void onError(String error){
                    if(isFinishing())return;
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                    toast("Не удалось отправить: "+error);
                }
            });
        }));
        dialog.show();
    }

    private boolean isDeviceRecentlySeen(String value) {
        if (value == null || value.trim().isEmpty()) return false;
        try {
            long seen = java.time.Instant.parse(value).toEpochMilli();
            long age = System.currentTimeMillis() - seen;
            return age >= -60000L && age <= 120000L;
        } catch (Exception ignored) {
            return false;
        }
    }

    private void showDevices() {
        if (!authorized) return;
        body.removeAllViews();
        body.addView(text("УСТРОЙСТВА",11,accent,true));
        addAction("Обновить список","Загрузить последние данные",this::showDevices);
        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setHint("Поиск по названию, модели или версии");
        search.setTextColor(white);
        search.setHintTextColor(muted);
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(-1, dp(48));
        searchParams.topMargin = dp(8);
        body.addView(search, searchParams);
        SupabaseClient.fetchAdminDevices(adminPin,new SupabaseClient.Callback<JSONArray>() {
            @Override public void onSuccess(JSONArray rows) {
                if (!authorized) return;
                ScrollView scroll=new ScrollView(AdminActivity.this);
                LinearLayout list=col();
                ArrayList<View> deviceCards = new ArrayList<>();
                for(int i=0;i<rows.length();i++) {
                    JSONObject d=rows.optJSONObject(i); if(d==null) continue;
                    String id=d.optString("device_id");
                    String name=d.optString("device_name","Android");
                    String profileName=d.optString("profile_name","").trim();
                    boolean banned=d.optBoolean("is_banned",false);
                    boolean active=isDeviceRecentlySeen(d.optString("last_seen",""));
                    LinearLayout item=col(); item.setPadding(dp(13),dp(12),dp(13),dp(12));
                    item.setBackground(shape(Color.rgb(27,35,49)));
                    item.addView(text(name,15,white,true));
                    String chatRole=d.optString("chat_role",d.optBoolean("is_chat_admin",false)?"admin":"none");
                    String roleBadge="vip".equals(chatRole)?"  ·  ★ VIP":
                            "moderator".equals(chatRole)?"  ·  🛡 МОДЕРАТОР":
                            "admin".equals(chatRole)?"  ·  👑 АДМИН":"";
                    int roleColor="vip".equals(chatRole)?Color.rgb(232,180,93):
                            "moderator".equals(chatRole)?Color.rgb(94,190,255):
                            "admin".equals(chatRole)?Color.rgb(194,150,255):accent;
                    item.addView(text(profileName.isEmpty() ? "Имя ученика не указано" : "Ученик: "+profileName+roleBadge,12,profileName.isEmpty()?muted:roleColor,true));
                    item.addView(text("Последняя активность: "+d.optString("last_seen","—"),11,muted,false));
                    String searchable = (name+" "+profileName+" "+d.optString("model","")+" "+d.optString("app_version","")).toLowerCase(Locale.ROOT);
                    item.setTag(searchable);
                    String deviceStatus = banned ? "ЗАБЛОКИРОВАН" : (active ? "В СЕТИ" : "НЕ В СЕТИ");
                    int statusColor = banned ? Color.rgb(255,130,130) : (active ? Color.rgb(105,210,150) : muted);
                    item.addView(text("Версия: "+d.optString("app_version","—")+" · "+deviceStatus,11,statusColor,true));
                    item.setOnClickListener(v->showDeviceActions(d));
                    LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(8);list.addView(item,p);
                    deviceCards.add(item);
                }
                search.addTextChangedListener(new TextWatcher() {
                    @Override public void beforeTextChanged(CharSequence s,int start,int count,int after) {}
                    @Override public void onTextChanged(CharSequence s,int start,int before,int count) {
                        String query=s.toString().trim().toLowerCase(Locale.ROOT);
                        for(View card:deviceCards) {
                            Object tag=card.getTag();
                            card.setVisibility(tag!=null && tag.toString().contains(query)?View.VISIBLE:View.GONE);
                        }
                    }
                    @Override public void afterTextChanged(Editable s) {}
                });
                scroll.addView(list);
                body.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
                if(rows.length()==0) list.addView(text("Пока ни одного устройства. Они появятся после запуска приложения.",13,muted,false));
            }
            @Override public void onError(String error) { toast("Ошибка устройств: "+error); }
        });
    }

    private void showDeviceDiagnostics() {
        if (!authorized) return;
        body.removeAllViews();
        body.addView(text("ДИАГНОСТИКА УСТРОЙСТВ",11,accent,true));
        addAction("← В меню администратора","Вернуться к остальным функциям",this::showDashboard);
        addAction("Обновить диагностику","Заново загрузить данные с сервера",this::showDeviceDiagnostics);
        TextView loading=text("Проверяем зарегистрированные устройства…",13,muted,false);
        LinearLayout.LayoutParams loadingParams=new LinearLayout.LayoutParams(-1,-2);
        loadingParams.topMargin=dp(16);
        body.addView(loading,loadingParams);

        SupabaseClient.fetchAdminDevices(adminPin,new SupabaseClient.Callback<JSONArray>() {
            @Override public void onSuccess(JSONArray rows) {
                if (!authorized || isFinishing()) return;
                body.removeView(loading);
                TreeMap<String,Integer> manufacturers=new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
                int android=0, apple=0, windows=0, unknown=0, banned=0;
                StringBuilder details=new StringBuilder();
                for(int i=0;i<rows.length();i++) {
                    JSONObject d=rows.optJSONObject(i);
                    if(d==null) continue;
                    String manufacturer=d.optString("manufacturer","").trim();
                    String model=d.optString("model","").trim();
                    String name=d.optString("device_name","Устройство").trim();
                    String key=manufacturer.isEmpty()?"Не указан":manufacturer;
                    manufacturers.put(key,manufacturers.containsKey(key)?manufacturers.get(key)+1:1);
                    String normalized=manufacturer.toLowerCase(Locale.ROOT);
                    if(normalized.contains("apple") || normalized.contains("ios")) apple++;
                    else if(normalized.contains("windows") || normalized.contains("microsoft")) windows++;
                    else if(!manufacturer.isEmpty()) android++;
                    else unknown++;
                    if(d.optBoolean("is_banned",false)) banned++;
                    details.append("\n").append(i+1).append(". ").append(name)
                            .append("\n   Производитель: ").append(key)
                            .append("\n   Модель: ").append(model.isEmpty()?"не указана":model)
                            .append("\n   ID установки: ").append(d.optString("device_id","не указан"))
                            .append("\n   Последняя активность: ").append(d.optString("last_seen","—"))
                            .append("\n");
                }
                LinearLayout summary=col();
                summary.setPadding(dp(15),dp(14),dp(15),dp(14));
                summary.setBackground(shape(Color.rgb(27,35,49)));
                summary.addView(text("Всего зарегистрировано: "+rows.length(),19,white,true));
                summary.addView(text("Android / другие производители: "+android,13,muted,false));
                summary.addView(text("Apple: "+apple+" · Windows: "+windows+" · Без производителя: "+unknown,13,muted,false));
                summary.addView(text("Заблокировано: "+banned,13,muted,false));
                LinearLayout.LayoutParams summaryParams=new LinearLayout.LayoutParams(-1,-2);
                summaryParams.topMargin=dp(14);
                body.addView(summary,summaryParams);

                TextView heading=text("ПО ПРОИЗВОДИТЕЛЯМ",11,accent,true);
                LinearLayout.LayoutParams headingParams=new LinearLayout.LayoutParams(-1,-2);
                headingParams.topMargin=dp(18);
                body.addView(heading,headingParams);
                if(manufacturers.isEmpty()) {
                    body.addView(text("Сервер пока не получил ни одного устройства.",13,muted,false));
                } else {
                    for(java.util.Map.Entry<String,Integer> entry:manufacturers.entrySet()) {
                        TextView line=text(entry.getKey()+" — "+entry.getValue(),14,white,true);
                        LinearLayout.LayoutParams lineParams=new LinearLayout.LayoutParams(-1,-2);
                        lineParams.topMargin=dp(8);
                        body.addView(line,lineParams);
                    }
                }
                TextView deviceHeading=text("ПОЛНЫЙ СПИСОК",11,accent,true);
                LinearLayout.LayoutParams deviceHeadingParams=new LinearLayout.LayoutParams(-1,-2);
                deviceHeadingParams.topMargin=dp(20);
                body.addView(deviceHeading,deviceHeadingParams);
                body.addView(text(details.length()==0?"Устройств пока нет.":details.toString(),12,muted,false));
                if(rows.length()==0) {
                    body.addView(text("Проверка: открой приложение хотя бы на одном телефоне. После запуска оно автоматически отправит сведения на сервер.",13,muted,false));
                }
            }
            @Override public void onError(String error) {
                if(!authorized) return;
                body.removeView(loading);
                body.addView(text("Не удалось получить данные: "+error,13,Color.rgb(255,130,130),false));
            }
        });
    }

    private void showDeviceActions(JSONObject device) {
        String id=device.optString("device_id");
        String name=device.optString("device_name","Устройство");
        boolean banned=device.optBoolean("is_banned",false);
        String chatRole=device.optString("chat_role",device.optBoolean("is_chat_admin",false)?"admin":"none");
        String profile=device.optString("profile_name","").trim();
        String roleLabel="none".equals(chatRole)?"Участник":
                "vip".equals(chatRole)?"VIP":
                "moderator".equals(chatRole)?"Модератор":
                "admin".equals(chatRole)?"Администратор":"Участник";
        String details=name+"\nУченик: "+(profile.isEmpty()?"имя не указано":profile)
                +"\nРоль в чате: "+roleLabel
                +"\nПроизводитель: "+device.optString("manufacturer","—")
                +"\nМодель: "+device.optString("model","—")
                +"\nВерсия: "+device.optString("app_version","—")
                +"\nПервый запуск: "+device.optString("first_seen","—")
                +"\nПоследняя активность: "+device.optString("last_seen","—")
                +"\nСтатус устройства: "+(banned?"Заблокировано":"Доступ разрешён")
                +(device.optString("ban_reason","").isEmpty()?"":"\nПричина: "+device.optString("ban_reason"));
        LinearLayout panel=col();
        TextView info=text(details,13,white,false);
        info.setLineSpacing(dp(3),1f);
        panel.addView(info);
        EditText reason=null;
        if(!banned){
            reason=new EditText(this);
            reason.setSingleLine(false);
            reason.setMinLines(2);
            reason.setHint("Причина блокировки");
            reason.setTextColor(white);
            reason.setHintTextColor(muted);
            LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,dp(72));
            rp.topMargin=dp(12);
            panel.addView(reason,rp);
        }
        TextView roleAction=text("Управление ролью чата  ›",14,Color.rgb(232,180,93),true);
        roleAction.setGravity(Gravity.CENTER);
        roleAction.setPadding(dp(10),dp(13),dp(10),dp(13));
        roleAction.setBackground(shape(Color.rgb(38,39,43)));
        LinearLayout.LayoutParams roleParams=new LinearLayout.LayoutParams(-1,-2);
        roleParams.topMargin=dp(14);
        panel.addView(roleAction,roleParams);

        final EditText banReason=reason;
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(name).setView(panel)
                .setPositiveButton(banned?"Разбанить":"Заблокировать навсегда",(d,w)->{
                    if(banned) changeBan(id,false,"");
                    else changeBan(id,true,banReason==null?"":banReason.getText().toString().trim(),null);
                })
                .setNegativeButton("Закрыть",null)
                .setNeutralButton(banned?"":"На 24 часа",(d,w)->{
                    if(!banned) changeBan(id,true,banReason==null?"":banReason.getText().toString().trim(),
                            java.time.Instant.now().plus(24,java.time.temporal.ChronoUnit.HOURS).toString());
                }).create();
        roleAction.setOnClickListener(v->{
            dialog.dismiss();
            showChatRolePicker(id,chatRole);
        });
        dialog.show();
        if(banned) dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setVisibility(View.GONE);
    }

    private void showChatRolePicker(String deviceId,String currentRole) {
        String[] labels={"Без роли","⭐ VIP","🛡 Модератор","👑 Администратор"};
        String[] roles={"none","vip","moderator","admin"};
        int selected=0;
        for(int i=0;i<roles.length;i++) if(roles[i].equals(currentRole)) selected=i;
        new AlertDialog.Builder(this)
                .setTitle("Назначить роль")
                .setSingleChoiceItems(labels,selected,(dialog,which)->{
                    dialog.dismiss();
                    setChatRole(deviceId,roles[which]);
                })
                .setNegativeButton("Отмена",null)
                .show();
    }

    private void setChatRole(String deviceId,String role) {
        SupabaseClient.setChatRole(adminPin,deviceId,role,new SupabaseClient.Callback<JSONObject>() {
            @Override public void onSuccess(JSONObject result) {
                String label="none".equals(role)?"Роль снята":
                        "vip".equals(role)?"Выдан VIP":
                        "moderator".equals(role)?"Назначен модератор":
                        "Назначен администратор";
                toast(label);
                showDevices();
            }
            @Override public void onError(String error) { toast("Не удалось изменить роль: "+error); }
        });
    }

    private void setChatAdmin(String deviceId, boolean isAdmin) {
        SupabaseClient.setChatAdmin(adminPin,deviceId,isAdmin,new SupabaseClient.Callback<JSONObject>() {
            @Override public void onSuccess(JSONObject result) {
                toast(isAdmin?"Пользователь назначен администратором чата":"Значок администратора снят");
                showDevices();
            }
            @Override public void onError(String error) { toast("Не удалось изменить роль: "+error); }
        });
    }

    private void changeBan(String id, boolean banned, String reason) {
        changeBan(id, banned, reason, null);
    }

    private void changeBan(String id, boolean banned, String reason, String bannedUntil) {
        SupabaseClient.setDeviceBan(adminPin,id,banned,reason,bannedUntil,new SupabaseClient.Callback<JSONObject>() {
            @Override public void onSuccess(JSONObject result) {
                toast(banned?"Устройство заблокировано":"Устройство разблокировано");
                showDevices();
            }
            @Override public void onError(String error) { toast("Ошибка: "+error); }
        });
    }

    private void showDiagnostics() {
        SharedPreferences identity = getSharedPreferences("device_identity", MODE_PRIVATE);
        String deviceId = identity.getString("device_id", "не зарегистрирован");
        String manufacturer = android.os.Build.MANUFACTURER == null ? "—" : android.os.Build.MANUFACTURER;
        String model = android.os.Build.MODEL == null ? "—" : android.os.Build.MODEL;
        String appVersion = "—";
        try { appVersion = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; }
        catch (Exception ignored) {}
        String message = "Версия приложения: " + appVersion
                + "\nAndroid: " + android.os.Build.VERSION.RELEASE
                + "\nПроизводитель: " + manufacturer
                + "\nМодель: " + model
                + "\nID установки: " + deviceId
                + "\nPIN-сессия: активна до закрытия приложения или выхода";
        new AlertDialog.Builder(this).setTitle("Диагностика")
                .setMessage(message)
                .setPositiveButton("Скопировать", (d,w) -> {
                    android.content.ClipboardManager clipboard = (android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Диагностика 8Б", message));
                    toast("Данные скопированы");
                })
                .setNegativeButton("Закрыть", null).show();
    }

    private void exportDevices() {
        if (!authorized) return;
        SupabaseClient.fetchAdminDevices(adminPin, new SupabaseClient.Callback<JSONArray>() {
            @Override public void onSuccess(JSONArray rows) {
                StringBuilder out = new StringBuilder("Устройства приложения Расписание 8Б\n\n");
                for (int i = 0; i < rows.length(); i++) {
                    JSONObject d = rows.optJSONObject(i);
                    if (d == null) continue;
                    out.append(d.optString("device_name", "Android"))
                       .append(" · ученик: ").append(d.optString("profile_name", "имя не указано"))
                       .append(" · ").append(d.optString("model", "—"))
                       .append(" · ").append(d.optString("app_version", "—"))
                       .append(" · ").append(d.optBoolean("is_banned") ? "Заблокировано" : "Активно")
                       .append("\n");
                }
                shareText("Экспорт устройств — Расписание 8Б", out.toString());
            }
            @Override public void onError(String error) { toast("Ошибка экспорта: " + error); }
        });
    }

    private void exportAudit() {
        if (!authorized) return;
        SupabaseClient.fetchAdminAudit(adminPin, new SupabaseClient.Callback<JSONArray>() {
            @Override public void onSuccess(JSONArray rows) {
                StringBuilder out = new StringBuilder("Журнал администрирования — Расписание 8Б\n\n");
                for (int i = 0; i < rows.length(); i++) {
                    JSONObject r = rows.optJSONObject(i);
                    if (r == null) continue;
                    out.append(r.optString("created_at", ""))
                       .append(" · ").append(r.optString("action", ""))
                       .append(" · ").append(r.optString("details", ""))
                       .append("\n");
                }
                shareText("Экспорт журнала — Расписание 8Б", out.toString());
            }
            @Override public void onError(String error) { toast("Ошибка экспорта: " + error); }
        });
    }

    private void shareText(String title, String value) {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, title);
        send.putExtra(Intent.EXTRA_TEXT, value);
        startActivity(Intent.createChooser(send, title));
    }

    private void showStats() {
        SupabaseClient.fetchDeviceAnalytics(adminPin,new SupabaseClient.Callback<JSONObject>() {
            @Override public void onSuccess(JSONObject s) {
                StringBuilder message=new StringBuilder();
                message.append("Всего устройств: ").append(s.optInt("total"))
                    .append("\\nАктивны за 24 часа: ").append(s.optInt("active_24h"))
                    .append("\\nАктивны за 7 дней: ").append(s.optInt("active_7d"))
                    .append("\\niPhone / PWA: ").append(s.optInt("ios"))
                    .append("\\nAndroid: ").append(s.optInt("android"))
                    .append("\\nНеактивны 30+ дней: ").append(s.optInt("inactive_30d"))
                    .append("\\n\\nМодели устройств:\\n");
                JSONArray models=s.optJSONArray("models");
                if(models!=null)for(int i=0;i<models.length();i++){JSONObject m=models.optJSONObject(i);if(m!=null)message.append("• ").append(m.optString("model")).append(": ").append(m.optInt("devices")).append("\\n");}
                new AlertDialog.Builder(AdminActivity.this).setTitle("Аналитика устройств").setMessage(message.toString())
                    .setPositiveButton("Обновить",(d,w)->showStats()).setNegativeButton("Закрыть",null).show();
            }
            @Override public void onError(String error) { toast("Ошибка статистики: "+error); }
        });
    }
    private void showAudit() {
        SupabaseClient.fetchAdminAudit(adminPin,new SupabaseClient.Callback<JSONArray>() {
            @Override public void onSuccess(JSONArray rows) {
                StringBuilder out=new StringBuilder();
                for(int i=0;i<rows.length();i++) {
                    JSONObject r=rows.optJSONObject(i); if(r==null) continue;
                    out.append(r.optString("created_at")).append("\n")
                       .append(r.optString("action")).append(" · ")
                       .append(r.optString("device_id")).append("\n")
                       .append(r.optString("details","")).append("\n\n");
                }
                new AlertDialog.Builder(AdminActivity.this).setTitle("Журнал действий")
                        .setMessage(out.length()==0?"Записей пока нет":out.toString())
                        .setPositiveButton("Закрыть",null).show();
            }
            @Override public void onError(String error) { toast("Ошибка журнала: "+error); }
        });
    }

    private void loadSchedule(){
        if(!authorized)return;
        SupabaseClient.fetchAdminSchedule(adminPin,new SupabaseClient.Callback<JSONArray>(){
            @Override public void onSuccess(JSONArray rows){
                for(int i=0;i<rows.length();i++)try{
                    JSONObject r=rows.getJSONObject(i);int day=r.getInt("weekday")-1;int n=r.getInt("lesson_number")-1;
                    if(day>=0&&day<5&&n>=0&&n<ScheduleData.DAYS[day].length){ScheduleData.DAYS[day][n]=r.getString("subject");ScheduleData.START_BY_DAY[day][n]=r.optString("starts_at","08:00:00").substring(0,5);ScheduleData.END_BY_DAY[day][n]=r.optString("ends_at","08:40:00").substring(0,5);}
                }catch(Exception ignored){}
                showEditor(rows);toast("Расписание синхронизировано");
            }
            @Override public void onError(String error){toast("Ошибка загрузки: "+error);}
        });
    }
    private void showEditor(JSONArray rows){
        if(!authorized)return;body.removeAllViews();
        body.addView(text("ОБЩЕЕ РАСПИСАНИЕ",11,accent,true));
        addAction("← В меню администратора","Устройства, статистика и другие функции",this::showDashboard);
        ScrollView scroll=new ScrollView(this);LinearLayout list=col();scroll.addView(list);
        for(int day=1;day<=5;day++){
            final int dayNo=day;
            TextView heading=text(dayName(day),17,white,true);LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2);hp.topMargin=dp(17);list.addView(heading,hp);
            for(int j=1;j<=10;j++){
                JSONObject found=null;
                for(int k=0;k<rows.length();k++){JSONObject x=rows.optJSONObject(k);if(x!=null&&x.optInt("weekday")==day&&x.optInt("lesson_number")==j){found=x;break;}}
                if(found==null)continue;
                final JSONObject lesson=found;final int num=j;
                LinearLayout item=col();item.setPadding(dp(13),dp(11),dp(13),dp(11));item.setBackground(shape(Color.rgb(27,35,49)));
                String displaySubject=found.optString("replacement_subject","").isEmpty()?found.optString("subject"):found.optString("replacement_subject");
                item.addView(text(j+". "+(found.optBoolean("is_cancelled")?"ОТМЕНЁН · ":"")+displaySubject,14,found.optBoolean("is_cancelled")?muted:white,true));
                TextView time=text(found.optString("starts_at")+" — "+found.optString("ends_at"),11,muted,false);LinearLayout.LayoutParams tm=new LinearLayout.LayoutParams(-1,-2);tm.topMargin=dp(4);item.addView(time,tm);
                item.setOnClickListener(v->editLesson(dayNo,num,lesson));
                LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,-2);ip.topMargin=dp(7);list.addView(item,ip);
            }
        }
        body.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
    }
    private void editLesson(int day,int number,JSONObject lesson){
        LinearLayout form=col();form.setPadding(dp(8),0,dp(8),0);
        EditText subject=new EditText(this);subject.setSingleLine(true);subject.setHint("Предмет");subject.setText(lesson.optString("subject"));
        EditText start=new EditText(this);start.setSingleLine(true);start.setHint("Начало, ЧЧ:ММ");start.setText(lesson.optString("starts_at").substring(0,5));
        EditText end=new EditText(this);end.setSingleLine(true);end.setHint("Конец, ЧЧ:ММ");end.setText(lesson.optString("ends_at").substring(0,5));
        android.widget.CheckBox cancelled=new android.widget.CheckBox(this);cancelled.setText("Отменить урок");cancelled.setTextColor(white);cancelled.setChecked(lesson.optBoolean("is_cancelled",false));
        EditText replacement=new EditText(this);replacement.setSingleLine(true);replacement.setHint("Новый предмет (необязательно)");replacement.setText(lesson.optString("replacement_subject",""));
        EditText note=new EditText(this);note.setSingleLine(true);note.setHint("Примечание (необязательно)");note.setText(lesson.optString("schedule_note",""));
        form.addView(subject);form.addView(start);form.addView(end);form.addView(cancelled);form.addView(replacement);form.addView(note);
        new AlertDialog.Builder(this).setTitle(dayName(day)+" · урок "+number).setView(form)
            .setPositiveButton("Сохранить",(d,w)->{
                String s=subject.getText().toString().trim(),a=start.getText().toString().trim(),b=end.getText().toString().trim();
                if(s.isEmpty()||!a.matches("\\d{2}:\\d{2}")||!b.matches("\\d{2}:\\d{2}")){toast("Проверь предмет и время");return;}
                SupabaseClient.updateAdminLesson(adminPin,day,number,s,a,b,new SupabaseClient.Callback<JSONObject>(){
                    @Override public void onSuccess(JSONObject result){
                        SupabaseClient.updateLessonStatus(adminPin,lesson.optString("id"),cancelled.isChecked(),replacement.getText().toString().trim(),note.getText().toString().trim(),new SupabaseClient.Callback<JSONObject>(){
                            @Override public void onSuccess(JSONObject status){toast("Расписание обновлено");loadSchedule();}
                            @Override public void onError(String error){toast("Не удалось сохранить статус: "+error);}
                        });
                    }
                    @Override public void onError(String error){toast("Не удалось сохранить: "+error);}
                });
            }).setNegativeButton("Отмена",null).show();
    }
    private void showHistory(){
        if(!authorized)return;
        SupabaseClient.fetchAdminHistory(adminPin,new SupabaseClient.Callback<JSONArray>(){
            @Override public void onSuccess(JSONArray rows){
                StringBuilder out=new StringBuilder();
                for(int i=0;i<rows.length();i++){JSONObject r=rows.optJSONObject(i);if(r==null)continue;
                    out.append(r.optString("changed_at")).append("\n").append(dayName(r.optInt("weekday"))).append(", урок ").append(r.optInt("lesson_number"))
                        .append(" · ").append(r.optString("old_subject","—")).append(" → ").append(r.optString("new_subject","—")).append("\n\n");
                }
                new AlertDialog.Builder(AdminActivity.this).setTitle("История изменений").setMessage(out.length()==0?"Изменений пока нет":out.toString()).setPositiveButton("Закрыть",null).show();
            }
            @Override public void onError(String error){toast("Ошибка истории: "+error);}
        });
    }
    private String dayName(int day){switch(day){case 1:return "Понедельник";case 2:return "Вторник";case 3:return "Среда";case 4:return "Четверг";case 5:return "Пятница";default:return "День";}}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
}
