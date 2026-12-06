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
    private static final int CONNECT_TIMEOUT_MS = 20000;
    private static final int READ_TIMEOUT_MS = 300000;
    private static final long MAX_VIDEO_BYTES = 250L * 1024L * 1024L;

    public DailyReelWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull @Override public Result doWork() {
        Context c = getApplicationContext();
        String endpoint = c.getSharedPreferences("bunny_daily_reel", Context.MODE_PRIVATE)
                .getString("endpoint", "");
        if (!isHttpsUrl(endpoint)) {
            Log.e(TAG, "HTTPS generation endpoint not configured");
            return Result.failure();
        }

        HttpURLConnection api = null;
        try {
            api = (HttpURLConnection) new URL(endpoint).openConnection();
            api.setRequestMethod("POST");
            api.setConnectTimeout(CONNECT_TIMEOUT_MS);
            api.setReadTimeout(READ_TIMEOUT_MS);
            api.setDoOutput(true);
            api.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            api.setRequestProperty("Accept", "application/json");
            String bunnyToken = c.getSharedPreferences("bunny_daily_reel", Context.MODE_PRIVATE).getString("api_token", "");
            if (bunnyToken == null || bunnyToken.length() < 24) return Result.failure();
            api.setRequestProperty("X-Bunny-Token", bunnyToken);
            String topic = getInputData().getString("topic");
            if (topic == null || topic.trim().length() < 3) topic = "Daily Marathi inspirational reel";
            byte[] body = new JSONObject().put("task", "generate_topic_reel")
                    .put("topic", topic.trim()).put("language", "mr")
                    .put("style", getInputData().getString("style") == null ? "emotional cinematic" : getInputData().getString("style"))
                    .put("aspect_ratio", "9:16").put("duration_seconds", 18)
                    .put("requirements", new org.json.JSONArray().put("Create a complete original 15-20 second short, target 18 seconds").put("Use 4-5 distinct moving cinematic scenes with consistent original character identity").put("Marathi voiceover/dialogue, timed captions and sound design mixed into final MP4 when supported").put("9:16 vertical 1080x1920 or best supported vertical resolution").put("Strong first 0-3 second hook, emotional arc and concise end CTA").put("Do not display user instruction, raw prompt, metadata or production directions as on-screen text").put("Return a fully rendered MP4, not a storyboard, static image, placeholder or text-card video"))
                    .toString().getBytes("UTF-8");
            api.setFixedLengthStreamingMode(body.length);
            try (OutputStream out = api.getOutputStream()) {
                out.write(body);
            }

            int status = api.getResponseCode();
            if (status == 429 || status >= 500) {
                Log.w(TAG, "Backend temporary HTTP " + status);
                return Result.retry();
            }
            if (status < 200 || status >= 300) {
                Log.e(TAG, "Backend rejected request HTTP " + status);
                return Result.failure();
            }

            StringBuilder response = new StringBuilder();
            try (InputStream in = api.getInputStream()) {
                byte[] b = new byte[4096];
                int n;
                while ((n = in.read(b)) > 0) {
                    if (isStopped()) return Result.failure();
                    if (response.length() > 1024 * 1024) {
                        Log.e(TAG, "Backend JSON response exceeded 1 MiB");
                        return Result.failure();
                    }
                    response.append(new String(b, 0, n, "UTF-8"));
                }
            }
            JSONObject json = new JSONObject(response.toString());
            String videoUrl = json.optString("video_url", "");
            if (!isHttpsUrl(videoUrl)) {
                String error = json.optString("error", "Missing HTTPS video_url");
                Log.e(TAG, "Backend response invalid: " + error);
                return Result.failure();
            }

            saveMp4(videoUrl);
            c.getSharedPreferences("bunny_daily_reel", Context.MODE_PRIVATE)
                    .edit().putLong("last_success_ms", System.currentTimeMillis()).apply();
            return Result.success();
        } catch (Exception e) {
            Log.e(TAG, "Daily reel generation failed", e);
            return isStopped() ? Result.failure() : Result.retry();
        } finally {
            if (api != null) api.disconnect();
        }
    }

    private boolean isHttpsUrl(String value) {
        if (value == null || !value.startsWith("https://")) return false;
        try {
            URL url = new URL(value);
            return url.getHost() != null && !url.getHost().trim().isEmpty();
        } catch (Exception ignored) {
            return false;
        }
    }

    private void saveMp4(String videoUrl) throws Exception {
        HttpURLConnection dl = (HttpURLConnection) new URL(videoUrl).openConnection();
        dl.setConnectTimeout(CONNECT_TIMEOUT_MS);
        dl.setReadTimeout(READ_TIMEOUT_MS);
        dl.setRequestProperty("Accept", "video/mp4,application/octet-stream");
        Uri uri = null;
        try {
            int status = dl.getResponseCode();
            if (status == 429 || status >= 500) throw new java.io.IOException("Temporary video download HTTP " + status);
            if (status != 200) throw new java.io.IOException("Video download HTTP " + status);
            long declaredLength = dl.getContentLengthLong();
            if (declaredLength > MAX_VIDEO_BYTES) throw new java.io.IOException("MP4 exceeds 250 MiB limit");
            String contentType = dl.getContentType();
            if (contentType != null && !(contentType.toLowerCase().contains("video")
                    || contentType.toLowerCase().contains("octet-stream"))) {
                throw new java.io.IOException("Unexpected video MIME type: " + contentType);
            }

            Context c = getApplicationContext();
            ContentValues values = new ContentValues();
            values.put(MediaStore.Video.Media.DISPLAY_NAME,
                    "Bunny_Daily_Reel_" + System.currentTimeMillis() + ".mp4");
            values.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
            values.put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/Bunny");
            values.put(MediaStore.Video.Media.IS_PENDING, 1);
            uri = c.getContentResolver().insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values);
            if (uri == null) throw new java.io.IOException("Unable to create Gallery entry");

            long total = 0;
            try (InputStream in = dl.getInputStream();
                 OutputStream out = c.getContentResolver().openOutputStream(uri)) {
                if (out == null) throw new java.io.IOException("Gallery output stream unavailable");
                byte[] buffer = new byte[8192];
                int n;
                while ((n = in.read(buffer)) != -1) {
                    if (isStopped()) throw new java.io.IOException("Work cancelled");
                    total += n;
                    if (total > MAX_VIDEO_BYTES) throw new java.io.IOException("MP4 exceeded 250 MiB limit");
                    out.write(buffer, 0, n);
                }
                if (total == 0) throw new java.io.IOException("Downloaded MP4 is empty");
            }

            ContentValues done = new ContentValues();
            done.put(MediaStore.Video.Media.IS_PENDING, 0);
            if (c.getContentResolver().update(uri, done, null, null) != 1) {
                throw new java.io.IOException("Unable to publish MP4 to Gallery");
            }
        } catch (Exception e) {
            if (uri != null) getApplicationContext().getContentResolver().delete(uri, null, null);
            throw e;
        } finally {
            dl.disconnect();
        }
    }
}
