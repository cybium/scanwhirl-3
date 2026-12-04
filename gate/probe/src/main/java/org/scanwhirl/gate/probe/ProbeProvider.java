package org.scanwhirl.gate.probe;

import android.app.Activity;
import android.app.Application;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * LEAD-OWNED. Starts itself (a content provider runs before the app's own code) and answers
 *   adb shell content call --uri content://<applicationId>.swprobe --method scan
 * by walking the live view tree on the main thread and writing files/swprobe.json (read with run-as).
 * Debug builds only: CI adds this module as debugImplementation; the release APK never contains it.
 */
public final class ProbeProvider extends ContentProvider {
    private static final String TAG = "SWPROBE";
    private static volatile WeakReference<Activity> resumed = new WeakReference<Activity>(null);

    @Override
    public boolean onCreate() {
        Context c = getContext();
        Application app = null;
        if (c instanceof Application) {
            app = (Application) c;
        } else if (c != null && c.getApplicationContext() instanceof Application) {
            app = (Application) c.getApplicationContext();
        }
        if (app == null) {
            Log.e(TAG, "probe=no-application");
            return true;
        }
        app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            @Override public void onActivityResumed(Activity a) { resumed = new WeakReference<Activity>(a); }
            @Override public void onActivityPaused(Activity a) {
                if (resumed.get() == a) { resumed = new WeakReference<Activity>(null); }
            }
            @Override public void onActivityCreated(Activity a, Bundle b) {}
            @Override public void onActivityStarted(Activity a) {}
            @Override public void onActivityStopped(Activity a) {}
            @Override public void onActivitySaveInstanceState(Activity a, Bundle b) {}
            @Override public void onActivityDestroyed(Activity a) {}
        });
        Log.i(TAG, "probe=armed");
        return true;
    }

    @Override
    public Bundle call(String method, String arg, Bundle extras) {
        final Bundle result = new Bundle();
        if ("ping".equals(method)) {
            result.putString("summary", "probe=ok");
            return result;
        }
        if (!"scan".equals(method)) {
            result.putString("summary", "probe=unknown-method");
            return result;
        }
        final CountDownLatch done = new CountDownLatch(1);
        final String[] summary = new String[] {"probe=timeout"};
        new Handler(Looper.getMainLooper()).post(new Runnable() {
            @Override public void run() {
                try {
                    JSONObject o = ClipProbe.scan(resumed.get());
                    File f = new File(getContext().getFilesDir(), "swprobe.json");
                    FileOutputStream os = new FileOutputStream(f);
                    os.write(o.toString(1).getBytes(StandardCharsets.UTF_8));
                    os.close();
                    summary[0] = "probe=ok windows=" + o.getString("windows") + " window_count=" + o.getInt("window_count")
                            + " views=" + o.getInt("views_visited") + " texts=" + o.getJSONArray("texts").length();
                } catch (Throwable t) {
                    summary[0] = "probe=error " + t;
                    Log.e(TAG, "scan failed", t);
                } finally {
                    done.countDown();
                }
            }
        });
        try {
            done.await(15, TimeUnit.SECONDS);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
        Log.i(TAG, summary[0]);
        result.putString("summary", summary[0]);
        return result;
    }

    @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) { return null; }
    @Override public String getType(Uri u) { return null; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
