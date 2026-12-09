package org.xbasedport.android;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Process;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;
import android.provider.Settings;
import android.system.ErrnoException;
import android.system.Os;
import android.util.Log;

import org.libsdl.app.SDLActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * The app: SDL running libxbased.so (the dashboard, and the game after it in
 * the same process). Loading a state, a title's relaunch and quitting a game
 * start the app again (restartApp), with the arguments left in a file of the
 * app's own, so that no other app can pass any.
 */
public class XbasedActivity extends SDLActivity {
    private static final String TAG = "xbased";
    private static final String NEXT_RUN = "next_run";
    private String[] arguments = new String[0];
    private boolean hadStorage;

    @Override
    protected void onCreate(Bundle state) {
        arguments = takeNextRun();
        try {
            File res = new File(getFilesDir(), "res");
            unpack(res);
            File data = getExternalFilesDir(null);
            Os.setenv("XBASED_RES_DIR", res.getPath() + "/", true);
            Os.setenv("XBASED_DATA_DIR", (data != null ? data : getFilesDir()).getPath() + "/", true);
            Os.setenv("HOME", Environment.getExternalStorageDirectory().getPath(), true);
            Os.setenv("XBASED_VOLUMES", volumes(), true);
        } catch (IOException | ErrnoException e) {
            Log.e(TAG, "setting up the app's files", e);
        }
        super.onCreate(state);
        hadStorage = Environment.isExternalStorageManager();
        if (!hadStorage) {
            startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!hadStorage && Environment.isExternalStorageManager()) {
            restartApp(arguments);      // the library again, with the games visible
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (isFinishing()) {
            System.exit(0);             // the core doesn't run twice in a process
        }
    }

    @Override
    protected String[] getLibraries() {
        return new String[] {"SDL3", "xbased"};
    }

    @Override
    protected String[] getArguments() {
        return arguments;
    }

    /** The file browser's drives (app/ui/dash_browse.c): path, name, removable. */
    private String volumes() {
        StringBuilder out = new StringBuilder();
        for (StorageVolume v : getSystemService(StorageManager.class).getStorageVolumes()) {
            File dir = v.getDirectory();    // null while it isn't mounted
            if (dir != null) {
                out.append(dir.getPath()).append('\t').append(v.getDescription(this)).append('\t')
                        .append(v.isRemovable() ? '1' : '0').append('\n');
            }
        }
        return out.toString();
    }

    /** From native code (app/android_app.c) too. */
    public void restartApp(String[] args) {
        try {
            Files.write(new File(getFilesDir(), NEXT_RUN).toPath(),
                    String.join("\n", args).getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            Log.e(TAG, "the next run's arguments", e);
        }
        startActivity(new Intent(this, RestartActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(RestartActivity.EXTRA_PID, Process.myPid()));
    }

    private String[] takeNextRun() {
        File f = new File(getFilesDir(), NEXT_RUN);
        if (!f.exists()) {
            return new String[0];
        }
        try {
            String s = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
            return s.isEmpty() ? new String[0] : s.split("\n");
        } catch (IOException e) {
            return new String[0];
        } finally {
            f.delete();
        }
    }

    /** From native code (app/android_app.c), on its download threads. */
    public boolean fetch(String url, String to, int maxSeconds, String accept) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(maxSeconds * 1000);
            c.setReadTimeout(maxSeconds * 1000);
            c.setRequestProperty("User-Agent", "xbased");
            if (accept != null) {
                c.setRequestProperty("Accept", accept);
            }
            if (c.getResponseCode() / 100 != 2) {
                return false;
            }
            try (InputStream in = c.getInputStream(); OutputStream out = new FileOutputStream(to)) {
                copy(in, out);
            }
            return true;
        } catch (IOException e) {
            return false;
        } finally {
            if (c != null) {
                c.disconnect();
            }
        }
    }

    /** The assets under res/ as files, once per installed version. */
    private void unpack(File res) throws IOException {
        long installed;
        try {
            installed = getPackageManager().getPackageInfo(getPackageName(), 0).lastUpdateTime;
        } catch (android.content.pm.PackageManager.NameNotFoundException e) {
            throw new IOException(e);
        }
        File mark = new File(res, ".installed-" + installed);
        if (!mark.exists()) {
            unpackAsset("res", res);
            mark.createNewFile();
        }
    }

    private void unpackAsset(String path, File to) throws IOException {
        String[] inside = getAssets().list(path);
        if (inside != null && inside.length > 0) {
            to.mkdirs();
            for (String name : inside) {
                unpackAsset(path + "/" + name, new File(to, name));
            }
            return;
        }
        try (InputStream in = getAssets().open(path); OutputStream out = new FileOutputStream(to)) {
            copy(in, out);
        }
    }

    private static void copy(InputStream in, OutputStream out) throws IOException {
        byte[] buf = new byte[65536];
        for (int n = in.read(buf); n > 0; n = in.read(buf)) {
            out.write(buf, 0, n);
        }
    }
}
