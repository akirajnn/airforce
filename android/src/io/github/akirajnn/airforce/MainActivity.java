package io.github.akirajnn.airforce;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.WindowManager;
import android.webkit.GeolocationPermissions;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.util.Locale;

public class MainActivity extends Activity {
    private static final String START_URL = "https://akirajnn.github.io/airforce/";
    private static final int REQ_LOCATION = 1;
    private static final int REQ_CAMERA = 2;
    private static final long GPS_MIN_INTERVAL_MS = 500;
    private static final long GPS_STALE_MS = 30000;
    private static final long GPS_WATCHDOG_MS = 10000;

    private WebView web;
    private String pendingGeoOrigin;
    private GeolocationPermissions.Callback pendingGeoCallback;
    private PermissionRequest pendingCameraRequest;

    private LocationManager locationManager;
    private LocationListener gpsListener;
    private boolean locationRequestInFlight;
    private long gpsRegisteredAt;
    private long gpsLastFixAt;
    private String gpsStatus = "";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable gpsWatchdog = new Runnable() {
        @Override
        public void run() {
            long quietFor = SystemClock.elapsedRealtime() - Math.max(gpsRegisteredAt, gpsLastFixAt);
            if (gpsListener == null || quietFor > GPS_STALE_MS) startGps();
            handler.postDelayed(this, GPS_WATCHDOG_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        web = new WebView(this);
        web.setBackgroundColor(Color.BLACK);
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setGeolocationEnabled(true);
        // The speed chime is started from a GPS callback, not a tap.
        s.setMediaPlaybackRequiresUserGesture(false);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                pushGpsStatus(gpsStatus);
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback callback) {
                if (has(Manifest.permission.ACCESS_FINE_LOCATION)) {
                    callback.invoke(origin, true, false);
                    return;
                }
                pendingGeoOrigin = origin;
                pendingGeoCallback = callback;
                requestLocationPermission();
            }

            @Override
            public void onPermissionRequest(PermissionRequest request) {
                boolean wantsCamera = false;
                for (String r : request.getResources()) {
                    if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(r)) wantsCamera = true;
                }
                if (!wantsCamera) {
                    request.deny();
                    return;
                }
                if (has(Manifest.permission.CAMERA)) {
                    request.grant(new String[] { PermissionRequest.RESOURCE_VIDEO_CAPTURE });
                    return;
                }
                pendingCameraRequest = request;
                requestPermissions(new String[] { Manifest.permission.CAMERA }, REQ_CAMERA);
            }
        });

        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        if (!has(Manifest.permission.ACCESS_FINE_LOCATION)) requestLocationPermission();

        if (savedInstanceState != null) {
            web.restoreState(savedInstanceState);
        } else {
            web.loadUrl(START_URL);
        }
    }

    private void requestLocationPermission() {
        if (locationRequestInFlight) return;
        locationRequestInFlight = true;
        requestPermissions(new String[] {
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        }, REQ_LOCATION);
    }

    // The page gets its fixes from here rather than from the WebView's geolocation, which on the
    // head unit stops delivering after a pause or sleep and never recovers.
    // The new listener is registered before the old one is removed so the receiver never powers
    // down in between; restarting it during a cold start would throw away the acquisition so far.
    private void startGps() {
        if (!has(Manifest.permission.ACCESS_FINE_LOCATION)) {
            pushGpsStatus("PERM");
            return;
        }
        if (!locationManager.getAllProviders().contains(LocationManager.GPS_PROVIDER)) {
            pushGpsStatus("NOGPS");
            return;
        }
        LocationListener fresh = new LocationListener() {
            @Override
            public void onLocationChanged(Location location) {
                if (this != gpsListener) return;
                gpsLastFixAt = SystemClock.elapsedRealtime();
                pushFix(location);
            }

            // Abstract before API 30: leaving any of these out crashes on the Android 9 head unit.
            public void onStatusChanged(String provider, int status, Bundle extras) {}

            public void onProviderEnabled(String provider) {
                pushGpsStatus("");
            }

            public void onProviderDisabled(String provider) {
                pushGpsStatus("OFF");
            }
        };
        try {
            locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER, GPS_MIN_INTERVAL_MS, 0f, fresh, Looper.getMainLooper());
        } catch (RuntimeException e) {
            pushGpsStatus("ERR");
            return;
        }
        LocationListener old = gpsListener;
        gpsListener = fresh;
        gpsRegisteredAt = SystemClock.elapsedRealtime();
        if (old != null) locationManager.removeUpdates(old);
        pushGpsStatus(locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ? "" : "OFF");
    }

    private void stopGps() {
        if (gpsListener == null) return;
        locationManager.removeUpdates(gpsListener);
        gpsListener = null;
    }

    private void pushFix(Location l) {
        boolean moving = l.hasSpeed() && l.getSpeed() > 0.5f;
        String js = String.format(Locale.US,
            "window.__nativeFix&&window.__nativeFix(%.7f,%.7f,%s,%s,%s,%s)",
            l.getLatitude(), l.getLongitude(),
            num(l.hasAltitude(), l.getAltitude()),
            num(l.hasSpeed(), l.getSpeed()),
            // A stationary receiver reports a bearing of 0, which the page would read as due north.
            num(moving && l.hasBearing(), l.getBearing()),
            num(l.hasAccuracy(), l.getAccuracy()));
        web.evaluateJavascript(js, null);
    }

    private static String num(boolean present, double value) {
        return present ? String.format(Locale.US, "%.2f", value) : "null";
    }

    private void pushGpsStatus(String status) {
        gpsStatus = status;
        web.evaluateJavascript(
            "window.__nativeGpsStatus&&window.__nativeGpsStatus('" + status + "')", null);
    }

    private boolean has(String permission) {
        return checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        boolean granted = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
        if (requestCode == REQ_LOCATION) {
            locationRequestInFlight = false;
            startGps();
            if (pendingGeoCallback != null) {
                pendingGeoCallback.invoke(pendingGeoOrigin, has(Manifest.permission.ACCESS_FINE_LOCATION), false);
                pendingGeoCallback = null;
                pendingGeoOrigin = null;
            }
        } else if (requestCode == REQ_CAMERA && pendingCameraRequest != null) {
            if (granted) {
                pendingCameraRequest.grant(new String[] { PermissionRequest.RESOURCE_VIDEO_CAPTURE });
            } else {
                pendingCameraRequest.deny();
            }
            pendingCameraRequest = null;
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (!hasFocus) return;
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            | View.SYSTEM_UI_FLAG_FULLSCREEN
            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        web.saveState(outState);
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
        handler.removeCallbacks(gpsWatchdog);
        if (!locationRequestInFlight) startGps();
        handler.postDelayed(gpsWatchdog, GPS_WATCHDOG_MS);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(gpsWatchdog);
        stopGps();
        web.onPause();
        super.onPause();
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) {
            web.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
