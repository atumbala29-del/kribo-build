// Copyright 2026 Kribo contributors
// SPDX-License-Identifier: GPL-3.0-only

package com.aeriumbrowser.android.bridge;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.aeriumbrowser.android.api.MenuHost;
import com.aeriumbrowser.android.api.MenuItem;
import com.aeriumbrowser.android.api.OpenMode;
import com.aeriumbrowser.android.api.Slot;
import com.aeriumbrowser.android.api.SurfaceFactory;
import com.aeriumbrowser.android.api.SurfaceHost;

import org.chromium.chrome.R;

/** Kribo's open UI. Uses the public bridge without the proprietary Aerium layer. */
final class KriboSurfaces {
    private static final String HOME = "chrome://newtab/";
    private static final String EXTENSIONS = "chrome://extensions/";
    private static final String[][] SITES = {
        {"Chess.com", "https://www.chess.com/"},
        {"World Chess", "https://worldchess.com/"},
        {"Lichess", "https://lichess.org/"},
        {"Email", "https://mail.google.com/"}
    };

    private KriboSurfaces() {}

    static @Nullable SurfaceFactory factory(Slot slot) {
        switch (slot) {
            case NEW_TAB: return KriboSurfaces::home;
            case MENU: return KriboSurfaces::menu;
            default: return null; // Chromium keeps its native settings and security dialogs.
        }
    }

    private static boolean night(Context context) {
        return (context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    private static int foreground(Context context) {
        return Color.parseColor(night(context) ? "#EDF3EF" : "#17251D");
    }

    private static LinearLayout column(Context context) {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(context, 16);
        layout.setPadding(pad, pad, pad, pad);
        return layout;
    }

    private static TextView label(Context context, String value, int size, boolean strong) {
        TextView text = new TextView(context);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(foreground(context));
        if (strong) text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        text.setPadding(0, dp(context, 6), 0, dp(context, 8));
        return text;
    }

    private static Button button(Context context, String title, Runnable action) {
        Button view = new Button(context);
        view.setAllCaps(false);
        view.setText(title);
        view.setTextSize(16);
        view.setTextColor(foreground(context));
        view.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        view.setMinHeight(dp(context, 52));
        view.setPadding(dp(context, 14), dp(context, 8), dp(context, 14), dp(context, 8));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor(night(context) ? "#23332B" : "#E5EFE8"));
        bg.setCornerRadius(dp(context, 12));
        view.setBackground(bg);
        view.setOnClickListener(v -> action.run());
        return view;
    }

    private static void row(LinearLayout layout, Button button) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(layout.getContext(), 8);
        layout.addView(button, params);
    }

    private static void navigate(SurfaceHost host, String url) {
        int tabId = host.tabId();
        if (tabId == SurfaceHost.NO_TAB) {
            host.core().tabs().open(url, OpenMode.FOREGROUND);
        } else {
            host.core().navigation().load(tabId, url);
        }
    }

    private static View home(Context context, SurfaceHost host) {
        LinearLayout layout = column(context);
        layout.addView(label(context, "Kribo", 30, true));
        layout.addView(label(context, "Chess workspace", 15, false));
        for (int i = 0; i < SITES.length; i += 2) {
            LinearLayout pair = new LinearLayout(context);
            pair.setOrientation(LinearLayout.HORIZONTAL);
            for (int j = i; j < Math.min(i + 2, SITES.length); j++) {
                final String[] site = SITES[j];
                Button tile = button(context, site[0], () -> navigate(host, site[1]));
                tile.setMinHeight(dp(context, 76));
                LinearLayout.LayoutParams tileParams =
                        new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                tileParams.setMargins(dp(context, 4), dp(context, 4),
                        dp(context, 4), dp(context, 4));
                pair.addView(tile, tileParams);
            }
            layout.addView(pair);
        }
        layout.addView(label(context, "Extensions", 16, true));
        row(layout, button(context, "Manage extensions", () -> navigate(host, EXTENSIONS)));
        return layout;
    }

    private static void menuItem(LinearLayout layout, MenuHost host, int id, String title) {
        MenuItem item = host.item(id);
        if (item == null) return;
        Button view = button(layout.getContext(),
                item.checkable && item.checked ? title + " (on)" : title,
                () -> host.select(id));
        view.setEnabled(item.enabled);
        row(layout, view);
    }

    private static @Nullable View menu(Context context, SurfaceHost surface) {
        if (!(surface instanceof MenuHost host)) return null;
        LinearLayout layout = column(context);
        layout.addView(label(context, "Kribo", 23, true));
        row(layout, button(context, "Home", () -> {
            host.close();
            navigate(host, HOME);
        }));
        menuItem(layout, host, R.id.new_tab_menu_id, "New tab");
        menuItem(layout, host, R.id.back_menu_id, "Back");
        menuItem(layout, host, R.id.forward_menu_id, "Forward");
        menuItem(layout, host, R.id.reload_menu_id, "Reload");
        menuItem(layout, host, R.id.request_desktop_site_id, "Desktop site");
        menuItem(layout, host, R.id.find_in_page_id, "Find in page");
        row(layout, button(context, "Extensions", () -> {
            host.close();
            host.core().tabs().open(EXTENSIONS, OpenMode.FOREGROUND);
        }));
        menuItem(layout, host, R.id.preferences_id, "Settings");
        ScrollView scroll = new ScrollView(context);
        scroll.addView(layout);
        return scroll;
    }
}
