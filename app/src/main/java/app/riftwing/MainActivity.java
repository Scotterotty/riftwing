package app.riftwing;

import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.Surface;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;

/**
 * Shows the game, which ships inside the app as assets, in a full-screen WebView,
 * and hands it the phone's tilt for steering.
 */
public class MainActivity extends Activity implements SensorEventListener {
    private static final int NIGHT = 0xFF0B0718;

    private WebView web;
    private SensorManager sensors;
    private Sensor accelerometer;

    // Smoothed pull of gravity along the phone's own axes.
    private float gx, gy, gz;
    private boolean primed;
    // Tilt relative to the screen as it is currently held, in degrees. Read by the game from another thread.
    private volatile float leanRight;   // right edge dipped
    private volatile float leanBack;    // top edge raised

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);   // tilt play has long stretches with no touch

        sensors = (SensorManager) getSystemService(SENSOR_SERVICE);
        accelerometer = sensors == null ? null : sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);

        web = new WebView(this);
        web.setBackgroundColor(NIGHT);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);

        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);                    // best score and settings
        settings.setMediaPlaybackRequiresUserGesture(false);    // sound
        settings.setTextZoom(100);                              // keep the layout fixed whatever the system font size

        web.addJavascriptInterface(new Bridge(), "RiftwingNative");
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }

    /** What the game can ask the app for. Only the app's own bundled page is ever loaded. */
    private final class Bridge {
        @JavascriptInterface
        public boolean hasTilt() {
            return accelerometer != null;
        }

        /** "leanRight,leanBack" in degrees. */
        @JavascriptInterface
        public String tilt() {
            return leanRight + "," + leanBack;
        }

        /** Hold the screen in its current orientation during a run, so steering by tilt cannot flip it. */
        @JavascriptInterface
        public void lockRotation(final boolean lock) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    setRequestedOrientation(lock
                            ? ActivityInfo.SCREEN_ORIENTATION_LOCKED
                            : ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
                }
            });
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        float k = primed ? 0.22f : 1f;
        gx += (event.values[0] - gx) * k;
        gy += (event.values[1] - gy) * k;
        gz += (event.values[2] - gz) * k;
        primed = true;

        // Turn the phone's axes into the screen's: x to the right of the picture, y up it.
        float sx, sy;
        switch (getWindowManager().getDefaultDisplay().getRotation()) {
            case Surface.ROTATION_90:  sx = -gy; sy = gx;  break;
            case Surface.ROTATION_180: sx = -gx; sy = -gy; break;
            case Surface.ROTATION_270: sx = gy;  sy = -gx; break;
            default:                   sx = gx;  sy = gy;
        }
        leanRight = (float) Math.toDegrees(Math.atan2(-sx, Math.hypot(sy, gz)));
        leanBack = (float) Math.toDegrees(Math.atan2(sy, gz));
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemBars();
    }

    @SuppressWarnings("deprecation")
    private void hideSystemBars() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    /** Back pauses a run, then leaves the menu, and only then closes the app. */
    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (web == null) {
            finish();
            return;
        }
        web.evaluateJavascript(
                "(function(){try{return !!(window.riftwingBack&&window.riftwingBack())}catch(e){return false}})()",
                new android.webkit.ValueCallback<String>() {
                    @Override
                    public void onReceiveValue(String handled) {
                        if (!"true".equals(handled)) finish();
                    }
                });
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (sensors != null) sensors.unregisterListener(this);
        if (web != null) {
            web.evaluateJavascript("window.riftwingPause&&window.riftwingPause()", null);
            web.onPause();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        primed = false;
        if (accelerometer != null) sensors.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME);
        if (web != null) web.onResume();
    }

    @Override
    protected void onDestroy() {
        if (web != null) {
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }
}
