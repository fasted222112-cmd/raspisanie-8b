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

    private static void updateOne(Context context,AppWidgetManager manager,int id) {
        RemoteViews v=new RemoteViews(context.getPackageName(),R.layout.widget_schedule);
        java.time.DayOfWeek day=LocalDate.now().getDayOfWeek();
        LocalTime now=LocalTime.now();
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
