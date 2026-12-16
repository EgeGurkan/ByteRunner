package com.brouken.runner.xiaomi;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final String PREFS = "runner_xiaomi_prefs";
    private static final String KEY_MODE = "mode";
    private static final String KEY_DELAY_MS = "delay_ms";
    private static final String KEY_LANG = "lang";
    private static final String KEY_THEME = "theme";

    private static final int THEME_SYSTEM = 0;
    private static final int THEME_LIGHT = 1;
    private static final int THEME_DARK = 2;
    private static final int THEME_OLED = 3;

    private SharedPreferences prefs;
    private int selectedMode = WakeService.MODE_SLEEPING_OR_STOPPED;
    private int selectedDelayMs = 2000;
    private String selectedLang = "tr";
    private int selectedTheme = THEME_SYSTEM;

    // Palette
    private int bgTop, bgBottom, cardBg, cardBorder, innerBg, innerBorder;
    private int textPrimary, textSecondary, statusTextColor;
    private int segTrackBg, segTrackBorder;
    private int selectedCardBg, okBg, okBorder, okText, warnBg, warnBorder, warnText;
    private int pillBg, pillBorder, pillText;
    private boolean isLightResolved;

    // Views
    private ScrollView scroll;
    private TextView titleView, subtitleView;
    private TextView themeBtn, langBtn;
    private LinearLayout tile1, tile2;
    private TextView sleepingCountText, sleepingLabelText;
    private TextView targetCountText, targetLabelText;
    private LinearLayout statusCard;
    private TextView statusText;
    private LinearLayout permCard;
    private TextView overlayStatusText;
    private Button overlayPermBtn;
    private LinearLayout modeCard;
    private TextView modeSectionTitle;
    private LinearLayout modeSleepingCard, modeAllCard;
    private TextView modeSleepingDot, modeSleepingTitle, modeSleepingDesc;
    private TextView modeAllDot, modeAllTitle, modeAllDesc;
    private LinearLayout delayCard, segRow;
    private TextView delaySectionTitle;
    private TextView delay1Btn, delay2Btn, delay3Btn;
    private Button startStopBtn;

    private final BroadcastReceiver progressReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String msg = intent.getStringExtra(WakeService.EXTRA_STATUS);
            boolean running = intent.getBooleanExtra(WakeService.EXTRA_RUNNING, false);
            updateStatusBanner(msg, running);
            updateButtonState(running);
            if (!running) {
                refreshCounts();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

        if (Build.VERSION.SDK_INT >= 33) {
            try {
                if (checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0) {
                    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 100);
                }
            } catch (Throwable ignored) {}
        }

        loadPrefs();
        buildUi();
        applyAllVisuals();
        refreshCounts();
    }

    @Override
    protected void onResume() {
        super.onResume();
        IntentFilter filter = new IntentFilter(WakeService.ACTION_PROGRESS);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(progressReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(progressReceiver, filter);
        }
        updateButtonState(WakeService.isRunning);
        updateStatusBanner(WakeService.lastStatus, WakeService.isRunning);
        applyAllVisuals();
        refreshCounts();
    }

    @Override
    protected void onPause() {
        super.onPause();
        try {
            unregisterReceiver(progressReceiver);
        } catch (Throwable ignored) {}
    }

    private boolean isEn() {
        return "en".equals(selectedLang);
    }

    private void resolvePalette() {
        int resolved = selectedTheme;
        if (resolved == THEME_SYSTEM) {
            int nightMode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
            resolved = (nightMode == Configuration.UI_MODE_NIGHT_YES) ? THEME_DARK : THEME_LIGHT;
        }
        isLightResolved = (resolved == THEME_LIGHT);

        if (resolved == THEME_LIGHT) {
            bgTop = Color.parseColor("#F4F4F6");
            bgBottom = Color.parseColor("#EAECEF");
            cardBg = Color.parseColor("#FFFFFF");
            cardBorder = Color.parseColor("#DCDFE4");
            innerBg = Color.parseColor("#F7F7F9");
            innerBorder = Color.parseColor("#E1E4E8");
            textPrimary = Color.parseColor("#111215");
            textSecondary = Color.parseColor("#5F636B");
            statusTextColor = Color.parseColor("#C81E2B");
            segTrackBg = Color.parseColor("#ECEEF1");
            segTrackBorder = Color.parseColor("#D8DCE2");
            selectedCardBg = Color.parseColor("#FDF2F3");
            okBg = Color.parseColor("#ECFDF5");
            okBorder = Color.parseColor("#A7F3D0");
            okText = Color.parseColor("#047857");
            warnBg = Color.parseColor("#FEF2F2");
            warnBorder = Color.parseColor("#FECACA");
            warnText = Color.parseColor("#B91C1C");
            pillBg = Color.parseColor("#FFFFFF");
            pillBorder = Color.parseColor("#CFD4DC");
            pillText = Color.parseColor("#18191D");
        } else if (resolved == THEME_OLED) {
            bgTop = Color.parseColor("#000000");
            bgBottom = Color.parseColor("#000000");
            cardBg = Color.parseColor("#0B0B0D");
            cardBorder = Color.parseColor("#232327");
            innerBg = Color.parseColor("#000000");
            innerBorder = Color.parseColor("#1E1E22");
            textPrimary = Color.parseColor("#FFFFFF");
            textSecondary = Color.parseColor("#8E9199");
            statusTextColor = Color.parseColor("#F87171");
            segTrackBg = Color.parseColor("#000000");
            segTrackBorder = Color.parseColor("#232327");
            selectedCardBg = Color.parseColor("#1E0A0C");
            okBg = Color.parseColor("#071812");
            okBorder = Color.parseColor("#143D2E");
            okText = Color.parseColor("#34D399");
            warnBg = Color.parseColor("#1E090B");
            warnBorder = Color.parseColor("#5C181F");
            warnText = Color.parseColor("#F87171");
            pillBg = Color.parseColor("#111114");
            pillBorder = Color.parseColor("#2B2B31");
            pillText = Color.parseColor("#E6E6EA");
        } else {
            // Dark (Charcoal Gray & Black)
            bgTop = Color.parseColor("#101114");
            bgBottom = Color.parseColor("#17181C");
            cardBg = Color.parseColor("#1C1D22");
            cardBorder = Color.parseColor("#2C2E35");
            innerBg = Color.parseColor("#141519");
            innerBorder = Color.parseColor("#26282E");
            textPrimary = Color.parseColor("#F5F5F7");
            textSecondary = Color.parseColor("#9497A1");
            statusTextColor = Color.parseColor("#F87171");
            segTrackBg = Color.parseColor("#121317");
            segTrackBorder = Color.parseColor("#26282E");
            selectedCardBg = Color.parseColor("#261215");
            okBg = Color.parseColor("#11211B");
            okBorder = Color.parseColor("#1E4637");
            okText = Color.parseColor("#34D399");
            warnBg = Color.parseColor("#261114");
            warnBorder = Color.parseColor("#5E1C24");
            warnText = Color.parseColor("#F87171");
            pillBg = Color.parseColor("#22242A");
            pillBorder = Color.parseColor("#343740");
            pillText = Color.parseColor("#E6E6EA");
        }
    }

    private void buildUi() {
        float d = getResources().getDisplayMetrics().density;
        int p20 = (int) (20 * d);
        int p16 = (int) (16 * d);
        int p12 = (int) (12 * d);
        int p8 = (int) (8 * d);

        scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(p20, (int) (42 * d), p20, (int) (28 * d));
        scroll.addView(root);

        // Top Header Row: [Icon + Title] ... [Theme Pill] [Lang Pill]
        LinearLayout headerRow = new LinearLayout(this);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams headerLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        headerLp.bottomMargin = p16;
        headerRow.setLayoutParams(headerLp);

        TextView iconBadge = new TextView(this);
        iconBadge.setText("▶");
        iconBadge.setTextColor(Color.WHITE);
        iconBadge.setTextSize(17);
        iconBadge.setGravity(Gravity.CENTER);
        GradientDrawable badgeBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{Color.parseColor("#EF233C"), Color.parseColor("#B91C1C")}
        );
        badgeBg.setCornerRadius(13 * d);
        iconBadge.setBackground(badgeBg);
        LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams((int) (42 * d), (int) (42 * d));
        badgeLp.rightMargin = p12;
        iconBadge.setLayoutParams(badgeLp);
        headerRow.addView(iconBadge);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        titleView = new TextView(this);
        titleView.setText("Byte Runner");
        titleView.setTextSize(21);
        titleView.setTypeface(null, Typeface.BOLD);
        titleCol.addView(titleView);

        subtitleView = new TextView(this);
        subtitleView.setTextSize(12);
        titleCol.addView(subtitleView);
        headerRow.addView(titleCol);

        // Theme + Language pills
        themeBtn = makeHeaderPill(d);
        LinearLayout.LayoutParams themeLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        themeLp.rightMargin = (int) (6 * d);
        themeBtn.setLayoutParams(themeLp);
        themeBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedTheme = (selectedTheme + 1) % 4;
                savePrefs();
                applyAllVisuals();
            }
        });
        headerRow.addView(themeBtn);

        langBtn = makeHeaderPill(d);
        langBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedLang = isEn() ? "tr" : "en";
                savePrefs();
                applyAllVisuals();
            }
        });
        headerRow.addView(langBtn);

        root.addView(headerRow);

        // Stats Row
        LinearLayout statsRow = new LinearLayout(this);
        statsRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams statsLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        statsLp.bottomMargin = p12;
        statsRow.setLayoutParams(statsLp);

        sleepingCountText = new TextView(this);
        sleepingLabelText = new TextView(this);
        targetCountText = new TextView(this);
        targetLabelText = new TextView(this);

        tile1 = makeStatTile(d, sleepingCountText, sleepingLabelText, "#EF233C");
        LinearLayout.LayoutParams t1Lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        t1Lp.rightMargin = p8 / 2;
        tile1.setLayoutParams(t1Lp);

        tile2 = makeStatTile(d, targetCountText, targetLabelText, "#9CA3AF");
        LinearLayout.LayoutParams t2Lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        t2Lp.leftMargin = p8 / 2;
        tile2.setLayoutParams(t2Lp);

        statsRow.addView(tile1);
        statsRow.addView(tile2);
        root.addView(statsRow);

        // Dynamic Status Card (hidden when idle - no "Hazır." text!)
        statusCard = makeCardContainer(d);
        statusCard.setPadding(p16, p12, p16, p12);
        statusText = new TextView(this);
        statusText.setTextSize(13.5f);
        statusCard.addView(statusText);
        statusCard.setVisibility(View.GONE);
        root.addView(statusCard);

        // Permission Card
        permCard = makeCardContainer(d);
        overlayStatusText = new TextView(this);
        overlayStatusText.setTextSize(13);
        permCard.addView(overlayStatusText);

        overlayPermBtn = makePrimaryButton(d, "#E51A2E", "#B91C1C");
        LinearLayout.LayoutParams permBtnLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        permBtnLp.topMargin = p12;
        overlayPermBtn.setLayoutParams(permBtnLp);
        overlayPermBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openOverlayPermissionSettings();
            }
        });
        permCard.addView(overlayPermBtn);
        root.addView(permCard);

        // Mode Selection Card
        modeCard = makeCardContainer(d);
        modeSectionTitle = makeSectionTitle(d);
        modeCard.addView(modeSectionTitle);

        modeSleepingDot = new TextView(this);
        modeSleepingTitle = new TextView(this);
        modeSleepingDesc = new TextView(this);
        modeSleepingCard = makeSelectableOption(d, modeSleepingDot, modeSleepingTitle, modeSleepingDesc);
        modeSleepingCard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedMode = WakeService.MODE_SLEEPING_OR_STOPPED;
                savePrefs();
                updateModeUi();
                refreshCounts();
            }
        });
        modeCard.addView(modeSleepingCard);

        modeAllDot = new TextView(this);
        modeAllTitle = new TextView(this);
        modeAllDesc = new TextView(this);
        modeAllCard = makeSelectableOption(d, modeAllDot, modeAllTitle, modeAllDesc);
        modeAllCard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedMode = WakeService.MODE_ALL_USER_APPS;
                savePrefs();
                updateModeUi();
                refreshCounts();
            }
        });
        modeCard.addView(modeAllCard);
        root.addView(modeCard);

        // Delay Selector Card
        delayCard = makeCardContainer(d);
        delaySectionTitle = makeSectionTitle(d);
        delayCard.addView(delaySectionTitle);

        segRow = new LinearLayout(this);
        segRow.setOrientation(LinearLayout.HORIZONTAL);
        int segPad = (int) (4 * d);
        segRow.setPadding(segPad, segPad, segPad, segPad);

        delay1Btn = makeSegmentButton(d, 1000);
        delay2Btn = makeSegmentButton(d, 2000);
        delay3Btn = makeSegmentButton(d, 3000);

        segRow.addView(delay1Btn);
        segRow.addView(delay2Btn);
        segRow.addView(delay3Btn);
        delayCard.addView(segRow);
        root.addView(delayCard);

        // Start / Stop CTA
        startStopBtn = makePrimaryButton(d, "#E51A2E", "#B91C1C");
        LinearLayout.LayoutParams ctaLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (int) (54 * d)
        );
        ctaLp.topMargin = (int) (6 * d);
        startStopBtn.setLayoutParams(ctaLp);
        startStopBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (WakeService.isRunning) {
                    Intent stop = new Intent(MainActivity.this, WakeService.class);
                    stop.setAction(WakeService.ACTION_STOP);
                    stop.putExtra(WakeService.EXTRA_LANG, selectedLang);
                    startService(stop);
                } else if (!hasOverlayPermission()) {
                    Toast.makeText(
                            MainActivity.this,
                            isEn() ? "Please allow 'Display over other apps' first." : "Önce 'Diğer uygulamaların üzerinde göster' iznini açın.",
                            Toast.LENGTH_LONG
                    ).show();
                    openOverlayPermissionSettings();
                } else {
                    startWakeService();
                }
            }
        });
        root.addView(startStopBtn);

        setContentView(scroll);
    }

    private void applyAllVisuals() {
        resolvePalette();
        float d = getResources().getDisplayMetrics().density;

        // System bars
        try {
            Window w = getWindow();
            w.setStatusBarColor(bgTop);
            w.setNavigationBarColor(bgBottom);
            View decor = w.getDecorView();
            int flags = decor.getSystemUiVisibility();
            if (isLightResolved) {
                if (Build.VERSION.SDK_INT >= 23) flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (Build.VERSION.SDK_INT >= 26) flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            } else {
                if (Build.VERSION.SDK_INT >= 23) flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (Build.VERSION.SDK_INT >= 26) flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            decor.setSystemUiVisibility(flags);
        } catch (Throwable ignored) {}

        // Page background
        GradientDrawable pageBg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{bgTop, bgBottom}
        );
        scroll.setBackground(pageBg);

        // Header texts & pills
        titleView.setTextColor(textPrimary);
        subtitleView.setTextColor(textSecondary);
        subtitleView.setText(isEn() ? "Wake Apps & Store" : "Uygulama ve Store'u Uyandır");

        stylePill(themeBtn, d);
        stylePill(langBtn, d);
        themeBtn.setText(getThemeLabel());
        langBtn.setText(isEn() ? "EN" : "TR");

        // Stat tiles
        styleCard(tile1, cardBg, cardBorder, 16, d);
        styleCard(tile2, cardBg, cardBorder, 16, d);
        sleepingLabelText.setTextColor(textSecondary);
        targetLabelText.setTextColor(textSecondary);
        sleepingLabelText.setText(isEn() ? "Sleeping / Stopped" : "Uyuyan / Durdurulmuş");
        targetLabelText.setText(isEn() ? "Apps to Open" : "Açılacak Uygulama");

        // Status card
        styleCard(statusCard, cardBg, cardBorder, 14, d);
        statusText.setTextColor(statusTextColor);

        // Permission card
        refreshOverlayPermissionUi();

        // Mode card
        styleCard(modeCard, cardBg, cardBorder, 18, d);
        modeSectionTitle.setTextColor(textSecondary);
        modeSectionTitle.setText(isEn() ? "Scan Mode" : "Tarama Modu");
        modeSleepingTitle.setText(isEn() ? "Sleeping / Stopped Apps" : "Uyuyan / Durdurulmuş Uygulamalar");
        modeSleepingDesc.setText(isEn()
                ? "Opens only apps put to sleep or stopped by the system."
                : "Sadece sistemin uyuttuğu veya durdurduğu uygulamaları açar.");
        modeAllTitle.setText(isEn() ? "All User Apps" : "Tüm Kullanıcı Uygulamaları");
        modeAllDesc.setText(isEn()
                ? "Opens all apps one by one."
                : "Tüm Uygulamaları sırayla açar.");
        modeSleepingTitle.setTextColor(textPrimary);
        modeSleepingDesc.setTextColor(textSecondary);
        modeAllTitle.setTextColor(textPrimary);
        modeAllDesc.setTextColor(textSecondary);
        updateModeUi();

        // Delay card
        styleCard(delayCard, cardBg, cardBorder, 18, d);
        delaySectionTitle.setTextColor(textSecondary);
        delaySectionTitle.setText(isEn() ? "Delay Per App" : "Uygulama Başına Bekleme Süresi");
        styleCard(segRow, segTrackBg, segTrackBorder, 14, d);
        delay1Btn.setText(isEn() ? "1s" : "1 sn");
        delay2Btn.setText(isEn() ? "2s" : "2 sn");
        delay3Btn.setText(isEn() ? "3s" : "3 sn");
        updateDelayUi();

        // CTA button
        updateButtonState(WakeService.isRunning);
    }

    private String getThemeLabel() {
        switch (selectedTheme) {
            case THEME_LIGHT: return isEn() ? "☀ Light" : "☀ Açık";
            case THEME_DARK: return isEn() ? "☾ Dark" : "☾ Koyu";
            case THEME_OLED: return "● OLED";
            default: return isEn() ? "◐ Auto" : "◐ Sistem";
        }
    }

    private void updateStatusBanner(String msg, boolean running) {
        if (statusCard == null || statusText == null) return;
        if (running || (msg != null && !msg.isEmpty())) {
            statusText.setText(msg != null ? msg : "");
            statusCard.setVisibility(View.VISIBLE);
        } else {
            statusCard.setVisibility(View.GONE);
        }
    }

    private TextView makeHeaderPill(float d) {
        TextView tv = new TextView(this);
        tv.setTextSize(12);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setGravity(Gravity.CENTER);
        int ph = (int) (10 * d);
        int pv = (int) (6 * d);
        tv.setPadding(ph, pv, ph, pv);
        return tv;
    }

    private void stylePill(TextView tv, float d) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(pillBg);
        bg.setCornerRadius(12 * d);
        bg.setStroke((int) (1 * d), pillBorder);
        tv.setBackground(bg);
        tv.setTextColor(pillText);
    }

    private LinearLayout makeStatTile(float d, TextView countView, TextView lbl, String accentHex) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        int p = (int) (14 * d);
        tile.setPadding(p, p, p, p);

        countView.setText("0");
        countView.setTextSize(28);
        countView.setTypeface(null, Typeface.BOLD);
        countView.setTextColor(Color.parseColor(accentHex));
        tile.addView(countView);

        lbl.setTextSize(12);
        lbl.setPadding(0, (int) (2 * d), 0, 0);
        tile.addView(lbl);
        return tile;
    }

    private LinearLayout makeSelectableOption(float d, TextView dotView, TextView tvTitle, TextView tvDesc) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int p = (int) (12 * d);
        row.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.bottomMargin = (int) (8 * d);
        row.setLayoutParams(lp);

        dotView.setTextSize(15);
        dotView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams((int) (26 * d), (int) (26 * d));
        dotLp.rightMargin = (int) (10 * d);
        dotView.setLayoutParams(dotLp);
        row.addView(dotView);

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);

        tvTitle.setTextSize(14);
        tvTitle.setTypeface(null, Typeface.BOLD);
        textCol.addView(tvTitle);

        tvDesc.setTextSize(12);
        tvDesc.setPadding(0, (int) (2 * d), 0, 0);
        textCol.addView(tvDesc);

        row.addView(textCol);
        return row;
    }

    private TextView makeSegmentButton(float d, final int delayVal) {
        TextView tv = new TextView(this);
        tv.setTextSize(14);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setGravity(Gravity.CENTER);
        int pv = (int) (11 * d);
        tv.setPadding(0, pv, 0, pv);
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        tv.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedDelayMs = delayVal;
                savePrefs();
                updateDelayUi();
            }
        });
        return tv;
    }

    private void updateModeUi() {
        float d = getResources().getDisplayMetrics().density;
        boolean sleepingSelected = (selectedMode == WakeService.MODE_SLEEPING_OR_STOPPED);
        styleOptionRow(modeSleepingCard, modeSleepingDot, sleepingSelected, d);
        styleOptionRow(modeAllCard, modeAllDot, !sleepingSelected, d);
    }

    private void styleOptionRow(LinearLayout row, TextView dot, boolean selected, float d) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(12 * d);
        if (selected) {
            bg.setColor(selectedCardBg);
            bg.setStroke((int) (1.5f * d), Color.parseColor("#E51A2E"));
            dot.setText("●");
            dot.setTextColor(Color.parseColor("#E51A2E"));
        } else {
            bg.setColor(innerBg);
            bg.setStroke((int) (1 * d), innerBorder);
            dot.setText("○");
            dot.setTextColor(textSecondary);
        }
        row.setBackground(bg);
    }

    private void updateDelayUi() {
        float d = getResources().getDisplayMetrics().density;
        styleSegment(delay1Btn, selectedDelayMs == 1000, d);
        styleSegment(delay2Btn, selectedDelayMs == 2000, d);
        styleSegment(delay3Btn, selectedDelayMs == 3000, d);
    }

    private void styleSegment(TextView tv, boolean selected, float d) {
        if (selected) {
            GradientDrawable bg = new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    new int[]{Color.parseColor("#E51A2E"), Color.parseColor("#B91C1C")}
            );
            bg.setCornerRadius(10 * d);
            tv.setBackground(bg);
            tv.setTextColor(Color.WHITE);
        } else {
            tv.setBackground(null);
            tv.setTextColor(textSecondary);
        }
    }

    private boolean hasOverlayPermission() {
        return Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(this);
    }

    private void refreshOverlayPermissionUi() {
        if (overlayStatusText == null || overlayPermBtn == null || permCard == null) return;
        float d = getResources().getDisplayMetrics().density;
        if (hasOverlayPermission()) {
            overlayStatusText.setText(isEn()
                    ? "✓ Background app launch permission active"
                    : "✓ Arka planda uygulama açma izni aktif");
            overlayStatusText.setTextColor(okText);
            overlayPermBtn.setVisibility(View.GONE);
            styleCard(permCard, okBg, okBorder, 14, d);
        } else {
            overlayStatusText.setText(isEn()
                    ? "'Display over other apps' permission is required to open apps sequentially."
                    : "Arka planda sırayla uygulama açabilmek için 'Diğer uygulamaların üzerinde göster' izni gerekir.");
            overlayStatusText.setTextColor(warnText);
            overlayPermBtn.setText(isEn() ? "Grant Overlay Permission" : "Üstte Gösterme İzni Ver");
            overlayPermBtn.setVisibility(View.VISIBLE);
            styleCard(permCard, warnBg, warnBorder, 14, d);
        }
    }

    private void openOverlayPermissionSettings() {
        try {
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } catch (Throwable e) {
            try {
                Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()));
                startActivity(i);
            } catch (Throwable ignored) {
                Toast.makeText(this, isEn() ? "Could not open settings." : "Ayarlar açılamadı.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void startWakeService() {
        savePrefs();
        Intent i = new Intent(this, WakeService.class);
        i.setAction(WakeService.ACTION_START);
        i.putExtra(WakeService.EXTRA_MODE, selectedMode);
        i.putExtra(WakeService.EXTRA_DELAY_MS, selectedDelayMs);
        i.putExtra(WakeService.EXTRA_LANG, selectedLang);
        if (Build.VERSION.SDK_INT >= 26) {
            startForegroundService(i);
        } else {
            startService(i);
        }
        updateButtonState(true);
    }

    private void refreshCounts() {
        List<String> targets = WakeService.collectTargetPackages(this, selectedMode);
        List<String> sleeping = WakeService.collectTargetPackages(this, WakeService.MODE_SLEEPING_OR_STOPPED);
        sleepingCountText.setText(String.valueOf(sleeping.size()));
        targetCountText.setText(String.valueOf(targets.size()));
    }

    private void updateButtonState(boolean running) {
        if (startStopBtn == null) return;
        float d = getResources().getDisplayMetrics().density;
        if (running) {
            startStopBtn.setText(isEn() ? "Stop" : "İşlemi Durdur");
            setGradientButton(startStopBtn, "#4B5563", "#374151", d);
        } else {
            startStopBtn.setText(isEn() ? "Wake Apps & Open Play Store" : "Uygulamaları Uyandır ve Play Store'u Aç");
            setGradientButton(startStopBtn, "#E51A2E", "#B91C1C", d);
        }
    }

    private void loadPrefs() {
        selectedMode = prefs.getInt(KEY_MODE, WakeService.MODE_SLEEPING_OR_STOPPED);
        int delay = prefs.getInt(KEY_DELAY_MS, 2000);
        if (delay <= 1500) selectedDelayMs = 1000;
        else if (delay >= 2500) selectedDelayMs = 3000;
        else selectedDelayMs = 2000;

        String defaultLang = "tr".equalsIgnoreCase(Locale.getDefault().getLanguage()) ? "tr" : "en";
        selectedLang = prefs.getString(KEY_LANG, defaultLang);
        selectedTheme = prefs.getInt(KEY_THEME, THEME_SYSTEM);
    }

    private void savePrefs() {
        prefs.edit()
                .putInt(KEY_MODE, selectedMode)
                .putInt(KEY_DELAY_MS, selectedDelayMs)
                .putString(KEY_LANG, selectedLang)
                .putInt(KEY_THEME, selectedTheme)
                .apply();
    }

    private LinearLayout makeCardContainer(float d) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        int p = (int) (16 * d);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.bottomMargin = (int) (12 * d);
        card.setLayoutParams(lp);
        return card;
    }

    private void styleCard(View view, int fill, int border, int radiusDp, float d) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(fill);
        bg.setCornerRadius(radiusDp * d);
        bg.setStroke((int) (1 * d), border);
        view.setBackground(bg);
    }

    private TextView makeSectionTitle(float d) {
        TextView tv = new TextView(this);
        tv.setTextSize(13.5f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setPadding(0, 0, 0, (int) (10 * d));
        return tv;
    }

    private Button makePrimaryButton(float d, String startHex, String endHex) {
        Button btn = new Button(this);
        btn.setAllCaps(false);
        btn.setTextColor(Color.WHITE);
        btn.setTextSize(15);
        btn.setTypeface(null, Typeface.BOLD);
        btn.setGravity(Gravity.CENTER);
        int pv = (int) (12 * d);
        btn.setPadding(pv, pv, pv, pv);
        setGradientButton(btn, startHex, endHex, d);
        return btn;
    }

    private void setGradientButton(Button btn, String startHex, String endHex, float d) {
        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{Color.parseColor(startHex), Color.parseColor(endHex)}
        );
        bg.setCornerRadius(16 * d);
        btn.setBackground(bg);
    }
}
