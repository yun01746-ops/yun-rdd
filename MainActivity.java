package com.retro.diskdesk;

import android.Manifest;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.getcapacitor.BridgeActivity;

import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends BridgeActivity {
    private static final int REQ_AUDIO = 7421;

    private String audioPerm() {
        return Build.VERSION.SDK_INT >= 33
                ? Manifest.permission.READ_MEDIA_AUDIO
                : Manifest.permission.READ_EXTERNAL_STORAGE;
    }

    private boolean hasAudioPerm() {
        return ContextCompat.checkSelfPermission(this, audioPerm()) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final WebView wv = getBridge().getWebView();
        wv.addJavascriptInterface(new AudioBridge(), "AndroidAudio");
        // interface baru aktif setelah halaman dimuat ulang
        wv.post(wv::reload);
        if (!hasAudioPerm()) {
            ActivityCompat.requestPermissions(this, new String[]{audioPerm()}, REQ_AUDIO);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_AUDIO) {
            getBridge().getWebView().reload();
        }
    }

    public class AudioBridge {
        @JavascriptInterface
        public String getDeviceTracks() {
            JSONArray out = new JSONArray();
            if (!hasAudioPerm()) return out.toString();
            String[] cols = {
                    MediaStore.Audio.Media._ID,
                    MediaStore.Audio.Media.DISPLAY_NAME,
                    MediaStore.Audio.Media.TITLE,
                    MediaStore.Audio.Media.ARTIST
            };
            try (Cursor c = getContentResolver().query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, cols, null, null,
                    MediaStore.Audio.Media.TITLE + " COLLATE NOCASE ASC")) {
                if (c == null) return out.toString();
                while (c.moveToNext()) {
                    long id = c.getLong(0);
                    JSONObject o = new JSONObject();
                    o.put("id", id);
                    o.put("name", c.getString(1));
                    o.put("title", c.getString(2));
                    o.put("artist", c.getString(3));
                    // same-origin lewat handler content bawaan Capacitor
                    o.put("url", "/_capacitor_content_/media/external/audio/media/" + id);
                    out.put(o);
                }
            } catch (Exception ignored) {
            }
            return out.toString();
        }
    }
}
