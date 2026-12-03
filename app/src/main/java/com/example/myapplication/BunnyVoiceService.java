package com.example.myapplication;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.Manifest;
import androidx.core.content.ContextCompat;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;

import java.util.ArrayList;
import java.util.Locale;

public class BunnyVoiceService extends Service {

    private static final String CHANNEL_ID =
            "bunny_voice_channel";

    private static final int NOTIFICATION_ID = 1001;
    public static final String ACTION_RESUME_LISTENING = "com.example.myapplication.action.RESUME_LISTENING";

    private SpeechRecognizer speechRecognizer;

    private Intent recognizerIntent;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private boolean listening = false;
    private boolean wakeDetected = false;
    private boolean openingBunny = false;
    private boolean destroyed = false;

    @Override
    public void onCreate() {
        super.onCreate();

        // Android 14+ requires the runtime microphone permission for this foreground service.
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            stopSelf();
            return;
        }

        createNotificationChannel();

        Notification notification =
                new Notification.Builder(
                        this,
                        CHANNEL_ID
                )
                        .setContentTitle("Bunny")
                        .setContentText(
                                "Bunny is listening for Hey Bunny"
                        )
                        .setSmallIcon(
                                android.R.drawable.ic_btn_speak_now
                        )
                        .setOngoing(true)
                        .build();

        startForeground(
                NOTIFICATION_ID,
                notification
        );

        setupSpeechRecognizer();

        handler.postDelayed(
                this::startListening,
                500
        );
    }

    // =========================================================
    // SPEECH RECOGNIZER
    // =========================================================

    private void setupSpeechRecognizer() {

        if (destroyed) {
            return;
        }

        if (!SpeechRecognizer
                .isRecognitionAvailable(this)) {

            return;
        }

        destroyRecognizer();

        try {

            speechRecognizer =
                    SpeechRecognizer
                            .createSpeechRecognizer(this);

            speechRecognizer.setRecognitionListener(
                    new RecognitionListener() {

                        @Override
                        public void onReadyForSpeech(
                                Bundle params) {

                            listening = true;
                        }

                        @Override
                        public void onBeginningOfSpeech() {
                        }

                        @Override
                        public void onRmsChanged(
                                float rmsdB) {
                        }

                        @Override
                        public void onBufferReceived(
                                byte[] buffer) {
                        }

                        @Override
                        public void onEndOfSpeech() {

                            listening = false;
                        }

                        @Override
                        public void onError(
                                int error) {

                            listening = false;

                            if (!destroyed &&
                                    !wakeDetected &&
                                    !openingBunny) {

                                restartListening();
                            }
                        }

                        @Override
                        public void onResults(
                                Bundle results) {

                            listening = false;

                            if (destroyed ||
                                    openingBunny ||
                                    wakeDetected) {

                                return;
                            }

                            ArrayList<String> matches =
                                    results.getStringArrayList(
                                            SpeechRecognizer
                                                    .RESULTS_RECOGNITION
                                    );

                            if (matches != null) {

                                for (String text :
                                        matches) {

                                    if (isWakeWord(text)) {

                                        openBunny();

                                        return;
                                    }
                                }
                            }

                            restartListening();
                        }

                        @Override
                        public void onPartialResults(
                                Bundle partialResults) {

                            if (destroyed ||
                                    openingBunny ||
                                    wakeDetected) {

                                return;
                            }

                            ArrayList<String> matches =
                                    partialResults
                                            .getStringArrayList(
                                                    SpeechRecognizer
                                                            .RESULTS_RECOGNITION
                                            );

                            if (matches == null) {
                                return;
                            }

                            for (String text :
                                    matches) {

                                if (isWakeWord(text)) {

                                    openBunny();

                                    return;
                                }
                            }
                        }

                        @Override
                        public void onEvent(
                                int eventType,
                                Bundle params) {
                        }
                    }
            );

            recognizerIntent =
                    new Intent(
                            RecognizerIntent
                                    .ACTION_RECOGNIZE_SPEECH
                    );

            recognizerIntent.putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent
                            .LANGUAGE_MODEL_FREE_FORM
            );

            recognizerIntent.putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE,
                    "mr-IN"
            );

            recognizerIntent.putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE,
                    "mr-IN"
            );

            recognizerIntent.putExtra(
                    RecognizerIntent.EXTRA_PARTIAL_RESULTS,
                    true
            );

            recognizerIntent.putExtra(
                    RecognizerIntent.EXTRA_MAX_RESULTS,
                    5
            );

            recognizerIntent.putExtra(
                    RecognizerIntent.EXTRA_PREFER_OFFLINE,
                    false
            );

        } catch (Exception e) {

            speechRecognizer = null;
            recognizerIntent = null;
        }
    }

    // =========================================================
    // LISTEN
    // =========================================================

    private void startListening() {

        if (destroyed ||
                wakeDetected ||
                openingBunny) {

            return;
        }

        if (speechRecognizer == null ||
                recognizerIntent == null) {

            setupSpeechRecognizer();
        }

        if (speechRecognizer == null ||
                recognizerIntent == null) {

            restartListening();
            return;
        }

        if (listening) {
            return;
        }

        try {

            speechRecognizer.startListening(
                    recognizerIntent
            );

            listening = true;

        } catch (Exception e) {

            listening = false;

            restartListening();
        }
    }

    // =========================================================
    // RESTART
    // =========================================================

    private void restartListening() {

        if (destroyed ||
                wakeDetected ||
                openingBunny) {

            return;
        }

        handler.removeCallbacksAndMessages(null);

        handler.postDelayed(
                () -> {

                    if (destroyed ||
                            wakeDetected ||
                            openingBunny) {

                        return;
                    }

                    setupSpeechRecognizer();
                    startListening();

                },
                700
        );
    }

    // =========================================================
    // WAKE WORD
    // =========================================================

    private boolean isWakeWord(
            String text) {

        if (text == null) {
            return false;
        }

        String value =
                text.toLowerCase(
                        Locale.ROOT
                ).trim();

        value =
                value.replace(
                        ",",
                        " "
                );

        value =
                value.replace(
                        "  ",
                        " "
                );

        /*
         * English
         */
        if (value.equals("bunny") ||
                value.startsWith("bunny ") ||
                value.contains("hey bunny")) {

            return true;
        }

        /*
         * Marathi / Hindi speech recognition
         */
        if (value.equals("बनी") ||
                value.startsWith("बनी ") ||
                value.contains("हे बनी") ||
                value.contains("हे बनी")) {

            return true;
        }

        /*
         * Sometimes Google recognition produces
         * slightly different spacing.
         */
        if (value.contains("हे") &&
                value.contains("बनी")) {

            return true;
        }

        return false;
    }

    // =========================================================
    // OPEN BUNNY
    // =========================================================

    private void openBunny() {

        if (destroyed ||
                openingBunny) {

            return;
        }

        openingBunny = true;
        wakeDetected = true;
        listening = false;

        destroyRecognizer();

        Intent intent =
                new Intent(
                        this,
                        MainActivity.class
                );

        intent.putExtra(
                "WAKE_BUNNY",
                true
        );

        intent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP
                        | Intent.FLAG_ACTIVITY_CLEAR_TOP
        );

        try {

            startActivity(intent);

        } catch (Exception e) {

            /*
             * जर Activity उघडली नाही तर
             * background listener परत सुरू.
             */
            openingBunny = false;
            wakeDetected = false;

            restartListening();
        }
    }

    // =========================================================
    // DESTROY RECOGNIZER
    // =========================================================

    private void destroyRecognizer() {

        if (speechRecognizer != null) {

            try {
                speechRecognizer.cancel();
            } catch (Exception ignored) {
            }

            try {
                speechRecognizer.destroy();
            } catch (Exception ignored) {
            }

            speechRecognizer = null;
        }

        listening = false;
    }

    // =========================================================
    // NOTIFICATION CHANNEL
    // =========================================================

    private void createNotificationChannel() {

        if (Build.VERSION.SDK_INT >=
                Build.VERSION_CODES.O) {

            NotificationChannel channel =
                    new NotificationChannel(
                            CHANNEL_ID,
                            "Bunny Voice Assistant",
                            NotificationManager
                                    .IMPORTANCE_LOW
                    );

            channel.setDescription(
                    "Bunny background voice assistant"
            );

            NotificationManager manager =
                    getSystemService(
                            NotificationManager.class
                    );

            if (manager != null) {

                manager.createNotificationChannel(
                        channel
                );
            }
        }
    }

    // =========================================================
    // SERVICE COMMAND
    // =========================================================

    @Override
    public int onStartCommand(
            Intent intent,
            int flags,
            int startId) {

        if (intent != null && ACTION_RESUME_LISTENING.equals(intent.getAction())) {
            wakeDetected = false;
            openingBunny = false;
            listening = false;
            restartListening();
            return START_STICKY;
        }

        if (!destroyed &&
                !wakeDetected &&
                !openingBunny &&
                !listening) {

            if (speechRecognizer == null) {

                setupSpeechRecognizer();
            }

            startListening();
        }

        return START_STICKY;
    }

    // =========================================================
    // SERVICE DESTROY
    // =========================================================

    @Override
    public void onDestroy() {

        destroyed = true;
        wakeDetected = true;
        openingBunny = true;
        listening = false;

        handler.removeCallbacksAndMessages(
                null
        );

        destroyRecognizer();

        super.onDestroy();
    }

    // =========================================================
    // BIND
    // =========================================================

    @Override
    public IBinder onBind(
            Intent intent) {

        return null;
    }
}