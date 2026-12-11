package ru.lesson8b.schedule;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Intent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.IntentFilter;
import android.app.DownloadManager;
import android.os.Environment;
import android.net.Uri;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Switch;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;

public class MainActivity extends Activity {
    private final Handler handler = new Handler();
    private long lastDevicePingElapsed = 0L;
    private BroadcastReceiver updateReceiver;
    private boolean notificationFetchInProgress;
    private long updateDownloadId = -1L;
    private FrameLayout root, navWrap;
    private LinearLayout content, nav;
    private View navIndicator, scrim;
    private final NavIcon[] navIcons = new NavIcon[5];
    private boolean profileReady;
    private boolean profileSetupShown;
    private boolean chatFetchInProgress;
    private long chatLastId = 0L;
    private LinearLayout chatMessages;
    private android.widget.ScrollView chatScroll;
    private EditText chatComposer;
    private static final int PICK_CHAT_AVATAR = 7402;
    private long replyToMessageId = 0L;
    private boolean avatarUploadBlocked = false;
    private String profileNameColor = "#AEC6E5";
    private String profileFrame = "none";
    private String profileStatus = "";
    private String chatAdminPin = "";
    private org.json.JSONArray achievementRows = new org.json.JSONArray();
    private final String[] profileColors = {"#59E6B2","#7B8CFF","#FF75B5","#FF8872","#FFC15E","#8EE0C1","#39C58A","#38C7C7","#6675ED","#AEC6E5"};
    private final Runnable chatTicker = new Runnable() {
        @Override public void run() {
            if (page == 2 && profileReady) fetchChatMessages(false);
            if (!isFinishing() && page == 2) handler.postDelayed(this, 4000L);
        }
    };
    private static final String UNKNOWN_AVATAR_BASE64 = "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";
    private int page = 0;
    private int navShown = -1, navItemW = 0, slideDir = 0, backdropAccent = 0;
    private boolean compact;
    private int selectedAccent;
    private SharedPreferences prefs;

    private final String[] accentNames = {
        "Лазурный", "Фиолетовый", "Розовый", "Коралловый", "Янтарный",
        "Мятный", "Изумрудный", "Бирюзовый", "Индиго", "Ледяной"
    };
    private final int[] accentColors = {
        Color.rgb(104, 169, 245), Color.rgb(167, 139, 250),
        Color.rgb(240, 138, 184), Color.rgb(242, 140, 117),
        Color.rgb(232, 180, 93), Color.rgb(98, 205, 176),
        Color.rgb(85, 185, 138), Color.rgb(85, 199, 217),
        Color.rgb(120, 140, 235), Color.rgb(174, 198, 229)
    };

    // ───────── палитра ─────────
    private final int bg = Color.rgb(10, 14, 21);
    private final int white = Color.rgb(241, 245, 252);
    private final int muted = Color.rgb(150, 162, 182);
    private final int surface = Color.rgb(24, 31, 44);
    private int accent;

    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            checkForBroadcastNotifications();
            if (android.os.SystemClock.elapsedRealtime() - lastDevicePingElapsed >= 60000L) {
                registerThisDevice();
            }
            if (page == 0 && content != null) showHome(false);
            handler.postDelayed(this, 30000);
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("appearance", MODE_PRIVATE);
        registerUpdateReceiver();
        compact = prefs.getBoolean("compact", false);
        selectedAccent = Math.max(0, Math.min(accentColors.length - 1,
                prefs.getInt("accent_index", 9)));
        accent = accentColors[selectedAccent];
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        getWindow().getDecorView().setSystemUiVisibility(0);
        profileReady = !getSharedPreferences("student_profile", MODE_PRIVATE)
                .getString("profile_name", "").trim().isEmpty();
        buildShell();
        registerThisDevice();
        // Показываем обязательную настройку профиля сразу, не ожидая ответа сети.
        // registerThisDevice() сохраняет device_id синхронно до отправки RPC.
        ensureStudentProfile();
    }

    // ═════════════════════════════════════════════════════════
    //  ДИЗАЙН-СИСТЕМА
    // ═════════════════════════════════════════════════════════

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }

    private int alpha(int c, int a) { return Color.argb(a, Color.red(c), Color.green(c), Color.blue(c)); }

    private int mix(int a, int b, float t) {
        return Color.rgb(
            (int)(Color.red(a) + (Color.red(b) - Color.red(a)) * t),
            (int)(Color.green(a) + (Color.green(b) - Color.green(a)) * t),
            (int)(Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t));
    }

    /** Заливка стекла: светлее сверху, глубже снизу. */
    private GradientDrawable shape(int color, int stroke, int radius) {
        GradientDrawable d;
        if (Color.alpha(color) == 0) {
            d = new GradientDrawable();
            d.setColor(Color.TRANSPARENT);
        } else {
            d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{ alpha(mix(color, Color.WHITE, .10f), 198), alpha(color, 164) });
        }
        d.setCornerRadius(dp(radius));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }

    /** Многослойное стекло: заливка, (свечение), блик, тонкий контур. */
    private Drawable glassLayers(int radius, int base, boolean glow) {
        GradientDrawable fill = shape(base, 0, radius);

        GradientDrawable sheen = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{ Color.argb(glow ? 44 : 34, 255, 255, 255), Color.argb(0, 255, 255, 255) });
        sheen.setCornerRadius(dp(radius));

        GradientDrawable rim = new GradientDrawable();
        rim.setColor(Color.TRANSPARENT);
        rim.setCornerRadius(dp(radius));
        rim.setStroke(dp(1), Color.argb(glow ? 52 : 34, 235, 243, 255));

        if (!glow) return new LayerDrawable(new Drawable[]{ fill, sheen, rim });

        GradientDrawable g = new GradientDrawable();
        g.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        g.setGradientCenter(.96f, 0f);
        g.setGradientRadius(dp(320));
        g.setColors(new int[]{ alpha(accent, 84), alpha(accent, 0) });
        g.setCornerRadius(dp(radius));
        return new LayerDrawable(new Drawable[]{ fill, g, sheen, rim });
    }

    private Drawable glassDrawable(int radius, int base) { return glassLayers(radius, base, false); }
    private Drawable heroDrawable() { return glassLayers(32, mix(surface, accent, .16f), true); }

    /** Глубокий фон: градиент + два мягких световых пятна. */
    private Drawable backdrop() {
        int w = getResources().getDisplayMetrics().widthPixels;
        GradientDrawable base = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{ Color.rgb(16, 23, 36), Color.rgb(8, 11, 18), Color.rgb(11, 15, 25) });

        GradientDrawable a = new GradientDrawable();
        a.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        a.setGradientCenter(.92f, .02f);
        a.setGradientRadius(w * 1.0f);
        a.setColors(new int[]{ alpha(accent, 44), alpha(accent, 0) });

        GradientDrawable b = new GradientDrawable();
        b.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        b.setGradientCenter(.05f, .98f);
        b.setGradientRadius(w * 1.1f);
        b.setColors(new int[]{ alpha(mix(accent, Color.rgb(90, 80, 190), .6f), 32), Color.argb(0, 0, 0, 0) });

        return new LayerDrawable(new Drawable[]{ base, a, b });
    }

    private GradientDrawable oval(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(color);
        return d;
    }

    // ───────── типографика ─────────

    private TextView label(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(color);
        t.setLetterSpacing(size <= 11 ? .10f : (size >= 24 ? -.02f : 0f));
        t.setTypeface(Typeface.create(size >= 24 ? "sans-serif-medium" : "sans-serif",
            bold ? Typeface.BOLD : Typeface.NORMAL));
        t.setIncludeFontPadding(false);
        return t;
    }

    /** Крупный лёгкий заголовок. */
    private TextView display(String s, int size, int color) {
        TextView t = label(s, size, color, false);
        t.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        return t;
    }

    private TextView chip(String s, int color, int fillAlpha, int textSize) {
        TextView t = label(s, textSize, color, true);
        t.setPadding(dp(11), dp(7), dp(11), dp(7));
        GradientDrawable d = new GradientDrawable();
        d.setCornerRadius(dp(14));
        d.setColor(alpha(color, fillAlpha));
        t.setBackground(d);
        return t;
    }

    private String plural(int n, String one, String few, String many) {
        int a = n % 100, b = n % 10;
        if (a >= 11 && a <= 14) return many;
        if (b == 1) return one;
        if (b >= 2 && b <= 4) return few;
        return many;
    }

    // ───────── базовые контейнеры ─────────

    private LinearLayout column() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    private LinearLayout row() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    private void space(LinearLayout p, int h) { View v = new View(this); p.addView(v, new LinearLayout.LayoutParams(1, dp(h))); }
    private LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w < 0 ? w : dp(w), h < 0 ? h : dp(h)); }

    /** Добавить блок на всю ширину с отступом сверху. */
    private void put(LinearLayout p, View v, int topDp) {
        LinearLayout.LayoutParams q = lp(-1, -2);
        q.topMargin = dp(topDp);
        p.addView(v, q);
    }

    private LinearLayout glass() {
        LinearLayout c = column();
        c.setPadding(dp(18), dp(16), dp(18), dp(16));
        c.setBackground(glassDrawable(26, surface));
        c.setElevation(dp(6));
        return c;
    }

    /** Мягкая реакция на нажатие; клики обрабатываются как раньше. */
    private void press(final View v) {
        v.setOnTouchListener((view, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    view.animate().scaleX(.975f).scaleY(.975f).setDuration(160)
                        .setInterpolator(new DecelerateInterpolator()).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    view.animate().scaleX(1f).scaleY(1f).setDuration(340)
                        .setInterpolator(new OvershootInterpolator(1.0f)).start();
                    break;
            }
            return false;
        });
    }

    private StateListDrawable pressedBg() {
        StateListDrawable s = new StateListDrawable();
        GradientDrawable p = new GradientDrawable();
        p.setCornerRadius(dp(22));
        p.setColor(alpha(Color.WHITE, 18));
        GradientDrawable n = new GradientDrawable();
        n.setCornerRadius(dp(22));
        n.setColor(Color.TRANSPARENT);
        s.addState(new int[]{ android.R.attr.state_pressed }, p);
        s.addState(new int[]{}, n);
        s.setEnterFadeDuration(60);
        s.setExitFadeDuration(240);
        return s;
    }

    // ───────── иконки навигации (рисуются кодом, без шрифтов) ─────────

    private class NavIcon extends View {
        private final int type;
        private int color = muted;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rf = new RectF();

        NavIcon(int type) {
            super(MainActivity.this);
            this.type = type;
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setStrokeWidth(1.9f);
        }

        void setColor(int c) { color = c; invalidate(); }

        void tint(int target, boolean animate) {
            if (!animate) { setColor(target); return; }
            ValueAnimator va = ValueAnimator.ofObject(new ArgbEvaluator(), color, target);
            va.setDuration(260);
            va.addUpdateListener(a -> setColor((Integer) a.getAnimatedValue()));
            va.start();
        }

        @Override protected void onDraw(Canvas c) {
            float u = getWidth() / 24f;
            c.save();
            c.scale(u, u);
            p.setColor(color);
            p.setStyle(Paint.Style.STROKE);
            switch (type) {
                case 0: // часы
                    c.drawCircle(12, 12, 9f, p);
                    c.drawLine(12, 12, 12, 7f, p);
                    c.drawLine(12, 12, 15.4f, 14.2f, p);
                    break;
                case 1: // сетка недели
                    for (int i = 0; i < 4; i++) {
                        float x = 3f + (i % 2) * 10f, y = 3f + (i / 2) * 10f;
                        rf.set(x, y, x + 8f, y + 8f);
                        c.drawRoundRect(rf, 2.6f, 2.6f, p);
                    }
                    break;
                case 2: // чат
                    rf.set(3f, 4f, 21f, 18f);
                    c.drawRoundRect(rf, 4f, 4f, p);
                    c.drawLine(8f, 18f, 6f, 21f, p);
                    c.drawLine(6f, 21f, 12f, 18f, p);
                    c.drawLine(8f, 9f, 16f, 9f, p);
                    c.drawLine(8f, 13f, 14f, 13f, p);
                    break;
                case 3: // профиль
                    c.drawCircle(12, 8, 4f, p);
                    rf.set(4f, 14f, 20f, 23f);
                    c.drawRoundRect(rf, 6f, 6f, p);
                    break;
                default: // настройки
                    float[] ys = { 6f, 12f, 18f }, ks = { 8f, 16f, 10f };
                    for (int i = 0; i < 3; i++) {
                        c.drawLine(3f, ys[i], ks[i] - 3.4f, ys[i], p);
                        c.drawLine(ks[i] + 3.4f, ys[i], 21f, ys[i], p);
                        c.drawCircle(ks[i], ys[i], 2.2f, p);
                    }
                    break;
            }
            c.restore();
        }
    }

    // ───────── кольцо оставшегося времени ─────────

    private class RingView extends View {
        private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF box = new RectF();
        private float progress;

        RingView(int color) {
            super(MainActivity.this);
            float w = dp(7);
            track.setStyle(Paint.Style.STROKE); track.setStrokeWidth(w); track.setColor(alpha(white, 26));
            arc.setStyle(Paint.Style.STROKE); arc.setStrokeWidth(w); arc.setStrokeCap(Paint.Cap.ROUND); arc.setColor(color);
        }

        void setProgress(float p) { progress = p; invalidate(); }

        @Override protected void onDraw(Canvas c) {
            float h = arc.getStrokeWidth() / 2f;
            box.set(h, h, getWidth() - h, getHeight() - h);
            c.drawArc(box, 0, 360, false, track);
            if (progress > 0f) c.drawArc(box, -90, 360f * progress, false, arc);
        }
    }

    // ═════════════════════════════════════════════════════════
    //  ОБОЛОЧКА И НАВИГАЦИЯ
    // ═════════════════════════════════════════════════════════

    private void buildShell() {
        root = new FrameLayout(this);
        backdropAccent = accent;
        root.setBackground(backdrop());
        setContentView(root);

        content = column();
        content.setPadding(dp(20), dp(20), dp(20), 0);
        root.addView(content, new FrameLayout.LayoutParams(-1, -1));

        // затемнение под плавающей панелью
        scrim = new View(this);
        scrim.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{ Color.argb(0, 9, 13, 21), Color.argb(215, 9, 13, 21) }));
        root.addView(scrim, new FrameLayout.LayoutParams(-1, dp(150), Gravity.BOTTOM));

        buildNav();

        root.setOnApplyWindowInsetsListener((v, ins) -> {
            int top = ins.getSystemWindowInsetTop(), bottom = ins.getSystemWindowInsetBottom();
            content.setPadding(dp(20), dp(20) + top, dp(20), 0);
            FrameLayout.LayoutParams np = (FrameLayout.LayoutParams) navWrap.getLayoutParams();
            np.bottomMargin = dp(14) + bottom;
            navWrap.setLayoutParams(np);
            FrameLayout.LayoutParams sp = (FrameLayout.LayoutParams) scrim.getLayoutParams();
            sp.height = dp(150) + bottom;
            scrim.setLayoutParams(sp);
            return ins;
        });
    }

    private void buildNav() {
        navWrap = new FrameLayout(this);
        navWrap.setPadding(dp(6), dp(6), dp(6), dp(6));
        navWrap.setBackground(glassDrawable(32, Color.rgb(20, 27, 40)));
        navWrap.setElevation(dp(16));

        navIndicator = new View(this);
        navWrap.addView(navIndicator, new FrameLayout.LayoutParams(dp(60), -1));

        nav = row();
        navWrap.addView(nav, new FrameLayout.LayoutParams(-1, -1));

        String[] names = { "Сегодня", "Неделя", "Чат", "Профиль", "Ещё" };
        for (int i = 0; i < 5; i++) {
            final int index = i;
            LinearLayout item = column();
            item.setGravity(Gravity.CENTER);

            NavIcon ic = new NavIcon(i);
            navIcons[i] = ic;
            item.addView(ic, lp(24, 24));

            TextView tx = label(names[i], 10, muted, true);
            tx.setLetterSpacing(.02f);
            tx.setMaxLines(1);
            tx.setEllipsize(TextUtils.TruncateAt.END);
            tx.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams tp = lp(-2, -2);
            tp.topMargin = dp(4);
            item.addView(tx, tp);

            press(item);
            item.setOnClickListener(v -> {
                if (!profileReady) return;
                slideDir = index > page ? 1 : (index < page ? -1 : 0);
                page = index;
                updateNav();
                if (index == 0) showHome(true);
                else if (index == 1) showWeek();
                else if (index == 2) showChat(true);
                else if (index == 3) showProfile(true);
                else showSettings();
            });
            nav.addView(item, new LinearLayout.LayoutParams(0, -1, 1));
        }

        FrameLayout.LayoutParams np = new FrameLayout.LayoutParams(-1, dp(68), Gravity.BOTTOM);
        np.setMargins(dp(20), 0, dp(20), dp(14));
        root.addView(navWrap, np);

        navWrap.addOnLayoutChangeListener((view, left, top, right, bottom, oL, oT, oR, oB) -> {
            int w = (right - left - dp(12)) / 5;
            if (w != navItemW && w > 0) {
                navItemW = w;
                FrameLayout.LayoutParams ip = (FrameLayout.LayoutParams) navIndicator.getLayoutParams();
                ip.width = w;
                navIndicator.setLayoutParams(ip);
                navIndicator.setTranslationX(page * w);
            }
        });

        updateNav();
    }

    private void updateNav() {
        if (root != null && backdropAccent != accent) {
            backdropAccent = accent;
            root.setBackground(backdrop());
        }

        GradientDrawable ind = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{ alpha(accent, 54), alpha(accent, 22) });
        ind.setCornerRadius(dp(26));
        ind.setStroke(dp(1), alpha(accent, 44));
        navIndicator.setBackground(ind);

        boolean first = navShown < 0;
        if (navItemW > 0) {
            if (first) navIndicator.setTranslationX(page * navItemW);
            else navIndicator.animate().translationX(page * navItemW).setDuration(480)
                .setInterpolator(new OvershootInterpolator(.72f)).start();
        }

        for (int i = 0; i < 5; i++) {
            boolean on = page == i;
            navIcons[i].tint(on ? accent : muted, !first);
            LinearLayout item = (LinearLayout) nav.getChildAt(i);
            TextView tx = (TextView) item.getChildAt(1);
            tx.setTextColor(on ? white : muted);
            if (on && navShown != i && !first) {
                navIcons[i].setScaleX(.78f);
                navIcons[i].setScaleY(.78f);
                navIcons[i].animate().scaleX(1f).scaleY(1f).setDuration(460)
                    .setInterpolator(new OvershootInterpolator(1.35f)).start();
            }
        }
        navShown = page;
    }

    /** Переход между экранами: направленное скольжение + каскад карточек. */
    private void startContent(boolean animate) {
        if (!animate) { content.removeAllViews(); return; }

        content.animate().cancel();
        content.removeAllViews();
        int dir = slideDir;
        slideDir = 0;

        content.setAlpha(0f);
        content.setTranslationX(dir * dp(28));
        content.setTranslationY(dir == 0 ? dp(8) : 0);
        content.animate().alpha(1f).translationX(0).translationY(0)
            .setDuration(380).setInterpolator(new DecelerateInterpolator(1.8f)).start();

        content.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override public boolean onPreDraw() {
                content.getViewTreeObserver().removeOnPreDrawListener(this);
                ViewGroup target = content;
                if (content.getChildCount() == 1 && content.getChildAt(0) instanceof ScrollView) {
                    ScrollView sv = (ScrollView) content.getChildAt(0);
                    if (sv.getChildCount() == 1 && sv.getChildAt(0) instanceof ViewGroup)
                        target = (ViewGroup) sv.getChildAt(0);
                }
                int n = Math.min(target.getChildCount(), 12);
                for (int i = 0; i < n; i++) {
                    View c = target.getChildAt(i);
                    c.setAlpha(0f);
                    c.setTranslationY(dp(14));
                    c.animate().alpha(1f).translationY(0)
                        .setStartDelay(28L + i * 38L).setDuration(440)
                        .setInterpolator(new DecelerateInterpolator(1.9f)).start();
                }
                return true;
            }
        });
    }

    /** Прокручиваемый экран: возвращает колонку, в которую добавляются блоки. */
    private LinearLayout screen() {
        ScrollView sc = new ScrollView(this);
        sc.setVerticalScrollBarEnabled(false);
        sc.setOverScrollMode(View.OVER_SCROLL_NEVER);
        sc.setClipToPadding(false);
        sc.setPadding(0, 0, 0, dp(124)); // место под плавающую панель
        LinearLayout list = column();
        sc.addView(list, new FrameLayout.LayoutParams(-1, -2));
        content.addView(sc, new LinearLayout.LayoutParams(-1, 0, 1));
        return list;
    }

    private int currentScroll() {
        if (content != null && content.getChildCount() > 0 && content.getChildAt(0) instanceof ScrollView)
            return ((ScrollView) content.getChildAt(0)).getScrollY();
        return 0;
    }

    private void restoreScroll(LinearLayout list, final int y) {
        final View sv = (View) list.getParent();
        sv.post(() -> sv.scrollTo(0, y));
    }

    // ═════════════════════════════════════════════════════════
    //  ГЛАВНЫЙ ЭКРАН
    // ═════════════════════════════════════════════════════════

    private void showHome(boolean animate) {
        int keepY = animate ? 0 : currentScroll();
        startContent(animate);
        LinearLayout list = screen();
        Locale ru = new Locale("ru");
        DayOfWeek day = LocalDate.now().getDayOfWeek();
        LocalTime now = LocalTime.now();
        int hour = now.getHour();
        String greet = hour < 5 ? "Доброй ночи" : hour < 12 ? "Доброе утро" : hour < 18 ? "Добрый день" : "Добрый вечер";

        // шапка
        LinearLayout head = row();
        LinearLayout hl = column();
        hl.addView(label(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM", ru)).toUpperCase(ru), 10, accent, true), lp(-2, -2));
        LinearLayout.LayoutParams gp = lp(-2, -2);
        gp.topMargin = dp(8);
        hl.addView(display(greet, 36, white), gp);
        head.addView(hl, new LinearLayout.LayoutParams(0, -2, 1));
        TextView badge = label("8Б", 13, accent, true);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(glassDrawable(22, surface));
        head.addView(badge, lp(44, 44));
        put(list, head, 0);

        // карточка текущего урока
        int idx = currentIndex(day);
        LinearLayout hero = row();
        hero.setPadding(dp(22), dp(22), dp(22), dp(22));
        hero.setBackground(heroDrawable());
        hero.setElevation(dp(10));

        LinearLayout info = column();
        info.addView(label(idx >= 0 ? "СЕЙЧАС" : ScheduleData.dayName(day).toUpperCase(Locale.ROOT) + "  ·  СЕГОДНЯ", 10, accent, true), lp(-2, -2));
        LinearLayout.LayoutParams sp = lp(-2, -2); sp.topMargin = dp(12);
        info.addView(label(ScheduleData.currentSubject(day, now), 28, white, true), sp);
        LinearLayout.LayoutParams st = lp(-2, -2); st.topMargin = dp(8);
        info.addView(label(ScheduleData.statusNow(day, now), 13, muted, false), st);
        LinearLayout.LayoutParams rp = lp(-2, -2); rp.topMargin = dp(16);
        info.addView(chip(ScheduleData.remaining(day, now), accent, 28, 12), rp);
        hero.addView(info, new LinearLayout.LayoutParams(0, -2, 1));

        if (idx >= 0) {
            LinearLayout.LayoutParams ringLp = lp(96, 96);
            ringLp.leftMargin = dp(14);
            hero.addView(buildRing(day, idx, now, animate), ringLp);
        }
        put(list, hero, 22);

        // заголовок списка
        LinearLayout sec = row();
        sec.addView(label("ТВОИ УРОКИ", 11, muted, true), new LinearLayout.LayoutParams(0, -2, 1));
        int n = ScheduleData.subjects(day).length;
        sec.addView(label(n + " " + plural(n, "урок", "урока", "уроков"), 11, muted, false));
        put(list, sec, 28);

        addTimeline(list, day);
        if (keepY > 0) restoreScroll(list, keepY);
    }

    private View buildRing(DayOfWeek day, int idx, LocalTime now, boolean animate) {
        float p = 0f;
        long mins = 0;
        try {
            LocalTime s = LocalTime.parse(ScheduleData.start(day, idx));
            LocalTime e = LocalTime.parse(ScheduleData.end(day, idx));
            long total = Duration.between(s, e).getSeconds();
            long left = Duration.between(now, e).getSeconds();
            if (total > 0) {
                p = Math.max(0f, Math.min(1f, 1f - (float) left / total));
                mins = (Math.max(left, 0) + 59) / 60;
            }
        } catch (Exception ignored) {}

        final RingView ring = new RingView(accent);
        FrameLayout f = new FrameLayout(this);
        f.addView(ring, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout mid = column();
        mid.setGravity(Gravity.CENTER);
        mid.addView(label(String.valueOf(mins), 26, white, true), lp(-2, -2));
        mid.addView(label("МИН", 9, muted, true), lp(-2, -2));
        f.addView(mid, new FrameLayout.LayoutParams(-1, -1));

        final float target = p;
        if (animate) {
            ValueAnimator va = ValueAnimator.ofFloat(0f, target);
            va.setDuration(900);
            va.setStartDelay(250);
            va.setInterpolator(new DecelerateInterpolator(2f));
            va.addUpdateListener(a -> ring.setProgress((Float) a.getAnimatedValue()));
            va.start();
        } else ring.setProgress(target);
        return f;
    }

    /** Таймлайн дня: точки на линии, текущий урок выделен стеклянной «пилюлей». */
    private void addTimeline(LinearLayout list, DayOfWeek day) {
        String[] subjects = ScheduleData.subjects(day);
        if (subjects.length == 0) {
            LinearLayout c = glass();
            c.addView(label("Выходной. Время перезагрузиться.", 16, white, true));
            put(list, c, 14);
            return;
        }
        for (int i = 0; i < subjects.length; i++) {
            boolean cur = isCurrent(day, i);
            boolean past = !cur && isPast(day, i);
            boolean first = i == 0, last = i == subjects.length - 1;

            LinearLayout r = row();
            r.setGravity(Gravity.TOP);

            // время
            LinearLayout tc = column();
            tc.setPadding(0, cur ? dp(12) : dp(1), 0, 0);
            tc.addView(label(ScheduleData.start(day, i), 14, cur ? white : (past ? alpha(muted, 120) : alpha(white, 225)), true), lp(-2, -2));
            LinearLayout.LayoutParams et = lp(-2, -2); et.topMargin = dp(3);
            tc.addView(label(ScheduleData.end(day, i), 10, alpha(muted, past ? 110 : 190), false), et);
            r.addView(tc, lp(46, -2));

            // рельс с точкой
            FrameLayout rail = new FrameLayout(this);
            int dotTop = cur ? dp(17) : dp(6);
            int dotSize = dp(10);
            int center = dotTop + dotSize / 2;
            if (subjects.length > 1) {
                View line = new View(this);
                line.setBackgroundColor(alpha(white, past ? 14 : 26));
                FrameLayout.LayoutParams ll = new FrameLayout.LayoutParams(dp(2), last ? center : -1, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
                if (first) ll.topMargin = center;
                rail.addView(line, ll);
            }
            if (cur) {
                View halo = new View(this);
                halo.setBackground(oval(alpha(accent, 56)));
                FrameLayout.LayoutParams haloLp = new FrameLayout.LayoutParams(
                    dp(20), dp(20), Gravity.TOP | Gravity.CENTER_HORIZONTAL);
                haloLp.topMargin = center - dp(10);
                rail.addView(halo, haloLp);
            }
            View dot = new View(this);
            dot.setBackground(oval(cur ? accent : (past ? alpha(muted, 110) : alpha(white, 90))));
            FrameLayout.LayoutParams dl = new FrameLayout.LayoutParams(dotSize, dotSize, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
            dl.topMargin = dotTop;
            rail.addView(dot, dl);
            r.addView(rail, new LinearLayout.LayoutParams(dp(24), -1));

            // содержимое
            LinearLayout outer = column();
            outer.setPadding(dp(6), 0, 0, last ? 0 : dp(compact ? 8 : 12));
            LinearLayout pill = column();
            if (cur) {
                pill.setPadding(dp(16), dp(12), dp(16), dp(12));
                pill.setBackground(glassDrawable(20, mix(surface, accent, .22f)));
                pill.setElevation(dp(6));
            }
            LinearLayout sr = row();
            sr.addView(label(subjects[i], cur ? 17 : 15, cur ? white : (past ? alpha(muted, 140) : white), true),
                new LinearLayout.LayoutParams(0, -2, 1));
            if (cur) sr.addView(chip("СЕЙЧАС", accent, 34, 9));
            pill.addView(sr, lp(-1, -2));
            if (!compact || cur) {
                LinearLayout.LayoutParams nn = lp(-2, -2); nn.topMargin = dp(4);
                pill.addView(label("Урок " + (i + 1), 11, alpha(muted, past ? 120 : 200), false), nn);
            }
            outer.addView(pill, lp(-1, -2));
            r.addView(outer, new LinearLayout.LayoutParams(0, -2, 1));

            put(list, r, i == 0 ? 16 : 0);
        }
    }

    private boolean isCurrent(DayOfWeek d, int i) {
        LocalTime n = LocalTime.now();
        return d == LocalDate.now().getDayOfWeek()
            && !n.isBefore(LocalTime.parse(ScheduleData.start(d, i)))
            && n.isBefore(LocalTime.parse(ScheduleData.end(d, i)));
    }

    private boolean isPast(DayOfWeek d, int i) {
        try {
            return d == LocalDate.now().getDayOfWeek()
                && !LocalTime.now().isBefore(LocalTime.parse(ScheduleData.end(d, i)));
        } catch (Exception e) { return false; }
    }

    private int currentIndex(DayOfWeek d) {
        int n = ScheduleData.subjects(d).length;
        for (int i = 0; i < n; i++) {
            try { if (isCurrent(d, i)) return i; } catch (Exception ignored) {}
        }
        return -1;
    }

    // ═════════════════════════════════════════════════════════
    //  НЕДЕЛЯ
    // ═════════════════════════════════════════════════════════

    private void showWeek() { showWeek(true); }

    private void showWeek(boolean animate) {
        int keepY = animate ? 0 : currentScroll();
        startContent(animate);
        LinearLayout list = screen();
        Locale ru = new Locale("ru");

        list.addView(label("ПЯТЬ ДНЕЙ — ОДИН ПЛАН", 10, accent, true), lp(-2, -2));
        LinearLayout.LayoutParams tp = lp(-2, -2); tp.topMargin = dp(8);
        list.addView(display("Неделя", 36, white), tp);

        DayOfWeek today = LocalDate.now().getDayOfWeek();
        for (int i = 0; i < 5; i++) {
            final DayOfWeek d = DayOfWeek.of(i + 1);
            boolean isToday = d == today;
            String[] ss = ScheduleData.subjects(d);

            LinearLayout card = row();
            card.setGravity(Gravity.TOP);
            card.setPadding(dp(12), dp(12), dp(16), dp(14));
            card.setBackground(isToday ? heroDrawable() : glassDrawable(26, surface));
            card.setElevation(dp(isToday ? 8 : 4));

            // левый «бейдж» дня
            LinearLayout badge = column();
            badge.setGravity(Gravity.CENTER);
            badge.setPadding(0, dp(14), 0, dp(14));
            int tint = isToday ? accent : Color.WHITE;
            GradientDrawable bd = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{ alpha(tint, isToday ? 62 : 24), alpha(tint, isToday ? 24 : 8) });
            bd.setCornerRadius(dp(20));
            badge.setBackground(bd);
            badge.addView(label(d.getDisplayName(TextStyle.SHORT, ru).toUpperCase(ru), 20, isToday ? accent : white, true), lp(-2, -2));
            LinearLayout.LayoutParams cp = lp(-2, -2); cp.topMargin = dp(4);
            badge.addView(label(ss.length + " " + plural(ss.length, "урок", "урока", "уроков"), 10, muted, false), cp);
            card.addView(badge, new LinearLayout.LayoutParams(dp(66), -2));

            // правая часть
            LinearLayout right = column();
            right.setPadding(dp(16), dp(2), 0, 0);
            LinearLayout hr = row();
            hr.addView(label(ScheduleData.dayName(d), 16, white, true), new LinearLayout.LayoutParams(0, -2, 1));
            if (isToday) hr.addView(label("СЕГОДНЯ", 9, accent, true));
            right.addView(hr, lp(-1, -2));

            for (int j = 0; j < ss.length; j++) {
                boolean cur = isCurrent(d, j);
                LinearLayout lr = row();
                lr.addView(label(ScheduleData.start(d, j), 11, muted, false), lp(40, -2));
                String subj = ss[j] == null || ss[j].isEmpty() ? "—" : ss[j];
                lr.addView(label(subj, 13, cur ? accent : alpha(white, 220), cur), new LinearLayout.LayoutParams(0, -2, 1));
                LinearLayout.LayoutParams q = lp(-1, -2);
                q.topMargin = dp(j == 0 ? 11 : 7);
                right.addView(lr, q);
            }
            card.addView(right, new LinearLayout.LayoutParams(0, -2, 1));
            put(list, card, i == 0 ? 22 : 12);
        }
        if (keepY > 0) restoreScroll(list, keepY);
    }

    // ═════════════════════════════════════════════════════════
    //  НАСТРОЙКИ
    // ═════════════════════════════════════════════════════════

    private void showSettings() { showSettings(true); }

    private void showSettings(boolean animate) {
        startContent(animate);
        LinearLayout list = screen();

        list.addView(label("ПЕРСОНАЛИЗАЦИЯ", 10, accent, true), lp(-2, -2));
        LinearLayout.LayoutParams tp = lp(-2, -2); tp.topMargin = dp(8);
        list.addView(display("Настройки", 36, white), tp);

        put(list, sectionLabel("Внешний вид"), 26);
        LinearLayout colorsGroup = group();
        addAccentPalette(colorsGroup);
        put(list, colorsGroup, 10);

        LinearLayout g1 = group();
        addToggle(g1, "Компактные уроки", "Показывать расписание плотнее", compact, v -> {
            compact = v;
            savePrefs();
        });
        put(list, g1, 10);

        put(list, sectionLabel("Приложение"), 26);
        LinearLayout g2 = group();
        addValueRow(g2, "Версия", "Расписание 8Б", versionName());
        divider(g2);
        addActionRow(g2, "Проверить обновления", "Скачать и установить новую версию прямо здесь", "↗", v -> checkForUpdates());
        put(list, g2, 10);
        LinearLayout aboutGroup = group();
        addActionRow(aboutGroup, "О приложении", "Версия и информация о Расписании 8Б", "›", v -> showAbout());
        put(list, aboutGroup, 10);

        put(list, sectionLabel("Администрирование"), 26);
        LinearLayout g3 = group();
        addActionRow(g3, "Админ-панель", "Изменение общего расписания и история правок", "›",
            v -> startActivity(new android.content.Intent(this, AdminActivity.class)));
        put(list, g3, 10);
    }

    private TextView sectionLabel(String s) {
        TextView t = label(s.toUpperCase(new Locale("ru")), 11, muted, true);
        t.setPadding(dp(6), 0, 0, 0);
        return t;
    }

    private LinearLayout group() {
        LinearLayout g = column();
        g.setPadding(dp(4), dp(4), dp(4), dp(4));
        g.setBackground(glassDrawable(26, surface));
        g.setElevation(dp(4));
        return g;
    }

    private void divider(LinearLayout g) {
        View d = new View(this);
        d.setBackgroundColor(alpha(white, 18));
        LinearLayout.LayoutParams q = lp(-1, 0);
        q.height = 1;
        q.leftMargin = dp(14);
        q.rightMargin = dp(14);
        g.addView(d, q);
    }

    private interface Toggle { void changed(boolean value); }

    private void addToggle(LinearLayout box, String title, String desc, boolean checked, Toggle callback) {
        LinearLayout r = row();
        r.setPadding(dp(14), dp(13), dp(14), dp(13));
        LinearLayout txt = column();
        txt.addView(label(title, 15, white, true), lp(-2, -2));
        LinearLayout.LayoutParams sp = lp(-2, -2); sp.topMargin = dp(3);
        txt.addView(label(desc, 11, muted, false), sp);
        r.addView(txt, new LinearLayout.LayoutParams(0, -2, 1));
        Switch sw = new Switch(this);
        sw.setButtonTintList(null);
        styleSwitch(sw);
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener((v, on) -> callback.changed(on));
        r.addView(sw);
        box.addView(r, lp(-1, -2));
    }

    private void addActionRow(LinearLayout box, String title, String desc, String trailing, View.OnClickListener click) {
        LinearLayout r = row();
        r.setPadding(dp(14), dp(14), dp(14), dp(14));
        r.setBackground(pressedBg());
        LinearLayout txt = column();
        txt.addView(label(title, 15, white, true), lp(-2, -2));
        LinearLayout.LayoutParams sp = lp(-2, -2); sp.topMargin = dp(3);
        txt.addView(label(desc, 11, muted, false), sp);
        r.addView(txt, new LinearLayout.LayoutParams(0, -2, 1));
        r.addView(label(trailing, 20, accent, false));
        r.setOnClickListener(click);
        box.addView(r, lp(-1, -2));
    }

    private void addValueRow(LinearLayout box, String title, String desc, String value) {
        LinearLayout r = row();
        r.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout txt = column();
        txt.addView(label(title, 15, white, true), lp(-2, -2));
        LinearLayout.LayoutParams sp = lp(-2, -2); sp.topMargin = dp(3);
        txt.addView(label(desc, 11, muted, false), sp);
        r.addView(txt, new LinearLayout.LayoutParams(0, -2, 1));
        r.addView(chip(value, accent, 26, 12));
        box.addView(r, lp(-1, -2));
    }

    private void styleSwitch(Switch s) {
        GradientDrawable on = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{ accent, mix(accent, Color.WHITE, .18f) });
        on.setCornerRadius(dp(16));
        on.setSize(dp(52), dp(32));
        GradientDrawable off = new GradientDrawable();
        off.setCornerRadius(dp(16));
        off.setColor(alpha(white, 38));
        off.setSize(dp(52), dp(32));
        StateListDrawable track = new StateListDrawable();
        track.addState(new int[]{ android.R.attr.state_checked }, on);
        track.addState(new int[]{}, off);

        GradientDrawable thOn = oval(Color.rgb(14, 20, 31));
        thOn.setSize(dp(26), dp(26));
        GradientDrawable thOff = oval(alpha(white, 235));
        thOff.setSize(dp(26), dp(26));
        StateListDrawable thumb = new StateListDrawable();
        thumb.addState(new int[]{ android.R.attr.state_checked }, thOn);
        thumb.addState(new int[]{}, thOff);

        if (android.os.Build.VERSION.SDK_INT >= 23) {
            s.setThumbTintList(null);
            s.setTrackTintList(null);
        }
        s.setThumbDrawable(new InsetDrawable(thumb, dp(3)));
        s.setTrackDrawable(track);
    }

    private String versionName() {
        try {
            String n = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            if (n != null && !n.isEmpty()) return n;
        } catch (Exception ignored) {}
        return "1.1";
    }

    private void addAccentPalette(LinearLayout box) {
        LinearLayout heading = column();
        heading.setPadding(dp(14), dp(13), dp(14), dp(8));
        heading.addView(label("Акцентный цвет", 15, white, true), lp(-2, -2));
        LinearLayout.LayoutParams hint = lp(-2, -2);
        hint.topMargin = dp(4);
        heading.addView(label("Выбери оттенок интерфейса", 11, muted, false), hint);
        box.addView(heading, lp(-1, -2));

        for (int rowIndex = 0; rowIndex < 2; rowIndex++) {
            LinearLayout colorRow = row();
            colorRow.setGravity(Gravity.CENTER);
            for (int col = 0; col < 5; col++) {
                final int index = rowIndex * 5 + col;
                LinearLayout item = column();
                item.setGravity(Gravity.CENTER);
                item.setPadding(dp(2), dp(8), dp(2), dp(9));

                FrameLayout swatch = new FrameLayout(this);
                GradientDrawable ring = oval(Color.TRANSPARENT);
                ring.setStroke(dp(selectedAccent == index ? 2 : 1),
                        alpha(white, selectedAccent == index ? 230 : 48));
                swatch.setBackground(ring);
                swatch.setPadding(dp(4), dp(4), dp(4), dp(4));
                View dot = new View(this);
                dot.setBackground(oval(accentColors[index]));
                swatch.addView(dot, new FrameLayout.LayoutParams(-1, -1));
                if (selectedAccent == index) {
                    TextView check = label("✓", 16, Color.WHITE, true);
                    check.setGravity(Gravity.CENTER);
                    swatch.addView(check, new FrameLayout.LayoutParams(-1, -1));
                }
                item.addView(swatch, lp(38, 38));

                TextView name = label(accentNames[index], 9,
                        selectedAccent == index ? white : muted, selectedAccent == index);
                name.setGravity(Gravity.CENTER);
                name.setMaxLines(1);
                LinearLayout.LayoutParams nameLp = lp(-1, -2);
                nameLp.topMargin = dp(6);
                item.addView(name, nameLp);

                item.setOnClickListener(v -> selectAccent(index));
                press(item);
                colorRow.addView(item, new LinearLayout.LayoutParams(0, -2, 1));
            }
            LinearLayout.LayoutParams rowLp = lp(-1, -2);
            rowLp.leftMargin = dp(8);
            rowLp.rightMargin = dp(8);
            box.addView(colorRow, rowLp);
        }
    }

    private void selectAccent(int index) {
        if (index < 0 || index >= accentColors.length || selectedAccent == index) return;
        selectedAccent = index;
        accent = accentColors[index];
        prefs.edit().putInt("accent_index", index).apply();
        ScheduleWidgetProvider.refreshAll(this);
        updateNav();
        if (page == 0) showHome(false);
        else if (page == 1) showWeek(false);
        else if (page == 4) showSettings(false);
        else showAbout();
    }

    private void savePrefs() {
        prefs.edit().putBoolean("compact", compact)
                .putInt("accent_index", selectedAccent).apply();
        ScheduleWidgetProvider.refreshAll(this);
        updateNav();
        handler.postDelayed(() -> {
            if (page == 0) showHome(false);
            else if (page == 1) showWeek(false);
            else if (page == 4) showSettings(false);
            else showAbout();
        }, 240);
    }

    // ═════════════════════════════════════════════════════════
    //  ПРОФИЛЬ — отдельная вкладка, как в PWA на iPhone
    // ═════════════════════════════════════════════════════════

    private void showProfile(boolean animate) {
        startContent(animate);
        LinearLayout list = screen();
        String name = getSharedPreferences("student_profile", MODE_PRIVATE).getString("profile_name", "Ученик");
        String avatar = getSharedPreferences("student_profile", MODE_PRIVATE).getString("avatar_data", "");
        list.addView(label("ТВОЙ ПРОФИЛЬ", 10, accent, true), lp(-2, -2));
        LinearLayout.LayoutParams titleParams = lp(-2, -2); titleParams.topMargin = dp(8);
        list.addView(display("Мой профиль", 34, white), titleParams);
        LinearLayout card = group();
        LinearLayout header = row(); header.setGravity(Gravity.CENTER_VERTICAL);
        ImageView photo = new ImageView(this);
        try {
            byte[] raw = Base64.decode(avatar.isEmpty() ? UNKNOWN_AVATAR_BASE64 : avatar, Base64.DEFAULT);
            Bitmap bitmap = BitmapFactory.decodeByteArray(raw, 0, raw.length);
            if (bitmap != null) photo.setImageBitmap(bitmap);
        } catch (Exception ignored) {}
        photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        photo.setBackground(oval(surface)); photo.setClipToOutline(true);
        header.addView(photo, lp(62, 62));
        LinearLayout identity = column(); identity.setPadding(dp(12), 0, 0, 0);
        identity.addView(label(name, 19, white, true), lp(-1, -2));
        identity.addView(label("Профиль виден одноклассникам в чате", 11, muted, false), lp(-1, -2));
        header.addView(identity, new LinearLayout.LayoutParams(0, -2, 1));
        card.addView(header, lp(-1, -2)); divider(card);
        addActionRow(card, "Изменить аватарку", avatarUploadBlocked ? "Загрузка аватарки отключена" : "Выбрать фотографию профиля", "↗", v -> pickAvatarFromProfile());
        divider(card);
        addValueRow(card, "Рамка аватарки", "Оформление фотографии", profileFrame.equals("silver") ? "Серебро" : profileFrame.equals("gold") ? "Золото" : profileFrame.equals("neon") ? "Неон" : "Нет");
        addActionRow(card, "Изменить рамку", "Нет · Серебро · Золото · Неон", "›", v -> chooseProfileFrame());
        divider(card);
        addValueRow(card, "Статус", "Короткая подпись в чате", profileStatus.isEmpty() ? "Без статуса" : profileStatus);
        addActionRow(card, "Изменить статус", "До 48 символов", "›", v -> editProfileStatus());
        put(list, card, 18);
        put(list, sectionLabel("Цвет имени в чате"), 18);
        LinearLayout colors = group(), palette = row();
        palette.setPadding(dp(10), dp(10), dp(10), dp(10));
        for (String color : profileColors) {
            final String chosen = color;
            View dot = new View(this);
            GradientDrawable swatch = oval(Color.parseColor(color));
            if (color.equalsIgnoreCase(profileNameColor)) swatch.setStroke(dp(3), Color.WHITE);
            dot.setBackground(swatch);
            LinearLayout.LayoutParams pp = lp(27, 27); pp.rightMargin = dp(8); palette.addView(dot, pp);
            dot.setOnClickListener(v -> {
                String id = getSharedPreferences("device_identity", MODE_PRIVATE).getString("device_id", "");
                SupabaseClient.chatUpdateProfile(id, name, chosen, new SupabaseClient.Callback<org.json.JSONObject>() {
                    @Override public void onSuccess(org.json.JSONObject value) { profileNameColor = chosen; showProfile(false); }
                    @Override public void onError(String error) { toastChatError(error); }
                });
            });
        }
        colors.addView(palette, lp(-1, -2)); put(list, colors, 10);
        put(list, sectionLabel("Достижения и уровни"), 18);
        LinearLayout achievements = group();
        addActionRow(achievements, "Мои достижения", "Прогресс, очки и награды", "🏆", v -> showAchievementsDialog());
        put(list, achievements, 10);
    }

    private void pickAvatarFromProfile() {
        if (avatarUploadBlocked) { toastChatError("Для этого пользователя загрузка аватарки отключена"); return; }
        Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        pick.setType("image/*"); pick.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(pick, PICK_CHAT_AVATAR);
    }

    private void chooseProfileFrame() {
        String[] labels = {"Нет", "Серебро", "Золото", "Неон"};
        String[] values = {"none", "silver", "gold", "neon"};
        new android.app.AlertDialog.Builder(this).setTitle("Рамка аватарки").setItems(labels, (d, which) ->
            saveProfileStyle(values[which], profileStatus)).show();
    }

    private void editProfileStatus() {
        EditText input = new EditText(this);
        input.setSingleLine(true); input.setText(profileStatus); input.setHint("Например: На уроке");
        input.setTextColor(white); input.setHintTextColor(muted);
        input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(48)});
        new android.app.AlertDialog.Builder(this).setTitle("Статус профиля").setView(input)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить", (d, w) -> saveProfileStyle(profileFrame, input.getText().toString().trim())).show();
    }

    private void saveProfileStyle(String frame, String status) {
        String id = getSharedPreferences("device_identity", MODE_PRIVATE).getString("device_id", "");
        SupabaseClient.chatUpdateProfileStyle(id, frame, status, new SupabaseClient.Callback<org.json.JSONObject>() {
            @Override public void onSuccess(org.json.JSONObject value) { profileFrame = frame; profileStatus = status; showProfile(false); }
            @Override public void onError(String error) { toastChatError(error); }
        });
    }

    // ═════════════════════════════════════════════════════════
    //  О ПРИЛОЖЕНИИ
    // ═════════════════════════════════════════════════════════

    private void showAbout() {
        startContent(true);
        LinearLayout list = screen();
        list.setGravity(Gravity.CENTER_HORIZONTAL);

        FrameLayout mono = new FrameLayout(this);
        View glow = new View(this);
        GradientDrawable gd = new GradientDrawable();
        gd.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        gd.setGradientRadius(dp(110));
        gd.setColors(new int[]{ alpha(accent, 70), alpha(accent, 0) });
        glow.setBackground(gd);
        mono.addView(glow, new FrameLayout.LayoutParams(-1, -1));
        TextView logo = display("8Б", 40, accent);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(glassDrawable(52, surface));
        logo.setElevation(dp(12));
        mono.addView(logo, new FrameLayout.LayoutParams(dp(104), dp(104), Gravity.CENTER));
        LinearLayout.LayoutParams mp = lp(220, 220);
        mp.topMargin = dp(6);
        list.addView(mono, mp);

        TextView title = label("Расписание 8Б", 28, white, true);
        title.setGravity(Gravity.CENTER);
        list.addView(title, lp(-1, -2));

        TextView ver = chip("ВЕРСИЯ " + versionName().toUpperCase(Locale.ROOT), accent, 26, 10);
        LinearLayout.LayoutParams vp = lp(-2, -2); vp.topMargin = dp(14);
        list.addView(ver, vp);

        TextView desc = label("Уроки и виджет на каждый день.", 14, muted, false);
        desc.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dpm = lp(-1, -2); dpm.topMargin = dp(14);
        list.addView(desc, dpm);

        LinearLayout feats = glass();
        String[] items = { "Расписание на каждый день", "Виджет на главном экране", "Синхронизация через облако" };
        for (int i = 0; i < items.length; i++) {
            LinearLayout fr = row();
            View dotV = new View(this);
            dotV.setBackground(oval(accent));
            fr.addView(dotV, lp(6, 6));
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1);
            tl.leftMargin = dp(14);
            fr.addView(label(items[i], 14, white, false), tl);
            LinearLayout.LayoutParams q = lp(-1, -2);
            q.topMargin = dp(i == 0 ? 0 : 14);
            feats.addView(fr, q);
        }
        put(list, feats, 26);
    }

    // ═════════════════════════════════════════════════════════
    //  ЛОГИКА (без изменений)
    // ═════════════════════════════════════════════════════════

    private void registerUpdateReceiver() {
        updateReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                if (DownloadManager.ACTION_DOWNLOAD_COMPLETE.equals(intent.getAction())) {
                    long id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L);
                    long expected = getPreferences(MODE_PRIVATE).getLong("pending_update_download", -1L);
                    if (id == expected && id != -1L) installDownloadedUpdate(id);
                }
            }
        };
        IntentFilter filter = new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
        if (android.os.Build.VERSION.SDK_INT >= 33) registerReceiver(updateReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(updateReceiver, filter);
    }

    private void checkForUpdates() {
        new android.app.AlertDialog.Builder(this)
                .setTitle("Обновление приложения")
                .setMessage("Скачать последнюю версию Расписания 8Б и открыть системную установку?")
                .setNegativeButton("Позже", null)
                .setPositiveButton("Обновить", (dialog, which) -> downloadUpdate())
                .show();
    }

    private void downloadUpdate() {
        try {
            DownloadManager manager = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            if (manager == null) throw new IllegalStateException("DownloadManager недоступен");
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(
                    "https://github.com/pentodeveloper/raspisanie-8b/releases/latest/download/app-release.apk"));
            request.setTitle("Расписание 8Б");
            request.setDescription("Загрузка обновления приложения");
            request.setMimeType("application/vnd.android.package-archive");
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setAllowedOverMetered(true);
            request.setDestinationInExternalFilesDir(this, Environment.DIRECTORY_DOWNLOADS, "raspisanie-8b-update.apk");
            long id = manager.enqueue(request);
            getPreferences(MODE_PRIVATE).edit().putLong("pending_update_download", id)
                    .putLong("pending_install_download", -1L).apply();
            android.widget.Toast.makeText(this, "Загрузка обновления началась", android.widget.Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            new android.app.AlertDialog.Builder(this).setTitle("Не удалось начать загрузку")
                    .setMessage(e.getMessage() == null ? "Попробуй ещё раз позже." : e.getMessage())
                    .setPositiveButton("ОК", null).show();
        }
    }

    private void installDownloadedUpdate(long id) {
        DownloadManager manager = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
        if (manager == null) return;
        android.database.Cursor cursor = null;
        try {
            cursor = manager.query(new DownloadManager.Query().setFilterById(id));
            if (cursor == null || !cursor.moveToFirst()) return;
            int status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
            if (status != DownloadManager.STATUS_SUCCESSFUL) {
                if (status == DownloadManager.STATUS_FAILED) {
                    getPreferences(MODE_PRIVATE).edit().remove("pending_update_download").remove("pending_install_download").apply();
                    android.widget.Toast.makeText(this, "Не удалось скачать обновление", android.widget.Toast.LENGTH_LONG).show();
                }
                return;
            }
        } catch (Exception e) {
            android.widget.Toast.makeText(this, "Ошибка проверки загруженного APK", android.widget.Toast.LENGTH_LONG).show();
            return;
        } finally { if (cursor != null) cursor.close(); }

        if (android.os.Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
            getPreferences(MODE_PRIVATE).edit().putLong("pending_install_download", id).apply();
            new android.app.AlertDialog.Builder(this).setTitle("Разрешение на установку")
                    .setMessage("Разреши приложению «Расписание 8Б» устанавливать обновления. Это системное разрешение Android.")
                    .setNegativeButton("Позже", null)
                    .setPositiveButton("Разрешить", (dialog, which) -> startActivity(
                            new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                    Uri.parse("package:" + getPackageName())))).show();
            return;
        }
        try {
            Uri apk = manager.getUriForDownloadedFile(id);
            if (apk == null) throw new IllegalStateException("Файл обновления не найден");
            Intent install = new Intent(Intent.ACTION_VIEW);
            install.setDataAndType(apk, "application/vnd.android.package-archive");
            install.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(install);
            getPreferences(MODE_PRIVATE).edit().remove("pending_update_download").remove("pending_install_download").apply();
        } catch (Exception e) {
            new android.app.AlertDialog.Builder(this).setTitle("Не удалось открыть установщик")
                    .setMessage(e.getMessage() == null ? "Открой загруженное обновление ещё раз." : e.getMessage())
                    .setPositiveButton("ОК", null).show();
        }
    }

    private void registerThisDevice() {
        lastDevicePingElapsed = android.os.SystemClock.elapsedRealtime();
        SharedPreferences identity = getSharedPreferences("device_identity", MODE_PRIVATE);

        // ANDROID_ID стабилен для этого устройства и ключа подписи приложения,
        // в отличие от случайного UUID, который меняется после очистки данных.
        String androidId = android.provider.Settings.Secure.getString(
                getContentResolver(), android.provider.Settings.Secure.ANDROID_ID);
        String identitySource = androidId == null || androidId.trim().isEmpty()
                ? getPackageName() + ":" + android.os.Build.MANUFACTURER + ":" + android.os.Build.MODEL
                : getPackageName() + ":" + androidId;
        String deviceId = java.util.UUID.nameUUIDFromBytes(
                identitySource.getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();

        // Сохраняем вычисленный ID для диагностики и остальных экранов приложения.
        identity.edit().putString("device_id", deviceId).apply();

        String manufacturer = android.os.Build.MANUFACTURER == null ? "" : android.os.Build.MANUFACTURER;
        String model = android.os.Build.MODEL == null ? "" : android.os.Build.MODEL;
        String deviceName = (manufacturer + " " + model).trim();
        if (deviceName.isEmpty()) deviceName = "Android";

        SupabaseClient.registerDevice(deviceId, deviceName, manufacturer, model, versionName(),
                new SupabaseClient.Callback<org.json.JSONObject>() {
            @Override public void onSuccess(org.json.JSONObject result) {
                checkForBroadcastNotifications();
                ensureStudentProfile();
                if (result.optBoolean("banned", false) && !isFinishing()) {
                    String reason = result.optString("reason", "Доступ ограничен администратором");
                    new android.app.AlertDialog.Builder(MainActivity.this)
                            .setTitle("Доступ ограничен")
                            .setMessage(reason)
                            .setCancelable(false)
                            .setPositiveButton("Закрыть", (dialog, which) -> finish())
                            .show();
                }
            }

            @Override public void onError(String error) {
                android.util.Log.w("DeviceRegistry", "Не удалось зарегистрировать устройство: " + error);
            }
        });
    }

    private void ensureStudentProfile() {
        SharedPreferences profile = getSharedPreferences("student_profile", MODE_PRIVATE);
        String name = profile.getString("profile_name", "").trim();
        if (name.isEmpty()) {
            profileReady = false;
            if (!profileSetupShown && !isFinishing()) showRequiredNameDialog();
            return;
        }
        profileReady = true;
        String avatar = profile.getString("avatar_data", null);
        String deviceId = getSharedPreferences("device_identity", MODE_PRIVATE).getString("device_id", "");
        if (!deviceId.isEmpty()) SupabaseClient.chatSetProfile(deviceId, name, avatar,
                new SupabaseClient.Callback<org.json.JSONObject>() {
            @Override public void onSuccess(org.json.JSONObject result) { loadProfileExtras(); }
            @Override public void onError(String error) {
                android.util.Log.w("StudentProfile", "Не удалось синхронизировать профиль: " + error);
                loadProfileExtras();
            }
        });
    }

    private void showRequiredNameDialog() {
        if (profileSetupShown || isFinishing()) return;
        profileSetupShown = true;
        final EditText nameInput = new EditText(this);
        nameInput.setSingleLine(true);
        nameInput.setHint("Например, Кирилл");
        nameInput.setTextColor(white);
        nameInput.setHintTextColor(muted);
        nameInput.setPadding(dp(14), dp(12), dp(14), dp(12));
        android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(this)
                .setTitle("Как тебя зовут?")
                .setMessage("Укажи имя, которое увидят одноклассники в чате и администратор приложения.")
                .setView(nameInput)
                .setCancelable(false)
                .setPositiveButton("Продолжить", null)
                .create();
        dialog.setCanceledOnTouchOutside(false);
        dialog.setOnShowListener(v -> dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            String name = nameInput.getText().toString().trim().replaceAll("\\s+", " ");
            if (name.length() < 2 || name.length() > 24) {
                nameInput.setError("От 2 до 24 символов");
                return;
            }
            String deviceId = getSharedPreferences("device_identity", MODE_PRIVATE).getString("device_id", "");
            if (deviceId.isEmpty()) {
                nameInput.setError("Нет связи с регистрацией устройства. Попробуй ещё раз.");
                return;
            }
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setEnabled(false);
            SupabaseClient.chatSetProfile(deviceId, name, null, new SupabaseClient.Callback<org.json.JSONObject>() {
                @Override public void onSuccess(org.json.JSONObject result) {
                    if (isFinishing()) return;
                    getSharedPreferences("student_profile", MODE_PRIVATE).edit()
                            .putString("profile_name", name).remove("avatar_data").apply();
                    profileReady = true;
                    dialog.dismiss();
                    profileSetupShown = false;
                    showAvatarPrompt();
                }
                @Override public void onError(String error) {
                    if (isFinishing()) return;
                    dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                    nameInput.setError("Не удалось сохранить имя");
                    android.widget.Toast.makeText(MainActivity.this, error, android.widget.Toast.LENGTH_LONG).show();
                }
            });
        }));
        dialog.show();
    }

    private void showAvatarPrompt() {
        if (avatarUploadBlocked) { page = 0; updateNav(); showHome(false); return; }
        new android.app.AlertDialog.Builder(this)
                .setTitle("Добавить аватарку?")
                .setMessage("Можешь выбрать фотографию профиля или пропустить этот шаг.")
                .setPositiveButton("Выбрать фото", (d, w) -> {
                    Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    pick.setType("image/*");
                    pick.addCategory(Intent.CATEGORY_OPENABLE);
                    startActivityForResult(pick, PICK_CHAT_AVATAR);
                })
                .setNegativeButton("Пропустить", (d, w) -> {
                    page = 0; updateNav(); showHome(false);
                })
                .setCancelable(false)
                .show();
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != PICK_CHAT_AVATAR || resultCode != RESULT_OK || data == null || data.getData() == null) return;
        if (avatarUploadBlocked) { android.widget.Toast.makeText(this, "Для этого пользователя загрузка аватарки отключена", android.widget.Toast.LENGTH_LONG).show(); return; }
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (java.io.InputStream boundsIn = getContentResolver().openInputStream(data.getData())) {
                BitmapFactory.decodeStream(boundsIn, null, bounds);
            }
            BitmapFactory.Options decodeOptions = new BitmapFactory.Options();
            decodeOptions.inSampleSize = 1;
            while (bounds.outWidth / decodeOptions.inSampleSize > 512 || bounds.outHeight / decodeOptions.inSampleSize > 512) {
                decodeOptions.inSampleSize *= 2;
            }
            Bitmap source;
            try (java.io.InputStream imageIn = getContentResolver().openInputStream(data.getData())) {
                source = BitmapFactory.decodeStream(imageIn, null, decodeOptions);
            }
            if (source == null) throw new IllegalArgumentException("Не удалось открыть изображение");
            Bitmap scaled = Bitmap.createScaledBitmap(source, 128, 128, true);
            java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
            int quality = 65;
            do {
                bytes.reset();
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, bytes);
                quality -= 10;
            } while (bytes.size() > 14000 && quality >= 25);
            String avatar = Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP);
            String name = getSharedPreferences("student_profile", MODE_PRIVATE).getString("profile_name", "");
            String deviceId = getSharedPreferences("device_identity", MODE_PRIVATE).getString("device_id", "");
            SupabaseClient.chatSetProfile(deviceId, name, avatar, new SupabaseClient.Callback<org.json.JSONObject>() {
                @Override public void onSuccess(org.json.JSONObject result) {
                    getSharedPreferences("student_profile", MODE_PRIVATE).edit().putString("avatar_data", avatar).apply();
                    android.widget.Toast.makeText(MainActivity.this, "Аватарка сохранена", android.widget.Toast.LENGTH_SHORT).show();
                    if (page == 2) showChat(false); else if (page == 3) showProfile(false);
                }
                @Override public void onError(String error) {
                    android.widget.Toast.makeText(MainActivity.this, "Не удалось сохранить аватарку: " + error, android.widget.Toast.LENGTH_LONG).show();
                }
            });
            if (source != scaled) source.recycle();
        } catch (Exception e) {
            android.widget.Toast.makeText(this, "Не удалось загрузить изображение", android.widget.Toast.LENGTH_LONG).show();
        }
    }

    private void showChat(boolean animate) {
        if (!profileReady) return;
        handler.removeCallbacks(chatTicker);
        chatLastId = 0L;
        startContent(animate);
        LinearLayout list = screen();
        list.addView(label("ОБЩЕНИЕ КЛАССА", 10, accent, true), lp(-2, -2));
        LinearLayout.LayoutParams titleParams = lp(-2, -2);
        titleParams.topMargin = dp(8);
        list.addView(display("Чат", 36, white), titleParams);
        TextView hint = label("Пиши одноклассникам — будь вежливым.", 12, muted, false);
        LinearLayout.LayoutParams hintParams = lp(-1, -2);
        hintParams.topMargin = dp(5);
        list.addView(hint, hintParams);

        chatScroll = new android.widget.ScrollView(this);
        chatScroll.setFillViewport(false);
        chatScroll.setVerticalScrollBarEnabled(false);
        chatMessages = column();
        chatMessages.setPadding(dp(12), dp(12), dp(12), dp(12));
        chatScroll.addView(chatMessages, new android.widget.ScrollView.LayoutParams(-1, -2));
        LinearLayout.LayoutParams messagesParams = lp(-1, 0);
        messagesParams.height = dp(390);
        messagesParams.topMargin = dp(18);
        list.addView(chatScroll, messagesParams);
        chatScroll.setBackground(glassDrawable(24, surface));

        if (replyToMessageId > 0) {
            LinearLayout replyBar = row();
            replyBar.setPadding(dp(12), dp(8), dp(12), dp(8));
            replyBar.setBackground(glassDrawable(14, mix(surface, accent, .18f)));
            replyBar.addView(label("↪ Ответ на сообщение #" + replyToMessageId, 11, white, true),
                    new LinearLayout.LayoutParams(0, -2, 1));
            TextView cancelReply = label("×", 20, accent, true);
            cancelReply.setGravity(Gravity.CENTER);
            replyBar.addView(cancelReply, lp(32, 30));
            cancelReply.setOnClickListener(v -> { replyToMessageId = 0L; showChat(false); });
            LinearLayout.LayoutParams replyParams = lp(-1, -2); replyParams.topMargin = dp(10);
            list.addView(replyBar, replyParams);
        }
        LinearLayout composer = row();
        composer.setPadding(dp(8), dp(7), dp(8), dp(7));
        composer.setBackground(glassDrawable(22, surface));
        chatComposer = new EditText(this);
        chatComposer.setTextColor(white);
        chatComposer.setHintTextColor(muted);
        chatComposer.setHint("Сообщение…");
        chatComposer.setTextSize(14);
        chatComposer.setMaxLines(3);
        chatComposer.setMinLines(1);
        chatComposer.setBackgroundColor(Color.TRANSPARENT);
        chatComposer.setPadding(dp(10), dp(8), dp(8), dp(8));
        composer.addView(chatComposer, new LinearLayout.LayoutParams(0, -2, 1));
        TextView send = label("➤", 21, accent, true);
        send.setGravity(Gravity.CENTER);
        composer.addView(send, lp(44, 44));
        send.setOnClickListener(v -> sendChatMessage());
        LinearLayout.LayoutParams composerParams = lp(-1, -2);
        composerParams.topMargin = dp(12);
        list.addView(composer, composerParams);

        TextView footer = label("Не отправляй личные данные и не оскорбляй других.", 10, muted, false);
        LinearLayout.LayoutParams footerParams = lp(-1, -2);
        footerParams.topMargin = dp(8);
        list.addView(footer, footerParams);

        fetchChatMessages(true);
        handler.postDelayed(chatTicker, 4000L);
    }

    private void sendChatMessage() {
        if (chatComposer == null || !profileReady) return;
        String message = chatComposer.getText().toString().trim();
        if (message.isEmpty()) return;
        if (message.length() > 500) {
            chatComposer.setError("Максимум 500 символов");
            return;
        }
        String deviceId = getSharedPreferences("device_identity", MODE_PRIVATE).getString("device_id", "");
        chatComposer.setEnabled(false);
        SupabaseClient.chatSendMessageV2(deviceId, message, replyToMessageId, new SupabaseClient.Callback<org.json.JSONObject>() {
            @Override public void onSuccess(org.json.JSONObject result) {
                if (chatComposer == null) return;
                chatComposer.setText("");
                chatComposer.setEnabled(true);
                replyToMessageId = 0L;
                fetchChatMessages(true);
            }
            @Override public void onError(String error) {
                if (chatComposer != null) chatComposer.setEnabled(true);
                android.widget.Toast.makeText(MainActivity.this, error, android.widget.Toast.LENGTH_LONG).show();
            }
        });
    }

    private void fetchChatMessages(boolean initial) {
        if (chatFetchInProgress || !profileReady || chatMessages == null) return;
        String deviceId = getSharedPreferences("device_identity", MODE_PRIVATE).getString("device_id", "");
        if (deviceId.isEmpty()) return;
        chatFetchInProgress = true;
        long cursor = initial ? 0L : chatLastId;
        SupabaseClient.chatFetchMessagesV2(deviceId, cursor, new SupabaseClient.Callback<org.json.JSONArray>() {
            @Override public void onSuccess(org.json.JSONArray rows) {
                chatFetchInProgress = false;
                if (isFinishing() || page != 2 || chatMessages == null) return;
                if (initial) chatMessages.removeAllViews();
                else if (rows.length() > 0 && chatMessages.getChildCount() == 1
                        && chatMessages.getChildAt(0) instanceof TextView
                        && ((TextView) chatMessages.getChildAt(0)).getText().toString().startsWith("Пока сообщений нет")) {
                    chatMessages.removeViewAt(0);
                }
                for (int i = 0; i < rows.length(); i++) {
                    org.json.JSONObject item = rows.optJSONObject(i);
                    if (item == null) continue;
                    long id = item.optLong("id", 0L);
                    if (!initial && id <= chatLastId) continue;
                    addChatMessage(item);
                    if (id > chatLastId) chatLastId = id;
                }
                if (initial || rows.length() > 0) chatScroll.post(() -> chatScroll.fullScroll(View.FOCUS_DOWN));
                if (initial && rows.length() == 0) {
                    TextView empty = label("Пока сообщений нет. Начни общение первым!", 13, muted, false);
                    empty.setGravity(Gravity.CENTER);
                    chatMessages.addView(empty, lp(-1, 90));
                }
            }
            @Override public void onError(String error) {
                chatFetchInProgress = false;
                if (initial) {
                    TextView retry = label("Не удалось загрузить чат. Проверь интернет и открой вкладку снова.", 12, muted, false);
                    chatMessages.addView(retry, lp(-1, -2));
                }
            }
        });
    }

    private String formatChatTime(String timestamp) {
        if (timestamp == null || timestamp.isEmpty()) return "";
        try {
            return DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
                    .withZone(ZoneId.systemDefault())
                    .format(Instant.parse(timestamp));
        } catch (Exception ignored) {
            return timestamp.length() >= 16 ? timestamp.substring(11, 16) : timestamp;
        }
    }

    private void addChatMessage(org.json.JSONObject item) {
        LinearLayout messageRow = row(); messageRow.setGravity(Gravity.TOP);
        String avatar = item.optString("avatar_data", "");
        ImageView avatarView = new ImageView(this);
        try {
            byte[] raw = Base64.decode(avatar.isEmpty() ? UNKNOWN_AVATAR_BASE64 : avatar, Base64.DEFAULT);
            Bitmap bitmap = BitmapFactory.decodeByteArray(raw, 0, raw.length);
            if (bitmap != null) avatarView.setImageBitmap(bitmap);
        } catch (Exception ignored) {}
        avatarView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        avatarView.setBackground(oval(Color.WHITE)); avatarView.setClipToOutline(true);
        messageRow.addView(avatarView, lp(36, 36));

        LinearLayout bubble = column(); bubble.setPadding(dp(12), dp(10), dp(12), dp(10));
        bubble.setBackground(glassDrawable(18, item.optBoolean("is_pinned", false)
                ? mix(surface, Color.rgb(232,180,93), .18f) : Color.rgb(31,40,56)));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, -2, 1); bp.leftMargin = dp(9);
        int nameColor; try { nameColor=Color.parseColor(item.optString("profile_name_color","#AEC6E5")); } catch(Exception e){nameColor=accent;}
        String role=item.optString("chat_role","none");
        String roleBadge="vip".equals(role)?"VIP":("moderator".equals(role)?"МОДЕРАТОР":("admin".equals(role)?"АДМИН":""));
        String author=item.optString("profile_name","Ученик")+(roleBadge.isEmpty()?"":"  · "+roleBadge)+(item.optBoolean("is_pinned",false)?"  📌":"");
        bubble.addView(label(author,12,nameColor,true));
        String status=item.optString("profile_status","");
        if(!status.isEmpty()) { TextView st=label(status,10,muted,false); LinearLayout.LayoutParams sp=lp(-1,-2);sp.topMargin=dp(3);bubble.addView(st,sp); }
        long replyId=item.optLong("reply_to_id",0L);
        if(replyId>0){TextView rp=label("↪ "+item.optString("reply_preview","Ответ на сообщение"),10,muted,false);rp.setPadding(dp(8),dp(6),dp(8),dp(6));rp.setBackground(glassDrawable(9,alpha(accent,25)));LinearLayout.LayoutParams rpp=lp(-1,-2);rpp.topMargin=dp(6);bubble.addView(rp,rpp);}
        TextView body=label(item.optString("message",""),14,white,false);body.setMaxWidth(getResources().getDisplayMetrics().widthPixels-dp(115));body.setSingleLine(false);
        LinearLayout.LayoutParams bodyP=lp(-1,-2);bodyP.topMargin=dp(4);bubble.addView(body,bodyP);
        String time = formatChatTime(item.optString("created_at", ""));

        if(!item.isNull("edited_at")&&!item.optString("edited_at","").isEmpty())time+=" · изменено";
        TextView ts=label(time,9,muted,false);ts.setGravity(Gravity.RIGHT);LinearLayout.LayoutParams tp=lp(-1,-2);tp.topMargin=dp(3);bubble.addView(ts,tp);

        org.json.JSONArray reactions=item.optJSONArray("reactions");LinearLayout rr=row();
        String[] emojis={"👍","❤️","😂","🔥","👏","😮"};
        for(String emoji:emojis){int count=0;boolean mine=false;if(reactions!=null)for(int i=0;i<reactions.length();i++){org.json.JSONObject r=reactions.optJSONObject(i);if(r!=null&&emoji.equals(r.optString("reaction"))){count=r.optInt("count",0);mine=r.optBoolean("mine",false);break;}}
            final long mid=item.optLong("id",0L);TextView react=label(emoji+(count>0?" "+count:""),10,mine?accent:muted,mine);react.setPadding(dp(6),dp(5),dp(6),dp(5));react.setBackground(glassDrawable(10,mine?alpha(accent,45):alpha(white,12)));LinearLayout.LayoutParams rp=lp(-2,-2);rp.rightMargin=dp(4);rr.addView(react,rp);react.setOnClickListener(v->toggleChatReaction(mid,emoji));}
        LinearLayout.LayoutParams rlp=lp(-1,-2);rlp.topMargin=dp(1);bubble.addView(rr,rlp);

        LinearLayout actions=row();
        addChatAction(actions,"Ответить",()->{replyToMessageId=item.optLong("id",0L);showChat(false);if(chatComposer!=null)chatComposer.requestFocus();});
        String ownId=getSharedPreferences("device_identity",MODE_PRIVATE).getString("device_id","");
        boolean mine=item.optString("device_id","").equals(ownId);
        boolean deleted=!item.isNull("deleted_at")&&!item.optString("deleted_at","").isEmpty();
        if(mine&&!deleted){addChatAction(actions,"Изменить",()->editChatMessage(item));addChatAction(actions,"Удалить",()->deleteChatMessage(item.optLong("id",0L)));}
        addChatAction(actions,item.optBoolean("is_pinned",false)?"Открепить":"Закрепить",()->pinChatMessage(item.optLong("id",0L),item.optBoolean("is_pinned",false)));
        LinearLayout.LayoutParams ap=lp(-1,-2);ap.topMargin=dp(1);bubble.addView(actions,ap);
        messageRow.addView(bubble,bp);LinearLayout.LayoutParams rowP=lp(-1,-2);rowP.topMargin=dp(6);chatMessages.addView(messageRow,rowP);
    }

    private void addChatAction(LinearLayout parent,String title,Runnable action){
        TextView b=label(title,10,muted,true);b.setPadding(dp(7),dp(6),dp(7),dp(6));b.setBackground(glassDrawable(9,alpha(white,15)));
        LinearLayout.LayoutParams p=lp(-2,-2);p.rightMargin=dp(5);parent.addView(b,p);b.setOnClickListener(v->action.run());
    }
    private void toggleChatReaction(long id,String reaction){
        String deviceId=getSharedPreferences("device_identity",MODE_PRIVATE).getString("device_id","");
        SupabaseClient.chatToggleReaction(deviceId,id,reaction,new SupabaseClient.Callback<org.json.JSONObject>(){
            @Override public void onSuccess(org.json.JSONObject v){fetchChatMessages(true);}
            @Override public void onError(String e){toastChatError(e);}
        });
    }
    private void editChatMessage(org.json.JSONObject item){
        EditText input=new EditText(this);input.setText(item.optString("message",""));input.setTextColor(white);input.setHintTextColor(muted);
        new android.app.AlertDialog.Builder(this).setTitle("Изменить сообщение").setView(input).setNegativeButton("Отмена",null)
            .setPositiveButton("Сохранить",(d,w)->{String value=input.getText().toString().trim();if(value.isEmpty()||value.length()>500){toastChatError("От 1 до 500 символов");return;}
                String id=getSharedPreferences("device_identity",MODE_PRIVATE).getString("device_id","");
                SupabaseClient.chatEditMessage(id,item.optLong("id",0L),value,new SupabaseClient.Callback<org.json.JSONObject>(){
                    @Override public void onSuccess(org.json.JSONObject v){fetchChatMessages(true);}
                    @Override public void onError(String e){toastChatError(e);}
                });}).show();
    }
    private void deleteChatMessage(long messageId){
        new android.app.AlertDialog.Builder(this).setTitle("Удалить сообщение?").setMessage("Сообщение будет заменено отметкой об удалении.")
            .setNegativeButton("Отмена",null).setPositiveButton("Удалить",(d,w)->{
                String id=getSharedPreferences("device_identity",MODE_PRIVATE).getString("device_id","");
                SupabaseClient.chatDeleteMessage(id,messageId,new SupabaseClient.Callback<org.json.JSONObject>(){
                    @Override public void onSuccess(org.json.JSONObject v){fetchChatMessages(true);}
                    @Override public void onError(String e){toastChatError(e);}
                });}).show();
    }
    private void pinChatMessage(long messageId,boolean currentlyPinned){
        if(chatAdminPin.isEmpty()){
            EditText pin=new EditText(this);pin.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD);
            new android.app.AlertDialog.Builder(this).setTitle("PIN администратора").setView(pin).setNegativeButton("Отмена",null)
                .setPositiveButton("Продолжить",(d,w)->{String value=pin.getText().toString();SupabaseClient.validateAdminPin(value,new SupabaseClient.Callback<Boolean>(){
                    @Override public void onSuccess(Boolean valid){if(!Boolean.TRUE.equals(valid)){toastChatError("Неверный PIN");return;}chatAdminPin=value;getSharedPreferences("chat_admin",MODE_PRIVATE).edit().putString("pin",value).apply();applyChatPin(messageId,!currentlyPinned);}
                    @Override public void onError(String e){toastChatError(e);}
                });}).show();
        }else applyChatPin(messageId,!currentlyPinned);
    }
    private void applyChatPin(long id,boolean pinned){
        SupabaseClient.adminPinChatMessage(chatAdminPin,id,pinned,new SupabaseClient.Callback<org.json.JSONObject>(){
            @Override public void onSuccess(org.json.JSONObject v){fetchChatMessages(true);}
            @Override public void onError(String e){chatAdminPin="";getSharedPreferences("chat_admin",MODE_PRIVATE).edit().remove("pin").apply();toastChatError(e);}
        });
    }
    private void toastChatError(String error){android.widget.Toast.makeText(this,error,android.widget.Toast.LENGTH_LONG).show();}

    private void loadProfileExtras(){
        String id=getSharedPreferences("device_identity",MODE_PRIVATE).getString("device_id","");
        if(id.isEmpty())return;
        chatAdminPin=getSharedPreferences("chat_admin",MODE_PRIVATE).getString("pin","");
        SupabaseClient.deviceGetProfile(id,new SupabaseClient.Callback<org.json.JSONObject>(){
            @Override public void onSuccess(org.json.JSONObject p){
                avatarUploadBlocked=p.optBoolean("avatar_upload_blocked",false);
                profileNameColor=p.optString("profile_name_color","#AEC6E5");
                profileFrame=p.optString("profile_frame","none");profileStatus=p.optString("profile_status","");
                if(page==3)showProfile(false);
            }
            @Override public void onError(String e){android.util.Log.w("Profile",e);}
        });
        SupabaseClient.deviceGetAchievements(id,new SupabaseClient.Callback<org.json.JSONArray>(){
            @Override public void onSuccess(org.json.JSONArray rows){achievementRows=rows;}
            @Override public void onError(String e){achievementRows=new org.json.JSONArray();}
        });
    }
    private void showAchievementsDialog(){
        String id=getSharedPreferences("device_identity",MODE_PRIVATE).getString("device_id","");
        SupabaseClient.deviceGetAchievements(id,new SupabaseClient.Callback<org.json.JSONArray>(){
            @Override public void onSuccess(org.json.JSONArray rows){
                achievementRows=rows;int points=0,earned=0;
                for(int i=0;i<rows.length();i++){org.json.JSONObject a=rows.optJSONObject(i);if(a!=null&&a.optBoolean("earned",false)){points+=a.optInt("points",0);earned++;}}
                int level=1+points/10;LinearLayout list=column();list.setPadding(dp(16),dp(10),dp(16),dp(10));
                list.addView(label("Уровень "+level+" · "+points+" очков · "+earned+" достижений",16,accent,true),lp(-1,-2));
                for(int i=0;i<rows.length();i++){org.json.JSONObject a=rows.optJSONObject(i);if(a==null)continue;LinearLayout item=row();item.setPadding(0,dp(10),0,dp(10));
                    item.addView(label(a.optString("icon","★"),22,white,true),lp(40,40));LinearLayout txt=column();
                    txt.addView(label(a.optString("title","Достижение"),14,white,true));txt.addView(label(a.optString("description",""),11,muted,false),lp(-1,-2));
                    txt.addView(label(a.optBoolean("earned",false)?"Получено":"Прогресс: "+a.optInt("progress",0)+"/"+a.optInt("target",1),10,accent,false),lp(-1,-2));
                    item.addView(txt,new LinearLayout.LayoutParams(0,-2,1));list.addView(item,lp(-1,-2));}
                ScrollView scroll=new ScrollView(MainActivity.this);scroll.addView(list);
                new android.app.AlertDialog.Builder(MainActivity.this).setTitle("Достижения и уровни").setView(scroll).setPositiveButton("Закрыть",null).show();
            }
            @Override public void onError(String e){toastChatError(e);}
        });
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
                ScheduleWidgetProvider.refreshAll(MainActivity.this);
                if(page==0)showHome(false);else if(page==1)showWeek(false);
            }
            @Override public void onError(String error){}
        });
    }
    private void requestNotificationPermissionIfNeeded() {
        if (android.os.Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            SharedPreferences np=getSharedPreferences("notifications",MODE_PRIVATE);
            if(!np.getBoolean("permission_requested",false)){
                np.edit().putBoolean("permission_requested",true).apply();
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},7401);
            }
        }
    }

    private void checkForBroadcastNotifications() {
        SharedPreferences np=getSharedPreferences("notifications",MODE_PRIVATE);
        String deviceId=getSharedPreferences("device_identity",MODE_PRIVATE).getString("device_id","");
        if(deviceId==null||deviceId.isEmpty()||notificationFetchInProgress)return;
        long cursor=np.getLong("last_id",0L);
        notificationFetchInProgress=true;
        SupabaseClient.fetchDeviceNotifications(deviceId,cursor,new SupabaseClient.Callback<org.json.JSONArray>(){
            @Override public void onSuccess(org.json.JSONArray rows) {
                notificationFetchInProgress=false;
                if(isFinishing()||rows==null||rows.length()==0)return;
                if(android.os.Build.VERSION.SDK_INT>=33
                        &&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                        !=android.content.pm.PackageManager.PERMISSION_GRANTED)return;
                String channel="class_announcements";
                if(android.os.Build.VERSION.SDK_INT>=26){
                    android.app.NotificationManager nm=(android.app.NotificationManager)getSystemService(NOTIFICATION_SERVICE);
                    if(nm!=null)nm.createNotificationChannel(new android.app.NotificationChannel(
                            channel,"Объявления класса",android.app.NotificationManager.IMPORTANCE_DEFAULT));
                }
                android.app.NotificationManager nm=(android.app.NotificationManager)getSystemService(NOTIFICATION_SERVICE);
                if(nm==null)return;
                long newest=cursor;
                for(int i=0;i<rows.length();i++){
                    org.json.JSONObject item=rows.optJSONObject(i);if(item==null)continue;
                    long id=item.optLong("id",0L);
                    if(id<=cursor)continue;
                    String title=item.optString("title","Расписание 8Б");
                    String message=item.optString("message","");
                    android.app.Notification.Builder builder=android.os.Build.VERSION.SDK_INT>=26
                            ?new android.app.Notification.Builder(MainActivity.this,channel)
                            :new android.app.Notification.Builder(MainActivity.this);
                    android.app.Notification notification=builder.setSmallIcon(R.mipmap.ic_launcher)
                            .setContentTitle(title).setContentText(message)
                            .setStyle(new android.app.Notification.BigTextStyle().bigText(message))
                            .setAutoCancel(true).build();
                    nm.notify((int)(id%Integer.MAX_VALUE),notification);
                    if(id>newest)newest=id;
                }
                if(newest>cursor)np.edit().putLong("last_id",newest).apply();
            }
            @Override public void onError(String error) {
                notificationFetchInProgress=false;
                android.util.Log.w("Announcements","Не удалось получить уведомления: "+error);
            }
        });
    }

    @Override protected void onResume() {
        super.onResume();
        requestNotificationPermissionIfNeeded();
        checkForBroadcastNotifications();
        syncScheduleFromCloud();
        handler.removeCallbacks(ticker);
        handler.post(ticker);
        long pendingDownload = getPreferences(MODE_PRIVATE).getLong("pending_update_download", -1L);
        long pending = getPreferences(MODE_PRIVATE).getLong("pending_install_download", -1L);
        if (pending == -1L && pendingDownload != -1L) {
            DownloadManager manager = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            if (manager != null) {
                try (android.database.Cursor cursor = manager.query(new DownloadManager.Query().setFilterById(pendingDownload))) {
                    if (cursor != null && cursor.moveToFirst()
                            && cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)) == DownloadManager.STATUS_SUCCESSFUL) {
                        pending = pendingDownload;
                        getPreferences(MODE_PRIVATE).edit().putLong("pending_install_download", pending).apply();
                    }
                } catch (Exception ignored) {}
            }
        }
        if (pending != -1L && (android.os.Build.VERSION.SDK_INT < 26 || getPackageManager().canRequestPackageInstalls())) {
            installDownloadedUpdate(pending);
        }
    }

    @Override protected void onDestroy() {
        if (updateReceiver != null) {
            try { unregisterReceiver(updateReceiver); } catch (Exception ignored) {}
        }
        super.onDestroy();
    }

    @Override protected void onPause(){
        handler.removeCallbacks(ticker);
        handler.removeCallbacks(chatTicker);
        super.onPause();
    }
}