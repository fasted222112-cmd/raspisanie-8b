package ru.lesson8b.schedule;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.time.DayOfWeek;
import java.util.Locale;

public class AdminActivity extends Activity {
    private final int bg=Color.rgb(10,14,21), white=Color.rgb(241,245,252), muted=Color.rgb(164,176,194), accent=Color.rgb(174,198,229);
    private LinearLayout root, body;
    private SharedPreferences prefs;
    private String token="", userId="";
    private boolean authorized=false;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs=getSharedPreferences("cloud_admin",MODE_PRIVATE);
        token=prefs.getString("access_token","");
        userId=prefs.getString("user_id","");
        shell();
        askPin();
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
        body=col();LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,0,1);p.topMargin=dp(18);root.addView(body,p);
    }
    private void askPin(){
        EditText pin=new EditText(this);pin.setSingleLine(true);pin.setInputType(2);pin.setHint("PIN-код");
        new AlertDialog.Builder(this).setTitle("Вход в админ-панель").setMessage("Введи один из двух действующих PIN-кодов.")
            .setView(pin).setCancelable(false).setPositiveButton("Продолжить",(d,w)->{
                String value=pin.getText().toString();
                if(value.equals("0806")||value.equals("0204")) { if(!token.isEmpty()&&!userId.isEmpty()) verifyAdmin(); else askCredentials(); }
                else {toast("Неверный PIN");finish();}
            }).setNegativeButton("Отмена",(d,w)->finish()).show();
    }
    private void askCredentials(){
        LinearLayout form=col();form.setPadding(dp(8),dp(4),dp(8),0);
        EditText email=new EditText(this);email.setSingleLine(true);email.setHint("Email администратора");email.setInputType(33);
        EditText password=new EditText(this);password.setSingleLine(true);password.setHint("Пароль Supabase");password.setInputType(129);
        form.addView(email);form.addView(password);
        new AlertDialog.Builder(this).setTitle("Подтверждение администратора").setMessage("PIN открывает интерфейс, а права подтверждаются сервером.")
            .setView(form).setCancelable(false).setPositiveButton("Войти",(d,w)->{
                if(email.getText().toString().trim().isEmpty()||password.getText().length()==0){toast("Заполни email и пароль");finish();return;}
                SupabaseClient.signIn(email.getText().toString().trim(),password.getText().toString(),new SupabaseClient.Callback<JSONObject>(){
                    @Override public void onSuccess(JSONObject data){
                        token=data.optString("access_token");JSONObject user=data.optJSONObject("user");userId=user==null?"":user.optString("id");
                        if(token.isEmpty()||userId.isEmpty()){toast("Не удалось получить сессию");finish();return;}
                        prefs.edit().putString("access_token",token).putString("user_id",userId).apply();verifyAdmin();
                    }
                    @Override public void onError(String error){toast("Ошибка входа: "+error);finish();}
                });
            }).setNegativeButton("Отмена",(d,w)->finish()).show();
    }
    private void verifyAdmin(){
        SupabaseClient.isAdmin(token,userId,new SupabaseClient.Callback<Boolean>(){
            @Override public void onSuccess(Boolean yes){
                if(!yes){prefs.edit().clear().apply();toast("У аккаунта нет прав администратора");finish();return;}
                authorized=true;showDashboard();
            }
            @Override public void onError(String error){toast("Не удалось проверить права: "+error);finish();}
        });
    }
    private void showDashboard(){
        if(!authorized)return;body.removeAllViews();
        TextView status=text("ДОСТУП ПОДТВЕРЖДЁН",11,accent,true);body.addView(status);
        addAction("Загрузить актуальное расписание","Обновить данные из облака",this::loadSchedule);
        addAction("История изменений","Последние 50 правок расписания",this::showHistory);
        addAction("Выйти из аккаунта","Завершить административную сессию",()->{
            prefs.edit().clear().apply();token="";userId="";authorized=false;finish();
        });
        loadSchedule();
    }
    private void addAction(String title,String sub,Runnable action){
        LinearLayout c=col();c.setPadding(dp(16),dp(15),dp(16),dp(15));c.setBackground(shape(Color.rgb(29,36,49)));
        c.addView(text(title,16,white,true));TextView s=text(sub,12,muted,false);LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2);sp.topMargin=dp(5);c.addView(s,sp);
        c.setOnClickListener(v->action.run());LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(10);body.addView(c,p);
    }
    private void loadSchedule(){
        if(!authorized)return;
        SupabaseClient.fetchSchedule(token,new SupabaseClient.Callback<JSONArray>(){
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
                item.addView(text(j+". "+found.optString("subject"),14,white,true));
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
        form.addView(subject);form.addView(start);form.addView(end);
        new AlertDialog.Builder(this).setTitle(dayName(day)+" · урок "+number).setView(form)
            .setPositiveButton("Сохранить",(d,w)->{
                String s=subject.getText().toString().trim(),a=start.getText().toString().trim(),b=end.getText().toString().trim();
                if(s.isEmpty()||!a.matches("\\d{2}:\\d{2}")||!b.matches("\\d{2}:\\d{2}")){toast("Проверь предмет и время");return;}
                SupabaseClient.updateLesson(token,day,number,s,a,b,new SupabaseClient.Callback<JSONObject>(){
                    @Override public void onSuccess(JSONObject result){toast("Изменение сохранено");loadSchedule();}
                    @Override public void onError(String error){toast("Не удалось сохранить: "+error);}
                });
            }).setNegativeButton("Отмена",null).show();
    }
    private void showHistory(){
        if(!authorized)return;
        SupabaseClient.fetchHistory(token,new SupabaseClient.Callback<JSONArray>(){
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
