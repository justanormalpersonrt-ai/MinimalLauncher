package com.custom.minibiglauncher;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.app.Activity;
import android.app.ActivityOptions;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MainActivity extends Activity {

    private FrameLayout rootLayout;
    private GridLayout mainGrid;
    private FrameLayout zoomOverlay;
    private ImageView zoomIcon;
    private boolean isLaunching = false;

    static class AppItem {
        String label;
        String packageName;
        Drawable icon;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        rootLayout = new FrameLayout(this);
        rootLayout.setPadding(36, 80, 36, 60);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setVerticalScrollBarEnabled(false);

        LinearLayout homeContainer = new LinearLayout(this);
        homeContainer.setOrientation(LinearLayout.VERTICAL);

        List<AppItem> apps = loadInstalledApps();

        if (apps.size() >= 4) {
            homeContainer.addView(createBigFolderCard(apps.subList(0, 4)));
        }

        mainGrid = new GridLayout(this);
        mainGrid.setColumnCount(4);
        LinearLayout.LayoutParams gridParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        gridParams.topMargin = 36;
        mainGrid.setLayoutParams(gridParams);

        for (int i = 4; i < apps.size(); i++) {
            mainGrid.addView(createAppIconView(apps.get(i), 140));
        }

        homeContainer.addView(mainGrid);
        scrollView.addView(homeContainer);
        rootLayout.addView(scrollView);

        zoomOverlay = new FrameLayout(this);
        zoomOverlay.setVisibility(View.GONE);
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(Color.parseColor("#EE1E1E24"));
        cardBg.setCornerRadius(64f);
        zoomOverlay.setBackground(cardBg);

        zoomIcon = new ImageView(this);
        FrameLayout.LayoutParams iconParams = new FrameLayout.LayoutParams(180, 180, Gravity.CENTER);
        zoomOverlay.addView(zoomIcon, iconParams);
        rootLayout.addView(zoomOverlay);

        setContentView(rootLayout);
    }

    private View createBigFolderCard(List<AppItem> folderApps) {
        GridLayout folderBox = new GridLayout(this);
        folderBox.setColumnCount(2);
        folderBox.setRowCount(2);
        folderBox.setPadding(24, 24, 24, 24);

        GradientDrawable folderBg = new GradientDrawable();
        folderBg.setColor(Color.parseColor("#55FFFFFF"));
        folderBg.setCornerRadius(56f);
        folderBox.setBackground(folderBg);

        LinearLayout.LayoutParams boxParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        folderBox.setLayoutParams(boxParams);

        for (AppItem app : folderApps) {
            ImageView iv = new ImageView(this);
            iv.setImageDrawable(app.icon);
            GridLayout.LayoutParams p = new GridLayout.LayoutParams();
            p.width = 148;
            p.height = 148;
            p.setMargins(14, 14, 14, 14);
            iv.setLayoutParams(p);
            iv.setOnClickListener(v -> launchWithZoomAnimation(v, app));
            folderBox.addView(iv);
        }
        return folderBox;
    }

    private View createAppIconView(AppItem app, int iconSize) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER);
        cell.setPadding(12, 18, 12, 18);

        GridLayout.LayoutParams params = new GridLayout.LayoutParams();
        params.width = 0;
        params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        cell.setLayoutParams(params);

        ImageView icon = new ImageView(this);
        icon.setImageDrawable(app.icon);
        LinearLayout.LayoutParams ivParams = new LinearLayout.LayoutParams(iconSize, iconSize);
        cell.addView(icon, ivParams);

        TextView tv = new TextView(this);
        tv.setText(app.label);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(11f);
        tv.setMaxLines(1);
        tv.setGravity(Gravity.CENTER);
        tv.setShadowLayer(4f, 0f, 2f, Color.BLACK);
        cell.addView(tv);

        cell.setOnClickListener(v -> launchWithZoomAnimation(icon, app));
        return cell;
    }

    private void launchWithZoomAnimation(View sourceIcon, AppItem app) {
        if (isLaunching) return;
        isLaunching = true;

        int[] loc = new int[2];
        sourceIcon.getLocationOnScreen(loc);

        float startX = loc[0];
        float startY = loc[1];
        float startScaleX = (float) sourceIcon.getWidth() / Math.max(1, rootLayout.getWidth());
        float startScaleY = (float) sourceIcon.getHeight() / Math.max(1, rootLayout.getHeight());

        zoomIcon.setImageDrawable(app.icon);
        zoomOverlay.setPivotX(0f);
        zoomOverlay.setPivotY(0f);
        zoomOverlay.setX(startX);
        zoomOverlay.setY(startY);
        zoomOverlay.setScaleX(Math.max(0.12f, startScaleX));
        zoomOverlay.setScaleY(Math.max(0.08f, startScaleY));
        zoomOverlay.setAlpha(0.85f);
        zoomOverlay.setVisibility(View.VISIBLE);

        zoomOverlay.animate()
                .x(0f)
                .y(0f)
                .scaleX(1f)
                .scaleY(1f)
                .alpha(1f)
                .setDuration(220)
                .setInterpolator(new DecelerateInterpolator(1.6f))
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        Intent launchIntent = getPackageManager().getLaunchIntentForPackage(app.packageName);
                        if (launchIntent != null) {
                            Bundle opts = ActivityOptions.makeClipRevealAnimation(
                                    sourceIcon, 0, 0, sourceIcon.getWidth(), sourceIcon.getHeight()
                            ).toBundle();
                            startActivity(launchIntent, opts);
                        }
                        zoomOverlay.postDelayed(() -> {
                            zoomOverlay.setVisibility(View.GONE);
                            isLaunching = false;
                        }, 250);
                    }
                })
                .start();
    }

    @Override
    protected void onResume() {
        super.onResume();
        isLaunching = false;
        if (zoomOverlay != null) {
            zoomOverlay.setVisibility(View.GONE);
        }
        if (rootLayout != null) {
            rootLayout.setScaleX(0.96f);
            rootLayout.setScaleY(0.96f);
            rootLayout.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(240)
                    .setInterpolator(new OvershootInterpolator(1.1f))
                    .start();
        }
    }

    private List<AppItem> loadInstalledApps() {
        PackageManager pm = getPackageManager();
        Intent mainIntent = new Intent(Intent.ACTION_MAIN, null);
        mainIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> resolved = pm.queryIntentActivities(mainIntent, 0);

        List<AppItem> list = new ArrayList<>();
        for (ResolveInfo ri : resolved) {
            if (ri.activityInfo.packageName.equals(getPackageName())) continue;
            AppItem item = new AppItem();
            item.label = ri.loadLabel(pm).toString();
            item.packageName = ri.activityInfo.packageName;
            item.icon = ri.loadIcon(pm);
            list.add(item);
        }
        Collections.sort(list, (a, b) -> a.label.compareToIgnoreCase(b.label));
        return list;
    }
}
