package io.github.akirajnn.airforce;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.location.GnssStatus;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Standalone GPS check with no WebView and no network involved, so a dashboard that shows no
 * position can be split into "the head unit has no fix" versus "the fix never reaches the page".
 */
public class GpsTestActivity extends Activity {
    private static final int REQ_LOCATION = 1;
    private static final int MAX_LOG_CHARS = 12000;

    private LocationManager lm;
    private TextView statusView;
    private TextView logView;
    private ScrollView logScroll;
    private final StringBuilder logText = new StringBuilder();
    private final SimpleDateFormat clock = new SimpleDateFormat("HH:mm:ss", Locale.US);

    private LocationListener gpsListener;
    private LocationListener networkListener;
    private GnssStatus.Callback gnssCallback;
    private long gpsStartedAt;
    private long lastFixAt;
    private Location lastFix;
    private int fixCount;
    private int satsInView = -1;
    private int satsUsed = -1;
    private int ttffMs = -1;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            renderStatus();
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        lm = (LocationManager) getSystemService(LOCATION_SERVICE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);
        root.setPadding(12, 12, 12, 12);

        LinearLayout row1 = new LinearLayout(this);
        row1.addView(button("START GPS", new View.OnClickListener() {
            @Override public void onClick(View v) { startGps(); }
        }));
        row1.addView(button("STOP", new View.OnClickListener() {
            @Override public void onClick(View v) { stopAll(); log("stopped"); }
        }));
        row1.addView(button("LAST KNOWN", new View.OnClickListener() {
            @Override public void onClick(View v) { showLastKnown(); }
        }));
        row1.addView(button("NETWORK", new View.OnClickListener() {
            @Override public void onClick(View v) { startNetwork(); }
        }));
        root.addView(row1);

        LinearLayout row2 = new LinearLayout(this);
        row2.addView(button("PERMISSION", new View.OnClickListener() {
            @Override public void onClick(View v) { askPermission(); }
        }));
        row2.addView(button("SETTINGS", new View.OnClickListener() {
            @Override public void onClick(View v) { openLocationSettings(); }
        }));
        row2.addView(button("CLEAR LOG", new View.OnClickListener() {
            @Override public void onClick(View v) { logText.setLength(0); logView.setText(""); }
        }));
        row2.addView(button("DASHBOARD", new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(GpsTestActivity.this, MainActivity.class));
            }
        }));
        root.addView(row2);

        statusView = text(18, Color.rgb(0, 230, 118));
        root.addView(statusView);

        logView = text(15, Color.rgb(200, 200, 200));
        logScroll = new ScrollView(this);
        logScroll.addView(logView);
        root.addView(logScroll, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
        log("Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")  "
            + Build.MANUFACTURER + " " + Build.MODEL);
        log("providers: " + lm.getAllProviders() + "  enabled: " + lm.getProviders(true));
    }

    private Button button(String label, View.OnClickListener onClick) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(16);
        b.setOnClickListener(onClick);
        b.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        return b;
    }

    private TextView text(int sp, int color) {
        TextView t = new TextView(this);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(Typeface.MONOSPACE);
        t.setPadding(4, 8, 4, 8);
        return t;
    }

    private boolean hasPermission() {
        return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void askPermission() {
        if (hasPermission()) {
            log("permission already granted");
            return;
        }
        requestPermissions(new String[] {
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        }, REQ_LOCATION);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        log(hasPermission() ? "permission GRANTED" : "permission DENIED");
    }

    private void openLocationSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
        } catch (RuntimeException e) {
            log("no location settings screen: " + e);
        }
    }

    private LocationListener listener(final String name) {
        return new LocationListener() {
            @Override
            public void onLocationChanged(Location l) {
                fixCount++;
                lastFix = l;
                lastFixAt = SystemClock.elapsedRealtime();
                // Printing every fix would bury the log; the status block above shows the live one.
                if (fixCount <= 3 || fixCount % 30 == 0) log(name + " fix #" + fixCount + "  " + describe(l));
            }

            // Abstract before API 30: leaving any of these out crashes on the Android 9 head unit.
            public void onStatusChanged(String provider, int status, Bundle extras) {
                log(name + " status " + status);
            }

            public void onProviderEnabled(String provider) {
                log(name + " provider enabled");
            }

            public void onProviderDisabled(String provider) {
                log(name + " provider DISABLED");
            }
        };
    }

    private void startGps() {
        if (!hasPermission()) {
            log("no location permission - press PERMISSION");
            return;
        }
        if (!lm.getAllProviders().contains(LocationManager.GPS_PROVIDER)) {
            log("this device reports no gps provider");
            return;
        }
        stopGps();
        try {
            gnssCallback = new GnssStatus.Callback() {
                @Override
                public void onStarted() {
                    log("GNSS engine started");
                }

                @Override
                public void onStopped() {
                    log("GNSS engine stopped");
                }

                @Override
                public void onFirstFix(int ms) {
                    ttffMs = ms;
                    log("first fix after " + (ms / 1000f) + " s");
                }

                @Override
                public void onSatelliteStatusChanged(GnssStatus s) {
                    int used = 0;
                    for (int i = 0; i < s.getSatelliteCount(); i++) {
                        if (s.usedInFix(i)) used++;
                    }
                    satsInView = s.getSatelliteCount();
                    satsUsed = used;
                }
            };
            lm.registerGnssStatusCallback(gnssCallback);
            gpsListener = listener("GPS");
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 0f, gpsListener, Looper.getMainLooper());
            gpsStartedAt = SystemClock.elapsedRealtime();
            fixCount = 0;
            ttffMs = -1;
            satsInView = -1;
            satsUsed = -1;
            log("GPS requested  (provider enabled: " + lm.isProviderEnabled(LocationManager.GPS_PROVIDER) + ")");
        } catch (RuntimeException e) {
            log("GPS request FAILED: " + e);
        }
    }

    private void startNetwork() {
        if (!hasPermission()) {
            log("no location permission - press PERMISSION");
            return;
        }
        if (!lm.getAllProviders().contains(LocationManager.NETWORK_PROVIDER)) {
            log("this device reports no network provider");
            return;
        }
        try {
            if (networkListener != null) lm.removeUpdates(networkListener);
            networkListener = listener("NET");
            lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 1000, 0f, networkListener, Looper.getMainLooper());
            log("NETWORK requested  (provider enabled: " + lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) + ")");
        } catch (RuntimeException e) {
            log("NETWORK request FAILED: " + e);
        }
    }

    private void showLastKnown() {
        if (!hasPermission()) {
            log("no location permission - press PERMISSION");
            return;
        }
        for (String provider : lm.getAllProviders()) {
            try {
                Location l = lm.getLastKnownLocation(provider);
                if (l == null) {
                    log("last known [" + provider + "]: none");
                } else {
                    long ageSec = (System.currentTimeMillis() - l.getTime()) / 1000;
                    log("last known [" + provider + "]: " + describe(l) + "  age " + ageSec + " s");
                }
            } catch (RuntimeException e) {
                log("last known [" + provider + "] FAILED: " + e);
            }
        }
    }

    private void stopGps() {
        if (gpsListener != null) {
            lm.removeUpdates(gpsListener);
            gpsListener = null;
        }
        if (gnssCallback != null) {
            lm.unregisterGnssStatusCallback(gnssCallback);
            gnssCallback = null;
        }
    }

    private void stopAll() {
        stopGps();
        if (networkListener != null) {
            lm.removeUpdates(networkListener);
            networkListener = null;
        }
    }

    private static String describe(Location l) {
        return String.format(Locale.US, "%.6f, %.6f  acc %s m  spd %s km/h  brg %s  alt %s m",
            l.getLatitude(), l.getLongitude(),
            l.hasAccuracy() ? String.format(Locale.US, "%.0f", l.getAccuracy()) : "-",
            l.hasSpeed() ? String.format(Locale.US, "%.0f", l.getSpeed() * 3.6f) : "-",
            l.hasBearing() ? String.format(Locale.US, "%.0f", l.getBearing()) : "-",
            l.hasAltitude() ? String.format(Locale.US, "%.0f", l.getAltitude()) : "-");
    }

    private void renderStatus() {
        long now = SystemClock.elapsedRealtime();
        StringBuilder s = new StringBuilder();
        s.append("PERMISSION ").append(hasPermission() ? "granted" : "DENIED");
        s.append("   GPS SWITCH ").append(lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ? "on" : "OFF");
        s.append('\n');
        if (gpsListener == null) {
            s.append("GPS idle - press START GPS");
        } else {
            s.append("GPS running ").append((now - gpsStartedAt) / 1000).append(" s");
            s.append("   SATS ").append(satsInView < 0 ? "no report" : satsUsed + " used / " + satsInView + " in view");
            s.append("   TTFF ").append(ttffMs < 0 ? "-" : (ttffMs / 1000) + " s");
        }
        s.append('\n');
        if (lastFix == null) {
            s.append("FIX none yet");
        } else {
            s.append("FIX #").append(fixCount).append(" [").append(lastFix.getProvider()).append("] ")
                .append((now - lastFixAt) / 1000).append(" s ago\n").append(describe(lastFix));
        }
        statusView.setText(s);
    }

    private void log(String line) {
        logText.append(clock.format(new Date())).append("  ").append(line).append('\n');
        if (logText.length() > MAX_LOG_CHARS) logText.delete(0, logText.length() - MAX_LOG_CHARS);
        logView.setText(logText);
        logScroll.post(new Runnable() {
            @Override
            public void run() {
                logScroll.fullScroll(View.FOCUS_DOWN);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.removeCallbacks(ticker);
        handler.post(ticker);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(ticker);
        stopAll();
        super.onPause();
    }
}
