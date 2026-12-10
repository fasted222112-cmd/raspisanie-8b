package ru.lesson8b.schedule;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.time.LocalDate;
import java.time.LocalTime;

public class MainActivity extends Activity {
    private final Handler handler = new Handler();
    private LinearLayout list;
    private TextView status, current, remaining;
    private final Runnable ticker = new Runnable() {
        @Override public void run() { render(); handler.postDelayed(this, 60000); }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(8, 15, 13));
        getWindow().setNavigationBarColor(Color.rgb(8, 15, 13));
        buildUi();
        render();
    }

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }
    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.rgb(8,15,13));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(28), dp(20), dp(28));
        scroll.addView(root);

        root.addView(text("РАСПИСАНИЕ 8Б", 25, Color.WHITE, true));
        TextView subtitle = text("ТВОЙ ШКОЛЬНЫЙ РИТМ", 11, Color.rgb(139,255,75), true);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-2,-2);
        sp.topMargin=dp(6); root.addView(subtitle,sp);

        LinearLayout hero = panel();
        status = text("", 12, Color.rgb(139,255,75), true);
        current = text("", 23, Color.WHITE, true);
        remaining = text("", 13, Color.LTGRAY, false);
        hero.addView(status); gap(hero,10); hero.addView(current); gap(hero,7); hero.addView(remaining);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1,-2);
        hp.topMargin=dp(24); root.addView(hero,hp);

        TextView dayTitle = text("УРОКИ СЕГОДНЯ", 13, Color.WHITE, true);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1,-2);
        tp.topMargin=dp(26); root.addView(dayTitle,tp);
        list = new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin=dp(12); root.addView(list,lp);
        setContentView(scroll);
    }

    private LinearLayout panel() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18),dp(18),dp(18),dp(18));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.rgb(20,34,27)); bg.setCornerRadius(dp(22));
        bg.setStroke(dp(1),Color.rgb(53,91,61)); box.setBackground(bg);
        return box;
    }

    private void gap(LinearLayout parent,int h) {
        View v=new View(this); parent.addView(v,new LinearLayout.LayoutParams(1,dp(h)));
    }

    private void render() {
        java.time.DayOfWeek day = LocalDate.now().getDayOfWeek();
        LocalTime now = LocalTime.now();
        status.setText(ScheduleData.statusNow(day,now).toUpperCase());
        current.setText(ScheduleData.currentSubject(day,now));
        remaining.setText(ScheduleData.remaining(day,now));
        list.removeAllViews();
        String[] subjects=ScheduleData.subjects(day);
        if(subjects.length==0) {
            list.addView(text("Выходные — можно выдохнуть.",16,Color.LTGRAY,false));
            return;
        }
        for(int i=0;i<subjects.length;i++) {
            LinearLayout row=panel();
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(text(String.format(java.util.Locale.US,"%02d",i+1),14,Color.rgb(139,255,75),true));
            LinearLayout info=new LinearLayout(this);
            info.setOrientation(LinearLayout.VERTICAL);
            info.setPadding(dp(14),0,0,0);
            info.addView(text(subjects[i],15,Color.WHITE,true));
            info.addView(text(ScheduleData.START[i]+" — "+ScheduleData.END[i],11,Color.LTGRAY,false));
            row.addView(info,new LinearLayout.LayoutParams(0,-2,1));
            LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);
            rp.bottomMargin=dp(9); list.addView(row,rp);
        }
    }

    @Override protected void onResume() { super.onResume(); handler.removeCallbacks(ticker); handler.post(ticker); }
    @Override protected void onPause() { handler.removeCallbacks(ticker); super.onPause(); }
}
