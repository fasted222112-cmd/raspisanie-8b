package ru.lesson8b.schedule;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.widget.RemoteViews;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Locale;

/**
 * Виджет «Расписание 8Б» — уменьшенная версия главного экрана приложения:
 * та же стеклянная карточка урока, тот же акцент (accent_index), то же кольцо
 * оставшегося времени и тот же таймлайн дня. Время считается по UTC+5.
 */
public class ScheduleWidgetProvider extends AppWidgetProvider {
    private static final String ACTION_TICK = "ru.lesson8b.schedule.ACTION_TICK";
    private static final int DEFAULT_ACCENT = 9;
    private static final int MAX_ROWS = 7;

    private static final int[] ACCENT_COLORS = {
        R.color.accent_0, R.color.accent_1, R.color.accent_2, R.color.accent_3, R.color.accent_4,
        R.color.accent_5, R.color.accent_6, R.color.accent_7, R.color.accent_8, R.color.accent_9
    };
    private static final int[] BACKGROUNDS = {
        R.drawable.widget_background_0, R.drawable.widget_background_1, R.drawable.widget_background_2,
        R.drawable.widget_background_3, R.drawable.widget_background_4, R.drawable.widget_background_5,
        R.drawable.widget_background_6, R.drawable.widget_background_7, R.drawable.widget_background_8,
        R.drawable.widget_background_9
    };
    private static final int[] CHIPS = {
        R.drawable.widget_chip_0, R.drawable.widget_chip_1, R.drawable.widget_chip_2,
        R.drawable.widget_chip_3, R.drawable.widget_chip_4, R.drawable.widget_chip_5,
        R.drawable.widget_chip_6, R.drawable.widget_chip_7, R.drawable.widget_chip_8,
        R.drawable.widget_chip_9
    };
    private static final int[] PILLS = {
        R.drawable.widget_pill_0, R.drawable.widget_pill_1, R.drawable.widget_pill_2,
        R.drawable.widget_pill_3, R.drawable.widget_pill_4, R.drawable.widget_pill_5,
        R.drawable.widget_pill_6, R.drawable.widget_pill_7, R.drawable.widget_pill_8,
        R.drawable.widget_pill_9
    };
    private static final int[] DOTS_NOW = {
        R.drawable.widget_dot_now_0, R.drawable.widget_dot_now_1, R.drawable.widget_dot_now_2,
        R.drawable.widget_dot_now_3, R.drawable.widget_dot_now_4, R.drawable.widget_dot_now_5,
        R.drawable.widget_dot_now_6, R.drawable.widget_dot_now_7, R.drawable.widget_dot_now_8,
        R.drawable.widget_dot_now_9
    };
    private static final int[] ROW = {
        R.id.wrow_0, R.id.wrow_1, R.id.wrow_2, R.id.wrow_3, R.id.wrow_4, R.id.wrow_5, R.id.wrow_6
    };
    private static final int[] ROW_START = {
        R.id.wstart_0, R.id.wstart_1, R.id.wstart_2, R.id.wstart_3, R.id.wstart_4, R.id.wstart_5, R.id.wstart_6
    };
    private static final int[] ROW_END = {
        R.id.wend_0, R.id.wend_1, R.id.wend_2, R.id.wend_3, R.id.wend_4, R.id.wend_5, R.id.wend_6
    };
    private static final int[] ROW_TOP = {
        R.id.wtop_0, R.id.wtop_1, R.id.wtop_2, R.id.wtop_3, R.id.wtop_4, R.id.wtop_5, R.id.wtop_6
    };
    private static final int[] ROW_BOT = {
        R.id.wbot_0, R.id.wbot_1, R.id.wbot_2, R.id.wbot_3, R.id.wbot_4, R.id.wbot_5, R.id.wbot_6
    };
    private static final int[] ROW_DOT = {
        R.id.wdot_0, R.id.wdot_1, R.id.wdot_2, R.id.wdot_3, R.id.wdot_4, R.id.wdot_5, R.id.wdot_6
    };
    private static final int[] ROW_PILL = {
        R.id.wpill_0, R.id.wpill_1, R.id.wpill_2, R.id.wpill_3, R.id.wpill_4, R.id.wpill_5, R.id.wpill_6
    };
    private static final int[] ROW_SUBJECT = {
        R.id.wsubj_0, R.id.wsubj_1, R.id.wsubj_2, R.id.wsubj_3, R.id.wsubj_4, R.id.wsubj_5, R.id.wsubj_6
    };
    private static final int[] ROW_NUM = {
        R.id.wnum_0, R.id.wnum_1, R.id.wnum_2, R.id.wnum_3, R.id.wnum_4, R.id.wnum_5, R.id.wnum_6
    };

    // ───────── жизненный цикл ─────────

    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) updateOne(context, manager, id);
        schedule(context);
    }

    @Override public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager,
                                                     int appWidgetId, Bundle options) {
        updateOne(context, manager, appWidgetId);
        super.onAppWidgetOptionsChanged(context, manager, appWidgetId, options);
    }

    @Override public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent.getAction();
        if (ACTION_TICK.equals(action)
                || Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_DATE_CHANGED.equals(action)) {
            AppWidgetManager manager = AppWidgetManager.getInstance(context);
            int[] ids = manager.getAppWidgetIds(new ComponentName(context, ScheduleWidgetProvider.class));
            for (int id : ids) updateOne(context, manager, id);
            // Будильник не переживает перезагрузку — ставим заново.
            if (ids.length > 0) schedule(context);
        }
    }

    public static void refreshAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, ScheduleWidgetProvider.class));
        for (int id : ids) updateOne(context, manager, id);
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

    private static int currentAccentIndex(Context context) {
        int index = context.getSharedPreferences("appearance", Context.MODE_PRIVATE)
                .getInt("accent_index", DEFAULT_ACCENT);
        return index < 0 || index >= ACCENT_COLORS.length ? DEFAULT_ACCENT : index;
    }

    // ───────── рисование ─────────

    private static int alpha(int color, int a) {
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color));
    }

    private static int px(Context context, float dp) {
        return (int) (dp * context.getResources().getDisplayMetrics().density + .5f);
    }

    /** Кольцо оставшегося времени — как RingView в приложении (трек alpha 26, дуга акцентом). */
    private static Bitmap ringBitmap(Context context, float progress, int accent, int white) {
        int size = px(context, 64);
        float stroke = px(context, 5);
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        track.setStyle(Paint.Style.STROKE);
        track.setStrokeWidth(stroke);
        track.setColor(alpha(white, 26));
        Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
        arc.setStyle(Paint.Style.STROKE);
        arc.setStrokeWidth(stroke);
        arc.setStrokeCap(Paint.Cap.ROUND);
        arc.setColor(accent);
        float h = stroke / 2f;
        RectF box = new RectF(h, h, size - h, size - h);
        canvas.drawArc(box, 0, 360, false, track);
        if (progress > 0f) canvas.drawArc(box, -90, 360f * progress, false, arc);
        return bmp;
    }

    private static String plural(int n, String one, String few, String many) {
        int a = n % 100, b = n % 10;
        if (a >= 11 && a <= 14) return many;
        if (b == 1) return one;
        if (b >= 2 && b <= 4) return few;
        return many;
    }

    // ───────── сборка виджета ─────────

    private static void updateOne(Context context, AppWidgetManager manager, int id) {
        Bundle options = manager.getAppWidgetOptions(id);
        boolean landscape = context.getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        int width = options.getInt(landscape ? AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH
                : AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250);
        int height = options.getInt(landscape ? AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT
                : AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 125);
        if (width <= 0) width = 250;
        if (height <= 0) height = 125;

        final boolean large = height >= 185 && width >= 200;
        final boolean compact = !large && (width < 200 || height < 100);
        int layout = large ? R.layout.widget_schedule_large
                : compact ? R.layout.widget_schedule_compact : R.layout.widget_schedule;
        RemoteViews views = new RemoteViews(context.getPackageName(), layout);

        int accentIndex = currentAccentIndex(context);
        int accent = context.getColor(ACCENT_COLORS[accentIndex]);
        int white = context.getColor(R.color.app_white);

        views.setInt(R.id.widget_root, "setBackgroundResource", BACKGROUNDS[accentIndex]);
        views.setTextColor(R.id.widget_label, accent);
        views.setTextColor(R.id.widget_remaining, accent);
        views.setInt(R.id.widget_remaining, "setBackgroundResource", CHIPS[accentIndex]);

        // ── что показывать (логика и часовой пояс не менялись: UTC+5) ──
        ZoneId schoolZone = ZoneOffset.ofHours(5);
        DayOfWeek day = LocalDate.now(schoolZone).getDayOfWeek();
        LocalTime now = LocalTime.now(schoolZone);
        String[] subjects = ScheduleData.subjects(day);
        int n = subjects.length;
        int current = -1;
        int next = -1;
        for (int i = 0; i < n; i++) {
            LocalTime start = LocalTime.parse(ScheduleData.start(day, i));
            LocalTime end = LocalTime.parse(ScheduleData.end(day, i));
            if (!now.isBefore(start) && now.isBefore(end)) current = i;
            else if (next < 0 && now.isBefore(start)) next = i;
        }

        String label, subject, status, remaining;
        float progress = 0f;
        long minutesLeft = 0;
        if (current >= 0) {
            int after = n - current - 1;
            label = compact ? "СЕЙЧАС · " + (current + 1) + "-Й УРОК" : "СЕЙЧАС";
            subject = subjects[current];
            status = (current + 1) + "-й урок · " + (after > 0
                    ? "ещё " + after + " " + plural(after, "урок", "урока", "уроков")
                    : "последний на сегодня");
            remaining = ScheduleData.remaining(day, now);
            LocalTime s = LocalTime.parse(ScheduleData.start(day, current));
            LocalTime e = LocalTime.parse(ScheduleData.end(day, current));
            long total = Duration.between(s, e).getSeconds();
            long left = Duration.between(now, e).getSeconds();
            if (total > 0) {
                progress = Math.max(0f, Math.min(1f, 1f - (float) left / total));
                minutesLeft = (Math.max(left, 0) + 59) / 60;
            }
        } else if (next >= 0) {
            label = compact ? "ДАЛЬШЕ · " + (next + 1) + "-Й УРОК" : "ДАЛЬШЕ";
            subject = subjects[next];
            status = ScheduleData.statusNow(day, now);
            remaining = ScheduleData.remaining(day, now);
        } else {
            label = ScheduleData.dayName(day).toUpperCase(Locale.ROOT) + "  ·  СЕГОДНЯ";
            subject = ScheduleData.currentSubject(day, now);
            status = ScheduleData.statusNow(day, now);
            remaining = ScheduleData.remaining(day, now);
        }

        views.setTextViewText(R.id.widget_label, label);
        views.setTextViewText(R.id.widget_subject, subject);
        views.setTextViewText(R.id.widget_remaining, remaining);

        if (!compact) {
            views.setTextViewText(R.id.widget_status, status);
            if (current >= 0) {
                views.setViewVisibility(R.id.widget_ring_box, View.VISIBLE);
                views.setImageViewBitmap(R.id.widget_ring, ringBitmap(context, progress, accent, white));
                views.setTextViewText(R.id.widget_ring_min, String.valueOf(minutesLeft));
            } else {
                views.setViewVisibility(R.id.widget_ring_box, View.GONE);
            }
        }

        if (large) bindTimeline(context, views, day, subjects, current, next, accentIndex, height);

        Intent open = new Intent(context, MainActivity.class);
        PendingIntent pending = PendingIntent.getActivity(context, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_root, pending);
        manager.updateAppWidget(id, views);
    }

    /** Таймлайн дня: точки на линии, текущий урок — стеклянная «пилюля» (как в приложении). */
    private static void bindTimeline(Context context, RemoteViews views, DayOfWeek day,
                                     String[] subjects, int current, int next,
                                     int accentIndex, int heightDp) {
        int n = subjects.length;
        int first = current >= 0 ? current : next;
        boolean hasRows = first >= 0 && first < n;

        views.setViewVisibility(R.id.widget_section, hasRows ? View.VISIBLE : View.GONE);
        views.setViewVisibility(R.id.widget_rows, hasRows ? View.VISIBLE : View.GONE);
        views.setViewVisibility(R.id.widget_empty, hasRows ? View.GONE : View.VISIBLE);
        if (!hasRows) {
            views.setTextViewText(R.id.widget_empty,
                    n == 0 ? "Выходной. Время перезагрузиться." : "Уроки закончились. До завтра!");
            return;
        }

        // Сколько строк помещается: высота − отступы − карточка урока − заголовок секции.
        int slots = (heightDp - 32 - 100 - 28) / 31;
        slots = Math.max(2, Math.min(MAX_ROWS, slots));
        int left = n - first;
        int shown = Math.min(slots, left);
        views.setTextViewText(R.id.widget_left, "осталось " + left);

        int white = context.getColor(R.color.app_white);
        int soft = context.getColor(R.color.app_white_soft);
        for (int s = 0; s < MAX_ROWS; s++) {
            if (s >= shown) {
                views.setViewVisibility(ROW[s], View.GONE);
                continue;
            }
            int i = first + s;
            boolean cur = i == current;
            views.setViewVisibility(ROW[s], View.VISIBLE);
            views.setTextViewText(ROW_START[s], ScheduleData.start(day, i));
            views.setTextViewText(ROW_END[s], ScheduleData.end(day, i));
            views.setTextColor(ROW_START[s], cur ? white : soft);
            views.setTextViewText(ROW_SUBJECT[s], subjects[i]);
            views.setTextViewTextSize(ROW_SUBJECT[s], android.util.TypedValue.COMPLEX_UNIT_SP, cur ? 16 : 14);
            views.setViewVisibility(ROW_NUM[s], cur ? View.VISIBLE : View.GONE);
            views.setTextViewText(ROW_NUM[s], "Урок " + (i + 1));
            views.setImageViewResource(ROW_DOT[s], cur ? DOTS_NOW[accentIndex] : R.drawable.widget_dot_next);
            views.setViewVisibility(ROW_TOP[s], s == 0 ? View.INVISIBLE : View.VISIBLE);
            views.setViewVisibility(ROW_BOT[s], s == shown - 1 ? View.INVISIBLE : View.VISIBLE);
            if (cur) {
                views.setInt(ROW_PILL[s], "setBackgroundResource", PILLS[accentIndex]);
                views.setViewPadding(ROW_PILL[s], px(context, 12), px(context, 8), px(context, 12), px(context, 8));
            } else {
                views.setInt(ROW_PILL[s], "setBackgroundResource", 0);
                views.setViewPadding(ROW_PILL[s], px(context, 2), 0, px(context, 2), 0);
            }
        }
    }
}