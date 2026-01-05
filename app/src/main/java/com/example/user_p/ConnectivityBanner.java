package com.example.user_p;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

/**
 * Lightweight banner that shows a message at the top of an Activity when there is no internet connection.
 * Usage:
 *   banner = new ConnectivityBanner(this);
 *   banner.attach(); // typically in onStart()
 *   banner.detach(); // typically in onStop()
 */
public class ConnectivityBanner {
    private final Activity activity;
    private final ConnectivityManager connectivityManager;
    private FrameLayout container;
    private TextView bannerView;

    private ConnectivityManager.NetworkCallback networkCallback;
    private BroadcastReceiver legacyReceiver;

    public ConnectivityBanner(Activity activity) {
        this.activity = activity;
        this.connectivityManager = (ConnectivityManager) activity.getSystemService(Context.CONNECTIVITY_SERVICE);
        ensureViews();
    }

    private void ensureViews() {
        if (container != null) return;
        // Create a container at the top of the activity content
        bannerView = new TextView(activity);
        bannerView.setText("No internet connection. Check your connection");
        bannerView.setTextColor(ContextCompat.getColor(activity, android.R.color.white));
        bannerView.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        bannerView.setGravity(Gravity.CENTER);
        bannerView.setPadding(dp(12), dp(8), dp(12), dp(8));
        bannerView.setBackgroundColor(ContextCompat.getColor(activity, R.color.error_500));
        bannerView.setElevation(dp(4));
        bannerView.setVisibility(View.GONE);

        container = new FrameLayout(activity);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.TOP;
        container.setLayoutParams(lp);
        container.setClipToPadding(false);
        container.setClipChildren(false);
        container.addView(bannerView, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    public void attach() {
        // Add container to decor content if not already added
        Window window = activity.getWindow();
        ViewGroup content = window.findViewById(Window.ID_ANDROID_CONTENT);
        if (container.getParent() == null) {
            content.addView(container);
        }
        // Initial state
        updateBannerVisibility(!hasInternet());
        // Listen for connectivity changes
        registerCallbacks();
    }

    public void detach() {
        unregisterCallbacks();
        if (container != null && container.getParent() instanceof ViewGroup) {
            ((ViewGroup) container.getParent()).removeView(container);
        }
    }

    private void registerCallbacks() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            // Default network callback (API 24+)
            networkCallback = new ConnectivityManager.NetworkCallback() {
                @Override public void onAvailable(Network network) { runOnUiThreadHide(); }
                @Override public void onCapabilitiesChanged(Network network, NetworkCapabilities nc) {
                    runOnUiThreadSet(!isValidated(nc));
                }
                @Override public void onLost(Network network) { runOnUiThreadShow(); }
            };
            try {
                connectivityManager.registerDefaultNetworkCallback(networkCallback);
            } catch (Exception ignored) { /* fallback below */ }
        }
        if (networkCallback == null) {
            // Legacy broadcast for older devices
            legacyReceiver = new BroadcastReceiver() {
                @Override public void onReceive(Context context, Intent intent) {
                    updateBannerVisibility(!hasInternet());
                }
            };
            activity.registerReceiver(legacyReceiver, new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION));
        }
    }

    private void unregisterCallbacks() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && networkCallback != null) {
            try { connectivityManager.unregisterNetworkCallback(networkCallback); } catch (Exception ignored) {}
            networkCallback = null;
        }
        if (legacyReceiver != null) {
            try { activity.unregisterReceiver(legacyReceiver); } catch (Exception ignored) {}
            legacyReceiver = null;
        }
    }

    private void runOnUiThreadShow() { activity.runOnUiThread(() -> show()); }
    private void runOnUiThreadHide() { activity.runOnUiThread(() -> hide()); }
    private void runOnUiThreadSet(boolean show) { activity.runOnUiThread(() -> updateBannerVisibility(show)); }

    private void updateBannerVisibility(boolean show) {
        if (show) show(); else hide();
    }

    private void show() {
        if (bannerView.getVisibility() != View.VISIBLE) {
            bannerView.setTranslationY(-bannerView.getHeight());
            bannerView.setAlpha(0f);
            bannerView.setVisibility(View.VISIBLE);
            bannerView.animate().translationY(0f).alpha(1f).setDuration(200).start();
        }
    }

    private void hide() {
        if (bannerView.getVisibility() == View.VISIBLE) {
            bannerView.animate().translationY(-bannerView.getHeight()).alpha(0f).setDuration(200)
                    .withEndAction(() -> bannerView.setVisibility(View.GONE)).start();
        }
    }

    private boolean hasInternet() {
        if (connectivityManager == null) return false;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Network network = connectivityManager.getActiveNetwork();
            if (network == null) return false;
            NetworkCapabilities nc = connectivityManager.getNetworkCapabilities(network);
            return isValidated(nc);
        } else {
            // Best-effort for legacy
            android.net.NetworkInfo ni = connectivityManager.getActiveNetworkInfo();
            return ni != null && ni.isConnected();
        }
    }

    private boolean isValidated(NetworkCapabilities nc) {
        if (nc == null) return false;
        boolean hasTransport = nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                || nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
                || nc.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
                || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI_AWARE));
        boolean hasInternet = nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
        boolean validated = Build.VERSION.SDK_INT < Build.VERSION_CODES.M
                || nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
        return hasTransport && hasInternet && validated;
    }

    private int dp(int v) {
        return Math.round(v * activity.getResources().getDisplayMetrics().density);
    }
}
