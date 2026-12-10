package ru.lesson8b.schedule;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import java.time.LocalDate;
import java.time.LocalTime;

public class ScheduleWidgetProvider extends AppWidgetProvider {
    private static final int[] ACCENT_COLORS = {
        android.graphics.Color.rgb(104,169,245), android.graphics.Color.rgb(167,139,250),
        android.graphics.Color.rgb(240,138,184), android.graphics.Color.rgb(242,140,117),
        android.graphics.Color.rgb(232,180,93), android.graphics.Color.rgb(98,205,176),
        android.graphics.Color.rgb(85,185,138), android.graphics.Color.rgb(85,199,217),
        android.graphics.Color.rgb(120,140,235), android.graphics.Color.rgb(174,198,229)
    };
    private static final String ACTION_TICK = "ru.lesson8b.schedule.ACTION_TICK";

    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) updateOne(context, manager, id);
        schedule(context);
    }

    @Override public void onReceive(Context context, Intent intent) {
        super.onReceive(context,intent);
        if (ACTION_TICK.equals(intent.getAction())) {
            AppWidgetManager manager=AppWidgetManager.getInstance(context);
            int[] ids=manager.getAppWidgetIds(new ComponentName(context,ScheduleWidgetProvider.class));
            for(int id:ids) updateOne(context,manager,id);
        }
    }

    public static void refreshAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, ScheduleWidgetProvider.class));
        for (int id : ids) updateOne(context, manager, id);
    }

    private static int currentAccent(Context context) {
        int index = context.getSharedPreferences("appearance", Context.MODE_PRIVATE)
                .getInt("accent_index", 9);
        if (index < 0 || index >= ACCENT_COLORS.length) index = 9;
        return ACCENT_COLORS[index];
    }

    @Override public void onEnabled(Context context) { schedule(context); }
    @Override public void onDisabled(Context context) {
        AlarmManager alarm=(AlarmManager)context.getSystemService(Context.ALARM_SERVICE);
        if(alarm!=null) alarm.cancel(tickIntent(context));
    }

    private static PendingIntent tickIntent(Context context) {
        Intent i=new Intent(context,ScheduleWidgetProvider.class).setAction(ACTION_TICK);
        return PendingIntent.getBroadcast(context,0,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }

    private static void schedule(Context context) {
        AlarmManager alarm=(AlarmManager)context.getSystemService(Context.ALARM_SERVICE);
        if(alarm!=null) alarm.setInexactRepeating(AlarmManager.RTC,
            System.currentTimeMillis()+60000,60000,tickIntent(context));
    }

    private static int blend(int color, float amount) {
        int r = (int)(android.graphics.Color.red(color) * amount + 241 * (1f - amount));
        int g = (int)(android.graphics.Color.green(color) * amount + 245 * (1f - amount));
        int b = (int)(android.graphics.Color.blue(color) * amount + 252 * (1f - amount));
        return android.graphics.Color.rgb(r,g,b);
    }

    private static void updateOne(Context context,AppWidgetManager manager,int id) {
        RemoteViews v=new RemoteViews(context.getPackageName(),R.layout.widget_schedule);
        java.time.DayOfWeek day=LocalDate.now().getDayOfWeek();
        LocalTime now=LocalTime.now();
        int accent = currentAccent(context);
        int accentIndex = context.getSharedPreferences("appearance", Context.MODE_PRIVATE).getInt("accent_index", 9);
        if (accentIndex < 0 || accentIndex > 9) accentIndex = 9;
        int[] backgrounds = {
            R.drawable.widget_background_0, R.drawable.widget_background_1,
            R.drawable.widget_background_2, R.drawable.widget_background_3,
            R.drawable.widget_background_4, R.drawable.widget_background_5,
            R.drawable.widget_background_6, R.drawable.widget_background_7,
            R.drawable.widget_background_8, R.drawable.widget_background_9
        };
        v.setInt(R.id.widget_root, "setBackgroundResource", backgrounds[accentIndex]);
        v.setTextColor(R.id.widget_day, android.graphics.Color.WHITE);
        v.setTextColor(R.id.widget_remaining, android.graphics.Color.WHITE);
        v.setTextColor(R.id.widget_status, 0xEEFFFFFF);
        v.setTextColor(R.id.widget_subject, android.graphics.Color.WHITE);
        v.setTextViewText(R.id.widget_day,ScheduleData.dayName(day).toUpperCase());
        v.setTextViewText(R.id.widget_status,ScheduleData.statusNow(day,now).toUpperCase());
        v.setTextViewText(R.id.widget_subject,ScheduleData.currentSubject(day,now));
        v.setTextViewText(R.id.widget_remaining,ScheduleData.remaining(day,now));
        Intent open=new Intent(context,MainActivity.class);
        PendingIntent pi=PendingIntent.getActivity(context,0,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        v.setOnClickPendingIntent(R.id.widget_root,pi);
        manager.updateAppWidget(id,v);
    }
}
