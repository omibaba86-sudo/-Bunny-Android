package com.example.myapplication;

import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.provider.MediaStore;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import org.json.JSONObject;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class DailyReelWorker extends Worker {
    private static final String TAG = "BunnyDailyReel";
    public DailyReelWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull @Override public Result doWork() {
        Context c = getApplicationContext();
        String endpoint = c.getSharedPreferences("bunny_daily_reel", Context.MODE_PRIVATE)
                .getString("endpoint", "");
        if (endpoint == null || !endpoint.startsWith("https://")) {
            Log.e(TAG, "HTTPS generation endpoint not configured");
            return Result.failure();
        }
        HttpURLConnection api = null;
        try {
            api = (HttpURLConnection) new URL(endpoint).openConnection();
            api.setRequestMethod("POST");
            api.setConnectTimeout(20000);
            api.setReadTimeout(120000);
            api.setDoOutput(true);
            api.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            api.setRequestProperty("Accept", "application/json");
            byte[] body = new JSONObject().put("task", "generate_daily_reel")
                    .put("language", "mr").put("aspect_ratio", "9:16")
                    .put("duration_seconds", 30).toString().getBytes("UTF-8");
            api.getOutputStream().write(body);
            int status = api.getResponseCode();
            if (status < 200 || status >= 300) {
                Log.e(TAG, "Generation endpoint HTTP " + status);
                return status >= 500 ? Result.retry() : Result.failure();
            }
            StringBuilder response = new StringBuilder();
            try (InputStream in = api.getInputStream()) {
                byte[] b = new byte[4096]; int n;
                while ((n = in.read(b)) > 0) response.append(new String(b, 0, n, "UTF-8"));
            }
            String videoUrl = new JSONObject(response.toString()).optString("video_url", "");
            if (!videoUrl.startsWith("https://")) {
                Log.e(TAG, "Backend response missing HTTPS video_url");
                return Result.retry();
            }
            saveMp4(videoUrl);
            c.getSharedPreferences("bunny_daily_reel", Context.MODE_PRIVATE)
                    .edit().putLong("last_success_ms", System.currentTimeMillis()).apply();
            return Result.success();
        } catch (Exception e) {
            Log.e(TAG, "Daily reel generation failed", e);
            return Result.retry();
        } finally {
            if (api != null) api.disconnect();
        }
    }

    private void saveMp4(String videoUrl) throws Exception {
        HttpURLConnection dl = (HttpURLConnection) new URL(videoUrl).openConnection();
        dl.setConnectTimeout(20000); dl.setReadTimeout(120000);
        try {
            if (dl.getResponseCode() != 200) throw new java.io.IOException("Video download HTTP " + dl.getResponseCode());
            Context c = getApplicationContext();
            ContentValues values = new ContentValues();
            values.put(MediaStore.Video.Media.DISPLAY_NAME, "Bunny_Daily_Reel_" + System.currentTimeMillis() + ".mp4");
            values.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
            values.put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/Bunny");
            values.put(MediaStore.Video.Media.IS_PENDING, 1);
            Uri uri = c.getContentResolver().insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values);
            if (uri == null) throw new java.io.IOException("Unable to create Gallery entry");
            try (InputStream in = dl.getInputStream(); OutputStream out = c.getContentResolver().openOutputStream(uri)) {
                if (out == null) throw new java.io.IOException("Gallery output stream unavailable");
                byte[] buffer = new byte[8192]; int n;
                while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
            } catch (Exception e) {
                c.getContentResolver().delete(uri, null, null); throw e;
            }
            ContentValues done = new ContentValues(); done.put(MediaStore.Video.Media.IS_PENDING, 0);
            c.getContentResolver().update(uri, done, null, null);
        } finally { dl.disconnect(); }
    }
}
