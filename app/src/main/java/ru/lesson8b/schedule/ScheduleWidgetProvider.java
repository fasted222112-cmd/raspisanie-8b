package ru.lesson8b.schedule;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.widget.RemoteViews;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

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

    @Override public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager,
                                                     int appWidgetId, android.os.Bundle options) {
        updateOne(context, manager, appWidgetId);
        super.onAppWidgetOptionsChanged(context, manager, appWidgetId, options);
    }

    @Override public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (ACTION_TICK.equals(intent.getAction())) {
            AppWidgetManager manager = AppWidgetManager.getInstance(context);
            int[] ids = manager.getAppWidgetIds(new ComponentName(context, ScheduleWidgetProvider.class));
            for (int id : ids) updateOne(context, manager, id);
            if (ids.length > 0) schedule(context);
        }
    }

    public static void refreshAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, ScheduleWidgetProvider.class));
        for (int id : ids) updateOne(context, manager, id);
    }

    private static int currentAccentIndex(Context context) {
        int index = context.getSharedPreferences("appearance", Context.MODE_PRIVATE)
                .getInt("accent_index", 9);
        return index < 0 || index >= ACCENT_COLORS.length ? 9 : index;
    }

    @Override public void onEnabled(Context context) { schedule(context); }

    @Override public void onDisabled(Context context) {
        AlarmManager alarm = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarm != null) alarm.cancel(tickIntent(context));
    }

    private static PendingIntent tickIntent(Context context) {
        Intent intent = new Intent(context, ScheduleWidgetProvider.class).setAction(ACTION_TICK);
        return PendingIntent.getBroadcast(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void schedule(Context context) {
        AlarmManager alarm = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarm != null) {
            long first = SystemClock.elapsedRealtime() + 60_000L;
            alarm.setInexactRepeating(AlarmManager.ELAPSED_REALTIME, first,
                    60_000L, tickIntent(context));
        }
    }

    private static int[] backgrounds() {
        return new int[] {
            R.drawable.widget_background_0, R.drawable.widget_background_1,
            R.drawable.widget_background_2, R.drawable.widget_background_3,
            R.drawable.widget_background_4, R.drawable.widget_background_5,
            R.drawable.widget_background_6, R.drawable.widget_background_7,
            R.drawable.widget_background_8, R.drawable.widget_background_9
        };
    }

    private static void updateOne(Context context, AppWidgetManager manager, int id) {
        android.os.Bundle options = manager.getAppWidgetOptions(id);
        int width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250);
        int height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 125);
        boolean large = height >= 170 || (width >= 300 && height >= 125);
        boolean compact = !large && (width < 220 || height < 105);
        int layout = large ? R.layout.widget_schedule_large
                : compact ? R.layout.widget_schedule_compact : R.layout.widget_schedule;
        RemoteViews views = new RemoteViews(context.getPackageName(), layout);

        int accentIndex = currentAccentIndex(context);
        views.setInt(R.id.widget_root, "setBackgroundResource", backgrounds()[accentIndex]);
        views.setTextColor(R.id.widget_day, android.graphics.Color.WHITE);
        views.setTextColor(R.id.widget_status, 0xEEFFFFFF);
        views.setTextColor(R.id.widget_subject, android.graphics.Color.WHITE);
        views.setTextColor(R.id.widget_remaining, 0xEEFFFFFF);

        ZoneId schoolZone = ZoneOffset.ofHours(5);
        DayOfWeek day = LocalDate.now(schoolZone).getDayOfWeek();
        LocalTime now = LocalTime.now(schoolZone);
        String[] subjects = ScheduleData.subjects(day);
        int current = -1;
        int next = -1;
        for (int i = 0; i < subjects.length; i++) {
            LocalTime start = LocalTime.parse(ScheduleData.start(day, i));
            LocalTime end = LocalTime.parse(ScheduleData.end(day, i));
            if (!now.isBefore(start) && now.isBefore(end)) current = i;
            else if (next < 0 && now.isBefore(start)) next = i;
        }

        String status = ScheduleData.statusNow(day, now);
        String subject;
        String remaining;
        if (current >= 0) {
            subject = subjects[current];
            long minutes = (java.time.Duration.between(now,
                    LocalTime.parse(ScheduleData.end(day, current))).getSeconds() + 59) / 60;
            remaining = "До конца: " + Math.max(0, minutes) + " мин";
        } else if (next >= 0) {
            subject = subjects[next];
            remaining = "Начало в " + ScheduleData.start(day, next);
        } else if (subjects.length == 0) {
            subject = "Отдыхай!";
            remaining = "Хорошего отдыха";
        } else {
            subject = "Уроки закончились";
            remaining = "До завтра!";
        }

        views.setTextViewText(R.id.widget_day, ScheduleData.dayName(day).toUpperCase(java.util.Locale.forLanguageTag("ru-RU")) + "  ·  UTC+5");
        views.setTextViewText(R.id.widget_status, status.toUpperCase(java.util.Locale.getDefault()));
        views.setTextViewText(R.id.widget_subject, subject);
        views.setTextViewText(R.id.widget_remaining, remaining);

        if (large) {
            int firstUpcoming = current >= 0 ? current + 1 : next;
            StringBuilder upcoming = new StringBuilder();
            int shown = 0;
            if (firstUpcoming >= 0) {
                for (int i = firstUpcoming; i < subjects.length && shown < 3; i++) {
                    String line = (i + 1) + ". " + ScheduleData.start(day, i) + "  " + subjects[i];
                    if (upcoming.length() > 0) upcoming.append("\n");
                    upcoming.append(line);
                    shown++;
                }
            }
            if (upcoming.length() == 0) upcoming.append(subjects.length == 0 ? "Завтра занятий нет" : "На сегодня всё");
            views.setTextViewText(R.id.widget_upcoming, upcoming.toString());
        }

        Intent open = new Intent(context, MainActivity.class);
        PendingIntent pending = PendingIntent.getActivity(context, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_root, pending);
        manager.updateAppWidget(id, views);
    }
}
