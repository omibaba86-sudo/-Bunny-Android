package com.example.myapplication;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;

import java.util.Arrays;

/**
 * Lightweight local voice gate.
 * This is NOT a cryptographic biometric system. It stores a compact
 * spectral voice signature locally and compares future samples against it.
 */
public final class OwnerVoiceVerifier {
    private static final String PREFS = "bunny_owner_voice";
    private static final String KEY_PROFILE = "profile";
    private static final int SAMPLE_RATE = 16000;
    private static final int CHANNEL = AudioFormat.CHANNEL_IN_MONO;
    private static final int FORMAT = AudioFormat.ENCODING_PCM_16BIT;
    private static final int FRAME = 256;
    private static final int HOP = 128;
    private static final int BANDS = 20;

    private OwnerVoiceVerifier() {}

    public static boolean isEnrolled(Context context) {
        return getProfile(context) != null;
    }

    public static boolean enroll(Context context, int samples, int durationMs,
                                 Progress progress) {
        float[] sum = null;
        int good = 0;
        for (int i = 0; i < samples; i++) {
            if (progress != null) progress.onStep(i + 1, samples);
            try { Thread.sleep(1100); } catch (InterruptedException ignored) {}
            float[] f = recordFeatures(durationMs);
            if (f == null) return false;
            if (sum == null) sum = new float[f.length];
            for (int j = 0; j < f.length; j++) sum[j] += f[j];
            good++;
        }
        if (good == 0 || sum == null) return false;
        for (int j = 0; j < sum.length; j++) sum[j] /= good;
        normalize(sum);
        saveProfile(context, sum);
        return true;
    }

    public static boolean verify(Context context, int durationMs) {
        float[] profile = getProfile(context);
        if (profile == null) return false;
        float[] current = recordFeatures(durationMs);
        if (current == null) return false;
        normalize(current);
        return cosine(profile, current) >= 0.90f;
    }

    private static float[] recordFeatures(int durationMs) {
        int min = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL, FORMAT);
        if (min <= 0) return null;
        int bufferSize = Math.max(min * 2, 4096);
        AudioRecord record = null;
        short[] audio = new short[(SAMPLE_RATE * durationMs) / 1000];
        int offset = 0;
        try {
            record = new AudioRecord(MediaRecorder.AudioSource.MIC, SAMPLE_RATE,
                    CHANNEL, FORMAT, bufferSize);
            if (record.getState() != AudioRecord.STATE_INITIALIZED) return null;
            record.startRecording();
            while (offset < audio.length) {
                int n = record.read(audio, offset, audio.length - offset);
                if (n <= 0) return null;
                offset += n;
            }
        } catch (Exception e) {
            return null;
        } finally {
            if (record != null) {
                try { record.stop(); } catch (Exception ignored) {}
                record.release();
            }
        }
        return extract(audio);
    }

    private static float[] extract(short[] pcm) {
        float[] out = new float[BANDS];
        int frames = 0;
        double[] re = new double[FRAME];
        double[] im = new double[FRAME];
        for (int start = 0; start + FRAME <= pcm.length; start += HOP) {
            double rms = 0;
            for (int i = 0; i < FRAME; i++) {
                double w = 0.5 - 0.5 * Math.cos(2.0 * Math.PI * i / (FRAME - 1));
                re[i] = pcm[start + i] * w;
                im[i] = 0;
                rms += re[i] * re[i];
            }
            rms = Math.sqrt(rms / FRAME);
            if (rms < 250) continue;
            fft(re, im);
            for (int b = 0; b < BANDS; b++) {
                int lo = 2 + b * 5;
                int hi = Math.min(lo + 5, FRAME / 2 - 1);
                double energy = 0;
                for (int k = lo; k <= hi; k++) {
                    energy += re[k] * re[k] + im[k] * im[k];
                }
                out[b] += (float)Math.log1p(energy);
            }
            frames++;
        }
        if (frames < 3) return null;
        for (int i = 0; i < out.length; i++) out[i] /= frames;
        return out;
    }

    private static void fft(double[] re, double[] im) {
        int n = re.length;
        for (int i = 1, j = 0; i < n; i++) {
            int bit = n >> 1;
            for (; (j & bit) != 0; bit >>= 1) j ^= bit;
            j ^= bit;
            if (i < j) {
                double t = re[i]; re[i] = re[j]; re[j] = t;
                t = im[i]; im[i] = im[j]; im[j] = t;
            }
        }
        for (int len = 2; len <= n; len <<= 1) {
            double ang = -2.0 * Math.PI / len;
            double wlenRe = Math.cos(ang);
            double wlenIm = Math.sin(ang);
            for (int i = 0; i < n; i += len) {
                double wRe = 1, wIm = 0;
                for (int j = 0; j < len / 2; j++) {
                    int u = i + j, v = i + j + len / 2;
                    double vRe = re[v] * wRe - im[v] * wIm;
                    double vIm = re[v] * wIm + im[v] * wRe;
                    re[v] = re[u] - vRe;
                    im[v] = im[u] - vIm;
                    re[u] += vRe;
                    im[u] += vIm;
                    double nextRe = wRe * wlenRe - wIm * wlenIm;
                    wIm = wRe * wlenIm + wIm * wlenRe;
                    wRe = nextRe;
                }
            }
        }
    }

    private static void normalize(float[] v) {
        float mean = 0;
        for (float x : v) mean += x;
        mean /= v.length;
        float norm = 0;
        for (int i = 0; i < v.length; i++) {
            v[i] -= mean;
            norm += v[i] * v[i];
        }
        norm = (float)Math.sqrt(norm);
        if (norm < 1e-6f) return;
        for (int i = 0; i < v.length; i++) v[i] /= norm;
    }

    private static float cosine(float[] a, float[] b) {
        float dot = 0;
        for (int i = 0; i < Math.min(a.length, b.length); i++) dot += a[i] * b[i];
        return dot;
    }

    private static void saveProfile(Context c, float[] p) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < p.length; i++) {
            if (i > 0) s.append(',');
            s.append(p[i]);
        }
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY_PROFILE, s.toString()).apply();
    }

    private static float[] getProfile(Context c) {
        String s = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_PROFILE, null);
        if (s == null || s.isEmpty()) return null;
        String[] parts = s.split(",");
        float[] p = new float[parts.length];
        try {
            for (int i = 0; i < parts.length; i++) p[i] = Float.parseFloat(parts[i]);
            return p;
        } catch (Exception e) { return null; }
    }

    public interface Progress { void onStep(int step, int total); }
}
 