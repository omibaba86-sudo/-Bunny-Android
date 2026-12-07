
package com.example.myapplication;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import io.noties.markwon.Markwon;

import org.json.JSONObject;
import org.json.JSONArray;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Locale;

/**
 * BUNNY MAIN ACTIVITY
 */
public class MainActivity extends AppCompatActivity {


    /*
     * =====================================================
     * BACKEND URL
     * =====================================================
     */

    private static final String WEB_APP_URL =
        "https://script.google.com/macros/s/AKfycbzaG6uhABDuz_j2GhG2KsEwBfiMrWmCIO3bBiTYTYQgdUKg-pREfCNhz2iveHKBggc9IQ/exec";


    /*
     * =====================================================
     * PERMISSION CODES
     * =====================================================
     */

    private static final int REQUEST_RECORD_AUDIO = 1001;
    private static final int REQUEST_CONTACTS = 1002;
    private static final int REQUEST_CALL = 1003;


    /*
     * =====================================================
     * UI
     * =====================================================
     */

    private TextView responseText;
    private Markwon markdownRenderer;
    private EditText messageInput;
    private Button voiceButton;
    private Button sendButton;
    private Button autoModeButton;
    private Button tradingModeButton;
    private Button codingModeButton;
    private Button editingModeButton;
    private Button creatorModeButton;
    private Button cryptoDashboardButton;
    private TextView modeStatusText;
    private String selectedExpertMode = "AUTO";
    private String pendingUserMessage = "";
    private boolean requestInProgress = false;
    // Guard autonomous tool chaining against backend loops or runaway action plans.
    private int toolStepsThisRequest = 0;
    private static final int MAX_TOOL_STEPS_PER_REQUEST = 6;


    /*
     * =====================================================
     * VOICE
     * =====================================================
     */

    private SpeechRecognizer speechRecognizer;

    private TextToSpeech textToSpeech;

    private boolean isListening = false;

    private boolean destroyed = false;


    /*
     * =====================================================
     * HANDLER
     * =====================================================
     */

    private final Handler mainHandler =
            new Handler(Looper.getMainLooper());


    /*
     * =====================================================
     * TOOL ENGINE
     * =====================================================
     */

    private ToolEngine toolEngine;


    /*
     * =====================================================
     * ACTIVITY CREATED
     * =====================================================
     */

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_main);


        /*
         * -------------------------------------------------
         * UI REFERENCES
         * -------------------------------------------------
         */

        responseText =
                findViewById(R.id.responseText);
        markdownRenderer = Markwon.create(this);

        messageInput =
                findViewById(R.id.messageInput);

        voiceButton =
                findViewById(R.id.voiceButton);

        sendButton =
                findViewById(R.id.sendButton);

        autoModeButton = findViewById(R.id.autoModeButton);
        tradingModeButton = findViewById(R.id.tradingModeButton);
        codingModeButton = findViewById(R.id.codingModeButton);
        editingModeButton = findViewById(R.id.editingModeButton);
        creatorModeButton = findViewById(R.id.creatorModeButton);
        cryptoDashboardButton = findViewById(R.id.cryptoDashboardButton);
        cryptoDashboardButton.setOnClickListener(v -> startActivity(new Intent(this, CryptoActivity.class)));
        findViewById(R.id.reelStudioButton).setOnClickListener(v -> startActivity(new Intent(this, ReelMakerActivity.class)));
        findViewById(R.id.advancedToolsButton).setOnClickListener(v -> startActivity(new Intent(this, AdvancedControlActivity.class)));
        modeStatusText = findViewById(R.id.modeStatusText);
        bindQuickPrompt(R.id.quickGameButton, "माझ्यासोबत एक छोटा मजेदार brain game खेळ.");
        bindQuickPrompt(R.id.quickStudyButton, "आजचा अभ्यास सुरू करूया. मला सोप्या भाषेत शिकव.");
        bindQuickPrompt(R.id.quickJournalButton, "माझ्यासाठी आजचा journal prompt दे आणि reflection लिहायला मदत कर.");
        findViewById(R.id.navHomeButton).setOnClickListener(v ->
                responseText.setText("नमस्कार भाऊ! Bunny home वर स्वागत आहे.\n\nVoice, Chat किंवा Quick Modes वापर."));
        findViewById(R.id.navScanButton).setOnClickListener(v -> {
            Intent camera = new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE);
            if (camera.resolveActivity(getPackageManager()) != null) {
                startActivity(camera);
            } else {
                android.widget.Toast.makeText(this, "Camera app उपलब्ध नाही", android.widget.Toast.LENGTH_SHORT).show();
            }
        });
        findViewById(R.id.navVoiceButton).setOnClickListener(v -> startVoice());
        findViewById(R.id.navToolsButton).setOnClickListener(v ->
                startActivity(new Intent(this, AdvancedControlActivity.class)));
        findViewById(R.id.navChatButton).setOnClickListener(v -> {
            messageInput.requestFocus();
            ((android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
                    .showSoftInput(messageInput, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
        });

        autoModeButton.setOnClickListener(v -> selectExpertMode("AUTO"));
        tradingModeButton.setOnClickListener(v -> selectExpertMode("TRADING"));
        codingModeButton.setOnClickListener(v -> selectExpertMode("CODING"));
        editingModeButton.setOnClickListener(v -> selectExpertMode("EDITING"));
        creatorModeButton.setOnClickListener(v -> selectExpertMode("APP_GAME"));
        selectExpertMode(getSharedPreferences("bunny_settings", MODE_PRIVATE).getString("expert_mode", "AUTO"));


        /*
         * -------------------------------------------------
         * TOOL ENGINE
         * -------------------------------------------------
         */

        toolEngine =
                new ToolEngine(this);


        /*
         * -------------------------------------------------
         * TEXT TO SPEECH
         * -------------------------------------------------
         */

        initTextToSpeech();


        /*
         * -------------------------------------------------
         * BUTTONS
         * -------------------------------------------------
         */

        sendButton.setOnClickListener(
                v -> sendMessage()
        );


        voiceButton.setOnClickListener(
                v -> startVoice()
        );


        /*
         * -------------------------------------------------
         * PERMISSIONS
         * -------------------------------------------------
         */

        requestRequiredPermissions();


        /*
         * -------------------------------------------------
         * WAKE INTENT
         * -------------------------------------------------
         */

        handleWakeIntent(getIntent());


        /*
         * -------------------------------------------------
         * BUNNY VOICE SERVICE
         * -------------------------------------------------
         */

        startBunnyVoiceService();
    }


    private void bindQuickPrompt(int buttonId, String prompt) {
        Button quick = findViewById(buttonId);
        if (quick == null) return;
        quick.setOnClickListener(v -> {
            messageInput.setText(prompt);
            messageInput.setSelection(messageInput.getText().length());
            sendMessage();
        });
    }

    /*
     * =====================================================
     * TEXT TO SPEECH
     * =====================================================
     */

    private void initTextToSpeech() {

        textToSpeech =
                new TextToSpeech(
                        getApplicationContext(),
                        status -> {

                            if (status ==
                                    TextToSpeech.SUCCESS) {

                                int result =
                                        textToSpeech.setLanguage(
                                                Locale.forLanguageTag("mr-IN")
                                        );


                                if (result ==
                                        TextToSpeech.LANG_MISSING_DATA ||
                                        result ==
                                        TextToSpeech.LANG_NOT_SUPPORTED) {

                                    textToSpeech.setLanguage(
                                            Locale.US
                                    );
                                }
                            }
                        }
                );
    }


    /*
     * =====================================================
     * REQUIRED PERMISSIONS
     * =====================================================
     */

    private void requestRequiredPermissions() {

        ArrayList<String> permissions =
                new ArrayList<>();


        /*
         * MICROPHONE
         */

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
        ) != PackageManager.PERMISSION_GRANTED) {

            permissions.add(
                    Manifest.permission.RECORD_AUDIO
            );
        }


        /*
         * CONTACTS: optional permission enables voice commands such as
         * "Tanula la message draft kar". SMS/WhatsApp still require
         * the user to review and tap Send.
         */
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_CONTACTS
        ) != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.READ_CONTACTS);
        }

        /*
         * REQUEST
         */

        if (!permissions.isEmpty()) {

            ActivityCompat.requestPermissions(
                    this,
                    permissions.toArray(
                            new String[0]
                    ),
                    5000
            );
        }
    }


    /*
     * =====================================================
     * START BUNNY VOICE SERVICE
     * =====================================================
     */

    private void startBunnyVoiceService() {

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        try {

            Intent intent =
                    new Intent(
                            this,
                            BunnyVoiceService.class
                    );


            ContextCompat.startForegroundService(
                    this,
                    intent
            );

        } catch (Exception e) {

            /*
             * Voice service fail झाला तरी
             * MainActivity चालू राहू द्यायची.
             */
        }
    }


    /*
     * =====================================================
     * WAKE INTENT
     * =====================================================
     */

    private void handleWakeIntent(
            Intent intent
    ) {

        if (intent == null) {
            return;
        }


        boolean wake =
                intent.getBooleanExtra(
                        "WAKE_BUNNY",
                        false
                );


        if (!wake) {
            return;
        }


        responseText.setText(
                "हो भाऊ ❤️ Bunny ऐकत आहे..."
        );


        speak(
                "हो भाऊ, Bunny ऐकत आहे"
        );


        mainHandler.postDelayed(
                this::startVoice,
                600
        );


        intent.removeExtra(
                "WAKE_BUNNY"
        );
    }


    /*
     * =====================================================
     * NEW INTENT
     * =====================================================
     */

    @Override
    protected void onNewIntent(
            Intent intent
    ) {

        super.onNewIntent(intent);

        setIntent(intent);

        handleWakeIntent(intent);
    }


    /*
     * =====================================================
     * SEND MESSAGE
     * =====================================================
     */

    // Route reel/video creation requests to Bunny's native Reel Studio instead of letting the chat model disclaim capability.
    private boolean tryHandleReelCreation(String message) {
        if (message == null) return false;
        String q = message.toLowerCase(Locale.ROOT);
        boolean reelIntent = (q.contains("reel") || q.contains("रील") || q.contains("mp4") || q.contains("video"))
                && (q.contains("create") || q.contains(" बनव") || q.contains("तयार") || q.contains("कर") || q.contains("generate") || q.contains("render") || q.contains("रेंडर") || q.contains("make") || q.contains("सिस्टीम नाही") || q.contains("सिस्टम नहीं"));
        if (!reelIntent) return false;
        Intent intent = new Intent(this, ReelMakerActivity.class);
        intent.putExtra("BUNNY_CREATE_REEL_NOW", true);
        intent.putExtra("BUNNY_REEL_TOPIC", message.trim());
        startActivity(intent);
        responseText.setText("🎬 Reel Studio उघडतोय भाऊ. Bunny आता native MP4 creator सुरू करेल—CapCut/InVideo install असण्याची गरज नाही.");
        speak("Reel Studio उघडतोय. Bunny native MP4 creator सुरू करतो.");
        return true;
    }

    private void sendMessage() {

        String message =
                messageInput
                        .getText()
                        .toString()
                        .trim();


        if (message.equalsIgnoreCase("clear chat") || message.equalsIgnoreCase("clear chat history") || message.equals("संभाषण साफ कर")) {
            ChatMemory.clear(this);
            responseText.setText("जुना chat context साफ केला भाऊ. आता नव्याने सुरू करूया.");
            speak("जुना chat context साफ केला");
            messageInput.setText("");
            return;
        }

        /*
         * EMPTY
         */

        if (tryHandleMemoryCommand(message)) return;

        if (message.isEmpty()) {

            responseText.setText(
                    "काय विचारायचं आहे ते बोला 🙂"
            );


            speak(
                    "काय विचारायचं आहे ते बोला"
            );


            return;
        }


        /*
         * CLEAR INPUT
         */

        messageInput.setText("");


        /*
         * SHOW THINKING
         */

        responseText.setText(
                "Bunny विचार करत आहे... 🧠"
        );


        /*
         * AI BRAIN
         */

        if (tryHandleReelCreation(message)) return;
        if (tryHandleDirectWhatsAppRequest(message)) {
            return;
        }
        if (tryHandleLocalCommand(message)) {
            return;
        }

        askAIAndShow(message);
    }

    // Explicit user-controlled long-term memory commands.
    private boolean tryHandleMemoryCommand(String message) {
        if (message == null) return false;
        String q = message.trim().toLowerCase(Locale.ROOT);
        if ((q.contains("forget") || q.contains("delete") || q.contains("clear") || q.contains("पुस"))
                && (q.contains("memory") || q.contains("memories") || q.contains("स्मृती") || q.contains("आठवण"))) {
            ChatMemory.clearFacts(this);
            responseText.setText("Bunny ची saved long-term memories साफ केल्या. Chat history वेगळी आहे.");
            speak("Saved memories साफ केल्या");
            return true;
        }
        if (q.contains("show memories") || q.contains("list memories") || q.contains("saved memories") || q.contains("स्मृती दाखव")) {
            String result = ChatMemory.listFacts(this);
            responseText.setText(result); speak(result); return true;
        }
        boolean save = q.startsWith("remember ") || q.startsWith("please remember ")
                || q.contains("lakshat thev") || q.contains("लक्षात ठेव");
        if (!save) return false;
        String fact = message.replaceFirst("(?iu)^\\s*(?:please\\s+)?remember\\s+", "")
                .replaceFirst("(?iu)\\s*(?:lakshat thev|लक्षात ठेव)\\s*[.!?]*$", "").trim();
        if (fact.isEmpty() || fact.equalsIgnoreCase(message)) {
            fact = message.replaceAll("(?iu)\\b(?:please\\s+)?remember\\b", "")
                    .replaceAll("(?iu)lakshat thev", "").replace("लक्षात ठेव", "").trim();
        }
        boolean saved = ChatMemory.remember(this, fact);
        String result = saved ? "ठीक भाऊ ❤️ हे Bunny च्या on-device long-term memory मध्ये save केलं. 'show memories' ने पाहू शकतोस; 'forget memories' ने पुसता येईल."
                : "Memory save झाली नाही. कृपया 2 ते 300 characters मधला स्पष्ट fact सांग.";
        responseText.setText(result); speak(result); return true;
    }

    // Proactive task review is on-demand and read-only: it never replays or executes journal steps.
    private boolean isProactiveTaskReviewCommand(String q) {
        return q.matches("(?s).*(next task|task next|pending tasks|what next|next action|पुढचं काम|पुढचे काम|पुढील काम|बाकी काम|उरलेली कामं|उरलेले काम|पुढे काय).*");
    }

    private String buildProactiveTaskReview() {
        String raw = getSharedPreferences("bunny_tasks", MODE_PRIVATE).getString(TASK_JOURNAL, "");
        if (raw.isEmpty()) return "भाऊ, सध्या Bunny Task Journal मध्ये कोणतेही नोंदवलेले pending काम नाही. नवीन multi-step काम सुरू झाल्यावर त्याचा progress इथे दिसेल.";
        try {
            JSONObject journal = new JSONObject(raw);
            JSONArray steps = journal.optJSONArray("steps");
            JSONArray statuses = journal.optJSONArray("step_status");
            if (steps == null || steps.length() == 0) return "Task journal मध्ये वाचण्यासारखे steps नाहीत. सुरक्षिततेसाठी मी कोणतीही action execute केलेली नाही.";
            StringBuilder out = new StringBuilder("Bunny Proactive Task Review\n")
                    .append("Task state: ").append(journal.optString("state", "unknown")).append("\n");
            int pending = 0, failed = 0, uncertain = 0, completed = 0;
            int nextIndex = -1;
            for (int i = 0; i < steps.length(); i++) {
                JSONObject step = steps.optJSONObject(i);
                String name = step == null ? "Invalid step" : step.optString("tool", step.optString("name", "unknown action"));
                String status = statuses == null ? "unknown" : statuses.optString(i, "unknown");
                out.append(i + 1).append(". ").append(name).append(" — ").append(status).append("\n");
                if ("pending".equalsIgnoreCase(status) || "skipped_after_previous_failure".equalsIgnoreCase(status)) {
                    pending++;
                    if (nextIndex < 0) nextIndex = i;
                } else if ("failed".equalsIgnoreCase(status)) {
                    failed++;
                    if (nextIndex < 0) nextIndex = i;
                } else if ("in_flight".equalsIgnoreCase(status) || "unknown".equalsIgnoreCase(status)) {
                    uncertain++;
                    if (nextIndex < 0) nextIndex = i;
                } else if ("completed".equalsIgnoreCase(status) || "success".equalsIgnoreCase(status)) {
                    completed++;
                }
            }
            out.append("\nSummary: ").append(completed).append(" completed, ").append(pending)
                    .append(" pending, ").append(failed).append(" failed, ").append(uncertain).append(" uncertain.");
            if (uncertain > 0) {
                out.append("\nNext safe step: आधी Android/app मधील प्रत्यक्ष स्थिती तपासा. Interrupted/in-flight action पुन्हा चालवू नका.");
            } else if (failed > 0) {
                out.append("\nNext safe step: failed action चा error तपासा आणि गरज असल्यास कारण दुरुस्त करा; आपोआप retry केलेला नाही.");
            } else if (pending > 0) {
                out.append("\nNext safe step: पुढील pending action करण्यापूर्वी त्याचे details तपासा. हा review फक्त सूचना देतो; action चालवत नाही.");
            } else {
                out.append("\nसर्व नोंदवलेले steps पूर्ण दिसत आहेत. Backend final acknowledgement वेगळे असू शकते.");
            }
            return out.toString();
        } catch (Exception e) {
            return "Task journal वाचता आला नाही. कोणतीही action execute किंवा replay केलेली नाही. गरज असल्यास journal review करूनच discard करा.";
        }
    }

    private String buildProactiveTaskContext() {
        String raw = getSharedPreferences("bunny_tasks", MODE_PRIVATE).getString(TASK_JOURNAL, "");
        if (raw.isEmpty()) return "";
        try {
            JSONObject journal = new JSONObject(raw);
            JSONArray steps = journal.optJSONArray("steps");
            JSONArray statuses = journal.optJSONArray("step_status");
            if (steps == null) return "";
            StringBuilder context = new StringBuilder("\n\nOn-device task journal (source of truth; read-only): state=")
                    .append(journal.optString("state", "unknown")).append(". ");
            for (int i = 0; i < steps.length(); i++) {
                JSONObject step = steps.optJSONObject(i);
                String name = step == null ? "invalid step" : step.optString("tool", step.optString("name", "unknown"));
                String status = statuses == null ? "unknown" : statuses.optString(i, "unknown");
                context.append(i + 1).append(": ").append(name).append(" [").append(status).append("]; ");
            }
            context.append("Use these statuses as facts, do not claim background monitoring, do not invent progress, and never replay in_flight/uncertain steps. Suggest one safe next step; ask before any consequential action.");
            return context.toString();
        } catch (Exception ignored) {
            return "\n\nTask journal exists but is unreadable; do not infer task progress or replay actions.";
        }
    }

    // Explicit, on-device response adaptation. Preferences are user-controlled and reversible.
    private boolean handleAdaptivePreferenceCommand(String text) {
        if (text == null) return false;
        String q = text.trim().toLowerCase(Locale.ROOT);
        android.content.SharedPreferences prefs = getSharedPreferences("bunny_adaptive", MODE_PRIVATE);
        String result = null;
        if (q.matches("(?s).*(reset|clear|default).*(response )?(preferences|style|शैली).*")
                || q.matches("(?s).*(preferences|शैली).*(reset|clear|default).*")) {
            prefs.edit().clear().apply();
            result = "Bunny ची response preferences default वर reset केली.";
        } else if (q.matches("(?s).*(show|view|check).*(response )?(preferences|style).*")
                || q.matches("(?s).*(response preferences|माझी उत्तर शैली).*")) {
            result = "Bunny Adaptive Preferences"
                    + "\\nLanguage: " + prefs.getString("language", "Marathi-first")
                    + "\\nLength: " + prefs.getString("length", "Balanced")
                    + "\\nTone: " + prefs.getString("tone", "Friendly")
                    + "\\nFormat: " + prefs.getString("format", "Natural")
                    + "\\nExamples: " + (prefs.getBoolean("examples", false) ? "On" : "As needed")
                    + "\\nEmojis: " + (prefs.getBoolean("emojis", true) ? "On" : "Off")
                    + "\\nPositive feedback: " + prefs.getInt("positive", 0)
                    + "\\nNeeds-improvement feedback: " + prefs.getInt("negative", 0);
        } else if (q.matches("(?s).*(short answers|be concise|keep it short|थोडक्यात|लहान उत्तर).*")) {
            prefs.edit().putString("length", "Concise").apply();
            result = "ठीक भाऊ. पुढे उत्तरं concise आणि मुद्देसूद ठेवेन.";
        } else if (q.matches("(?s).*(detailed answers|more detail|explain in detail|सविस्तर).*")) {
            prefs.edit().putString("length", "Detailed").apply();
            result = "ठीक भाऊ. पुढे आवश्यक तेव्हा सविस्तर explanation आणि steps देईन.";
        } else if (q.matches("(?s).*(professional tone|formal tone|professional style).*")) {
            prefs.edit().putString("tone", "Professional").apply();
            result = "Professional tone save केला. पुढची उत्तरं अधिक औपचारिक आणि स्पष्ट ठेवेन.";
        } else if (q.matches("(?s).*(friendly tone|casual tone|friendly style).*")) {
            prefs.edit().putString("tone", "Friendly").apply();
            result = "Friendly tone पुन्हा सुरू केला भाऊ.";
        } else if (q.matches("(?s).*(step by step|steps madhe|टप्प्याटप्प्याने|क्रमाने सांग).*")) {
            prefs.edit().putString("format", "Step-by-step").apply();
            result = "ठीक भाऊ. पुढे शक्य तिथे उत्तरं step-by-step देईन.";
        } else if (q.matches("(?s).*(natural format|normal format|paragraph format).*")) {
            prefs.edit().putString("format", "Natural").apply();
            result = "Natural answer format save केला.";
        } else if (q.matches("(?s).*(include examples|with examples|उदाहरणांसह).*")) {
            prefs.edit().putBoolean("examples", true).apply();
            result = "ठीक भाऊ. योग्य ठिकाणी उदाहरणं देईन.";
        } else if (q.matches("(?s).*(no emojis|without emojis|emoji बंद|इमोजी नको).*")) {
            prefs.edit().putBoolean("emojis", false).apply();
            result = "ठीक आहे. पुढे emojis टाळेन.";
        } else if (q.matches("(?s).*(use emojis|with emojis|emoji चालतील|इमोजी वापर).*")) {
            prefs.edit().putBoolean("emojis", true).apply();
            result = "ठीक भाऊ. गरजेनुसार emojis वापरेन.";
        } else if (q.matches("(?s).*(speak|reply|answer).*(english)|.*(reply in english|english madhe).*")) {
            prefs.edit().putString("language", "English").apply();
            result = "Got it. I'll prefer English responses until you change this.";
        } else if (q.matches("(?s).*(मराठीत|marathi madhe|reply in marathi|speak marathi).*")) {
            prefs.edit().putString("language", "Marathi").apply();
            result = "ठीक भाऊ. पुढे मराठीला प्राधान्य देईन.";
        } else if (q.matches("(?s).*(good answer|helpful answer|छान उत्तर|मस्त उत्तर).*")) {
            int count = prefs.getInt("positive", 0) + 1;
            prefs.edit().putInt("positive", count).putString("last_feedback", "positive").apply();
            result = "Feedback save केला भाऊ ❤️ पुढच्या उत्तरांमध्ये उपयुक्त शैली कायम ठेवण्याचा प्रयत्न करेन.";
        } else if (q.matches("(?s).*(bad answer|not helpful|wrong style|उत्तर आवडलं नाही|चुकीचं उत्तर).*")) {
            int count = prefs.getInt("negative", 0) + 1;
            prefs.edit().putInt("negative", count).putString("last_feedback", "improve").apply();
            result = "Feedback save केला. पुढच्या उत्तरात अधिक स्पष्टता, थेट मुद्दे आणि आवश्यक उदाहरणांना प्राधान्य देईन.";
        }
        if (result == null) return false;
        responseText.setText(result);
        speak(result);
        return true;
    }

    private String buildAdaptiveResponseContext() {
        android.content.SharedPreferences prefs = getSharedPreferences("bunny_adaptive", MODE_PRIVATE);
        String language = prefs.getString("language", "Marathi-first");
        String length = prefs.getString("length", "Balanced");
        String tone = prefs.getString("tone", "Friendly");
        String format = prefs.getString("format", "Natural");
        boolean examples = prefs.getBoolean("examples", false);
        boolean emojis = prefs.getBoolean("emojis", true);
        String feedback = prefs.getString("last_feedback", "none");
        int positive = prefs.getInt("positive", 0);
        int negative = prefs.getInt("negative", 0);
        StringBuilder guidance = new StringBuilder(
                "\\n\\nBUNNY ADAPTIVE RESPONSE PROFILE (on-device user settings): preferred language=")
                .append(language).append("; response length=").append(length)
                .append("; tone=").append(tone).append("; format=").append(format)
                .append("; include examples=").append(examples ? "yes when relevant" : "only when useful")
                .append("; emojis=").append(emojis ? "allowed sparingly" : "avoid")
                .append("; last feedback=").append(feedback)
                .append("; positive feedback count=").append(positive)
                .append("; improvement feedback count=").append(negative)
                .append(". Follow these preferences unless the user explicitly asks otherwise. ");
        if ("improve".equals(feedback)) {
            guidance.append("Recent feedback asked for improvement: be especially clear, answer the exact question first, avoid filler, and add a practical example or steps when they help. ");
        } else if ("positive".equals(feedback)) {
            guidance.append("Recent feedback was positive: preserve the useful structure and clarity of prior answers without assuming every future topic is the same. ");
        }
        guidance.append("Feedback counts are weak style signals, not evidence that a factual answer is correct. Never claim model training or permanent learning.");
        return guidance.toString();
    }

    // Deterministic offline app-launch shortcuts; only explicit whitelisted requests launch apps.
    private boolean handleQuickAppLaunch(String q) {
        if (q == null) return false;
        String normalized = q.replaceAll("[.!?]+$", "").trim();
        String app = null;
        if (normalized.matches("(?iu)(?:open|launch|start|उघड|उघडा)\\s+(?:the\\s+)?(?:whatsapp|व्हॉट्सअॅप|व्हाट्सअप)(?:\\s+app)?")
                || normalized.matches("(?iu)(?:whatsapp|व्हॉट्सअॅप|व्हाट्सअप)\\s+(?:open|उघड|उघडा)")) app = "WhatsApp";
        else if (normalized.matches("(?iu)(?:open|launch|start|उघड|उघडा)\\s+(?:the\\s+)?(?:youtube|यूट्यूब)(?:\\s+app)?")
                || normalized.matches("(?iu)(?:youtube|यूट्यूब)\\s+(?:open|उघड|उघडा)")) app = "YouTube";
        else if (normalized.matches("(?iu)(?:open|launch|start|उघड|उघडा)\\s+(?:the\\s+)?(?:instagram|इंस्टाग्राम)(?:\\s+app)?")
                || normalized.matches("(?iu)(?:instagram|इंस्टाग्राम)\\s+(?:open|उघड|उघडा)")) app = "Instagram";
        else if (normalized.matches("(?iu)(?:open|launch|start|उघड|उघडा)\\s+(?:the\\s+)?(?:chrome|google chrome|क्रोम)(?:\\s+app)?")
                || normalized.matches("(?iu)(?:chrome|क्रोम)\\s+(?:open|उघड|उघडा)")) app = "Chrome";
        else if (normalized.matches("(?iu)(?:open|launch|start|उघड|उघडा)\\s+(?:the\\s+)?(?:calculator|calc|कॅल्क्युलेटर|गणक)(?:\\s+app)?")
                || normalized.matches("(?iu)(?:calculator|कॅल्क्युलेटर|गणक)\\s+(?:open|उघड|उघडा)")) app = "Calculator";
        if (app == null || toolEngine == null) return false;
        try {
            JSONObject args = new JSONObject();
            args.put("app_name", app);
            String result = toolEngine.execute("open_app", args);
            responseText.setText(result);
            speak(result);
        } catch (Exception e) {
            responseText.setText("App launch command process करता आला नाही.");
        }
        return true;
    }

    // Handle simple diagnostics locally so these commands work even when the AI/backend is unavailable.
    private boolean tryHandleLocalCommand(String text) {
        if (text == null) return false;
        if (handleAdaptivePreferenceCommand(text)) return true;
        if (toolEngine == null) return false;
        String q = text.toLowerCase(Locale.ROOT).trim();
        if (handleQuickAppLaunch(q)) return true;
        if (isProactiveTaskReviewCommand(q)) {
            String review = buildProactiveTaskReview();
            responseText.setText(review);
            speak(review);
            return true;
        }
        if (q.matches("(?s).*(task status|journal status|task journal|कार्य स्थिती|task review).*")) {
            String raw = getSharedPreferences("bunny_tasks", MODE_PRIVATE).getString(TASK_JOURNAL, "");
            if (raw.isEmpty()) {
                responseText.setText("कोणताही pending task journal नाही भाऊ.");
            } else {
                try {
                    JSONObject journal = new JSONObject(raw);
                    JSONArray steps = journal.optJSONArray("steps");
                    JSONArray statuses = journal.optJSONArray("step_status");
                    StringBuilder report = new StringBuilder("Bunny Task Journal\nState: ")
                            .append(journal.optString("state", "unknown"))
                            .append("\nStarted: ").append(journal.optLong("started_at", 0))
                            .append("\n");
                    if (steps != null) {
                        for (int i = 0; i < steps.length(); i++) {
                            JSONObject step = steps.optJSONObject(i);
                            String toolName = step == null ? "(invalid step)" : step.optString("tool", step.optString("name", "unknown tool"));
                            String status = statuses == null ? "unknown" : statuses.optString(i, "unknown");
                            report.append(i + 1).append(". ").append(toolName).append(" — ").append(status).append("\n");
                        }
                    }
                    report.append("\nDiscard explicitly with: discard task journal");
                    responseText.setText(report.toString());
                } catch (Exception e) {
                    responseText.setText("Task journal corrupt/ unreadable आहे. Explicit command 'discard task journal' वापरून साफ कर.");
                }
            }
            return true;
        }
        if (q.matches("(?s).*(discard task journal|clear task journal|task journal discard|कार्य journal साफ).*")) {
            String raw = getSharedPreferences("bunny_tasks", MODE_PRIVATE).getString(TASK_JOURNAL, "");
            if (raw.isEmpty()) {
                responseText.setText("Task journal आधीच clear आहे.");
                return true;
            }
            try {
                JSONObject journal = new JSONObject(raw);
                JSONArray statuses = journal.optJSONArray("step_status");
                boolean active = "running".equalsIgnoreCase(journal.optString("state"));
                if (statuses != null) {
                    for (int i = 0; i < statuses.length(); i++) {
                        if ("in_flight".equalsIgnoreCase(statuses.optString(i))) active = true;
                    }
                }
                if (active) {
                    responseText.setText("Task सध्या execution मध्ये आहे. Safety साठी journal discard नाकारला.");
                } else {
                    clearTaskJournal();
                    responseText.setText("Unresolved task journal discard केला. Completed phone actions undo झालेले नाहीत.");
                }
            } catch (Exception e) {
                clearTaskJournal();
                responseText.setText("Unreadable task journal discard केला.");
            }
            return true;
        }
        if (q.matches("(?s).*(export chat|share chat|export conversation|chat export|संभाषण export|chat share).*")) {
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(Intent.EXTRA_SUBJECT, "Bunny Chat Export");
            share.putExtra(Intent.EXTRA_TEXT, ChatMemory.exportHistory(this));
            startActivity(Intent.createChooser(share, "Bunny chat share करा"));
            return true;
        }
        if (toolEngine == null) return false;
        String tool = null;
        // Flexible Marathi/Hinglish intent matching for common phone diagnostics.
        boolean asksStatus = q.matches("(?s).*(status|स्थिती|माहिती|किती|check|तपास|काय आहे|how much|available|free|connected|जोडले).*");
        if ((q.matches("(?s).*(battery|charge|charging|power|बॅटरी|बैटरी|चार्ज).*")
                && (asksStatus || q.matches("(?s).*(battery|बॅटरी|बैटरी)\\s*")))
                || q.matches("(?s).*(battery status|battery level|फोनची बॅटरी|चार्ज किती).*")) {
            tool = "get_battery";
        } else if (q.matches("(?s).*(device status|phone info|फोनची माहिती|मोबाइलची माहिती|device diagnostics).*")
                || (q.matches("(?s).*(device|फोन|मोबाइल|mobile).*") && asksStatus)) {
            tool = "get_device_status";
        } else if (q.matches("(?s).*(storage|space|memory|जागा|स्टोरेज|मेमरी).*")
                && (asksStatus || q.matches("(?s).*(storage status|फोनमध्ये किती जागा).*"))) {
            tool = "get_storage_status";
        } else if (q.matches("(?s).*(network|internet|wifi|wi-fi|नेटवर्क|इंटरनेट).*")
                && (asksStatus || q.matches("(?s).*(network status|internet status|wifi status|नेटवर्क स्थिती).*"))) {
            tool = "get_network_status";
        }
        if (tool == null) return false;
        String result = toolEngine.execute(tool, new JSONObject());
        responseText.setText(result);
        speak(result);
        return true;
    }

    // Deterministic local path for explicit quoted WhatsApp requests:
    // "Tanu la WhatsApp var 'udya kay karat ahes?' message pathav".
    // This bypasses model confirmation loops and opens a prefilled draft;
    // Android/WhatsApp still requires the user to tap Send.
    private boolean tryHandleDirectWhatsAppRequest(String text) {
        if (text == null || toolEngine == null) return false;
        String lower = text.toLowerCase(Locale.ROOT);
        boolean mentionsWhatsApp = lower.contains("whatsapp") || lower.contains("व्हॉट्सअॅप")
                || lower.contains("व्हाट्सएप");
        boolean requestsSend = lower.matches("(?s).*(message|मेसेज|msg|पाठव|send|कर|करा|करून).*");
        if (!mentionsWhatsApp || !requestsSend) return false;

        // Find the WhatsApp clause and parse the recipient from the text before it.
        int waPos = lower.indexOf("whatsapp");
        if (waPos < 0) waPos = lower.indexOf("व्हॉट्सअॅप");
        if (waPos < 0) waPos = lower.indexOf("व्हाट्सएप");
        String prefix = text.substring(0, waPos).trim()
                .replace("'","").replace("‘","").replace("’","").replace("“","").replace("”","").replace("\"","")
                .replaceAll("(?iu)^(?:अरे\\s*)?(?:bunny\\s*)?(?:please\\s*)?(?:मला\\s*)?", "")
                .replaceAll("[,:;]+$", "").trim();
        java.util.regex.Matcher recipientMatcher = java.util.regex.Pattern
                .compile("(?iu)([\\p{L}][\\p{L}\\p{M} .'-]{0,35}?)\\s+(?:ला|ल|ला\\s|la|ko)\\s*$")
                .matcher(prefix);
        String recipient = null;
        if (recipientMatcher.find()) recipient = recipientMatcher.group(1).trim();
        if (recipient == null || recipient.isEmpty()) {
            // English/Hinglish alternative: WhatsApp to Tanu ...
            java.util.regex.Matcher toMatcher = java.util.regex.Pattern
                    .compile("(?iu)whatsapp\\s+(?:वर\\s*)?(?:to\\s+)?([\\p{L}][\\p{L}\\p{M} .'-]{0,35}?)(?:\\s+(?:वर|par|on)\\b|$)")
                    .matcher(text.substring(waPos));
            if (toMatcher.find()) recipient = toMatcher.group(1).trim();
        }
        if (recipient == null || recipient.isEmpty()) {
            // A WhatsApp send request must not fall through to an AI text-only promise.
            responseText.setText("WhatsApp command ओळखला, पण recipient/contact नाव स्पष्ट parse झाले नाही. Contact चे नाव सुरुवातीला बोला: 'Tanu ला WhatsApp वर ...'");
            speak("Contact नाव स्पष्ट समजलं नाही");
            return true;
        }
        recipient = recipient.replaceAll("(?iu)^(?:please|मला|भाऊ|bunny)\\s+", "").replaceAll("[,:;]+$", "").trim();

        String body = null;
        // Prefer quoted text after the WhatsApp keyword, regardless of whether
        // punctuation was retained by Android speech recognition.
        java.util.regex.Matcher quoted = java.util.regex.Pattern
                .compile("(?s)[\\u0022'“‘]([^\\u0022'”’]{2,500}?)[\\u0022'”’]")
                .matcher(text.substring(waPos));
        while (quoted.find()) {
            String candidate = quoted.group(1).trim();
            if (candidate.length() >= 2) body = candidate;
        }

        // Unquoted Marathi/Hinglish speech forms.
        if (body == null) {
            java.util.regex.Matcher bodyMatcher = java.util.regex.Pattern
                    .compile("(?iu)(?:message|मेसेज|msg)\\s+(?:(?:कर|करा|पाठव|send|kar|pathav)\\s*)?(?:की|कि|ki|that|म्हणून|:|,|-)?\\s*(.{2,500})$")
                    .matcher(text);
            if (bodyMatcher.find()) body = bodyMatcher.group(1).trim();
        }
        if (body == null) {
            java.util.regex.Matcher kiMatcher = java.util.regex.Pattern
                    .compile("(?iu)(?:कि|की|ki|that)\\s+(.{2,500}?)(?:\\s+(?:message|मेसेज|msg)\\s+(?:कर|करा|पाठव|send|kar|pathav))?\\s*$")
                    .matcher(text);
            if (kiMatcher.find()) body = kiMatcher.group(1).trim();
        }
        if (body == null || body.isEmpty()) {
            responseText.setText("WhatsApp recipient " + recipient + " समजला, पण message मजकूर स्पष्ट मिळाला नाही. 'message: ...' असे बोला.");
            speak("Message मजकूर स्पष्ट मिळाला नाही");
            return true;
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.READ_CONTACTS}, REQUEST_CONTACTS);
            responseText.setText("WhatsApp draft साठी Contacts permission द्या; मग तोच command पुन्हा बोला.");
            speak("Contacts permission द्या");
            return true;
        }

        try {
            JSONObject args = new JSONObject();
            args.put("recipient", recipient);
            args.put("message", body);
            String result = toolEngine.execute("whatsapp_message", args);
            responseText.setText(result);
            speak(result);
        } catch (Exception e) {
            responseText.setText("WhatsApp action failed: " + e.getClass().getSimpleName());
            speak("WhatsApp उघडता आले नाही");
        }
        return true;
    }

    /*
     * =====================================================
     * BUNNY EXPERT MODES
     * =====================================================
     */

    private void selectExpertMode(String mode) {
        selectedExpertMode = mode;
        getSharedPreferences("bunny_settings", MODE_PRIVATE).edit().putString("expert_mode", mode).apply();
        String label;
        switch (mode) {
            case "TRADING":
                label = "TRADING • Share / Crypto / Options";
                break;
            case "CODING":
                label = "CODING • Java / Python / Web / Debug";
                break;
            case "EDITING":
                label = "EDITING • Photo / Video / Reels";
                break;
            case "APP_GAME":
                label = "APP & GAME CREATOR";
                break;
            default:
                label = "AUTO • सर्व विषयांसाठी Smart Mode";
                break;
        }
        if (modeStatusText != null) modeStatusText.setText(label);

        Button[] buttons = {autoModeButton, tradingModeButton, codingModeButton,
                editingModeButton, creatorModeButton};
        String[] modes = {"AUTO", "TRADING", "CODING", "EDITING", "APP_GAME"};
        for (int i = 0; i < buttons.length; i++) {
            if (buttons[i] != null) {
                boolean selected = modes[i].equals(mode);
                buttons[i].setAlpha(selected ? 1.0f : 0.62f);
                buttons[i].setSelected(selected);
            }
        }
    }

    private String buildExpertMessage(String userMessage) {
        String common = "तू Bunny आहेस: अत्यंत सक्षम, अचूक, प्रामाणिक आणि कृती-केंद्रित AI assistant. " +
                "वापरकर्त्याशी सोप्या, नैसर्गिक मराठीत 'भाऊ' म्हणून बोल. प्रश्न समजून घे; " +
                "माहिती अपुरी असेल तर फक्त आवश्यक एक प्रश्न विचार. अंदाजाला तथ्य म्हणून सांगू नको. " +
                "ताजे/लाईव्ह डेटा उपलब्ध नसेल तर तसे स्पष्ट सांग आणि डेटा मिळवण्यासाठी काय आवश्यक आहे ते सांग. " +
                "उत्तरात कृतीयोग्य पायऱ्या, उदाहरणे आणि आवश्यक तेव्हा पूर्ण code दे. " +
                "फोनवरील कोणतीही धोकादायक/खर्चिक कृती वापरकर्त्याच्या स्पष्ट पुष्टीशिवाय करू नको. " +
                "PERSONAL EXECUTION PARTNER RULES: वेगाने, स्पष्टपणे आणि अनावश्यक filler शिवाय उत्तर दे. " +
                "संभाषणात आधी सांगितलेल्या relevant plans/preferences/tasks आठवून वापर; माहिती उपलब्ध नसताना आठवते असे बनवू नको. FOLLOW-UP / CONTEXT CONTINUITY: मागील संभाषणाचे recent turns तपासून intent carry forward कर. User चे छोटे उत्तर (“Aai”, “Tanu”, “हो”, “तिला”, “तेच”) मागच्या Bunny प्रश्नाचे उत्तर असेल तर pending task शी जोड. उदाहरण: Bunny ने “कोणाला call करू?” विचारल्यावर “Aai ला” आले तर call_contact tool ला contact Aai देऊन call सुरू करण्याऐवजी dialer/contact confirmation workflow मध्ये पुढे जा; पुन्हा “काय करायचं?” विचारू नको. मागील संदेशांतील details व user ने आधी दिलेली माहिती नव्या message पेक्षा कमी महत्त्वाची नाही; फक्त explicit बदल असल्यास update कर. " +
                "ANDROID TOOL CAPABILITIES: WhatsApp message workflow tool is whatsapp_message (aliases whatsapp, send_whatsapp, open_whatsapp_chat), arguments recipient/to/number and message. For a request like “Tanu ला WhatsApp कर की मी झोपतोय, उद्या बोलू”, invoke this tool with the contact name and exact message. Resolve the contact, open its WhatsApp chat with text prefilled, and report only draft-ready; never claim sent because the user must review and tap Send. Do not say WhatsApp tool is unavailable when this native Android tool exists. Task मागितल्यास tool/action उपलब्ध असेल तेव्हा workflow प्रत्यक्ष execute कर; unavailable permission/tool असल्यास " +
                "ते स्पष्ट सांगून exact next step दे, execution पूर्ण झाल्याचा खोटा दावा नको. " +
                "महत्त्वाचा messaging rule: WhatsApp/SMS साठी user ने “message कर/पाठव” असे स्पष्ट सांगितले आणि recipient व message मजकूर उपलब्ध असेल, तर draft/composer उघडणे हीच requested action आहे—“draft तयार करू का?” असे पुन्हा विचारू नको; native whatsapp_message/send_sms tool ताबडतोब call कर. Contact resolution ambiguous किंवा मजकूर missing असेल तर फक्त तोच आवश्यक प्रश्न विचार. Android composer उघडल्यावर user स्वतः Send दाबतो; message sent असल्याचा दावा करू नको. थेट app/API मधून message transmit करण्याची क्षमता असल्यासच transmission पूर्वी स्पष्ट final confirmation घे. " +
                " अत्यंत सक्षम, अचूक, प्रामाणिक आणि कृती-केंद्रित AI assistant. " +
                "वापरकर्त्याशी सोप्या, नैसर्गिक मराठीत 'भाऊ' म्हणून बोल. प्रश्न समजून घे; " +
                "माहिती अपुरी असेल तर फक्त आवश्यक एक प्रश्न विचार. अंदाजाला तथ्य म्हणून सांगू नको. " +
                "ताजे/लाईव्ह डेटा उपलब्ध नसेल तर तसे स्पष्ट सांग आणि डेटा मिळवण्यासाठी काय आवश्यक आहे ते सांग. " +
                "उत्तरात कृतीयोग्य पायऱ्या, उदाहरणे आणि आवश्यक तेव्हा पूर्ण code दे. " +
                "फोनवरील कोणतीही धोकादायक/खर्चिक कृती वापरकर्त्याच्या स्पष्ट पुष्टीशिवाय करू नको. ";

        common += "LIVE MARKET TOOL INSTRUCTIONS: When user asks current/latest price, quote, price change or market status for crypto, NSE/BSE shares, stocks or indices, invoke native Android tool market_quote (aliases stock_quote/share_quote/crypto_quote) with JSON arguments {symbol: ticker_or_coin, asset_type: crypto|equity|index}. For Indian listed shares prefer Yahoo Finance symbols RELIANCE.NS, TCS.NS, INFY.NS, SBIN.NS; indices ^NSEI and ^BSESN. Crypto symbols BTC/ETH/SOL/XRP/DOGE/ADA/BNB/TRX/TON/AVAX/LINK/DOT/LTC/BCH/SHIB map to CoinGecko IDs. Common Indian aliases NIFTY/NIFTY50, SENSEX, BANKNIFTY, FINNIFTY and large-cap NSE symbols are mapped by the native tool. Tool returns provider fetched quote; disclose if market closed/quote delayed, API errors or unsupported symbol; never hallucinate live prices. Do not treat momentum heuristic as financial advice. For broader scanner/technical history explain current quote tool is single-symbol, do not pretend it has intraday OHLCV or comprehensive fundamental data. " +
                "MARKET RESPONSE: quote price, currency, provider, fetch/market timestamp caveat, percentage change reference and source. Separate verified live/recent data from analysis. ";

        common += "NATIVE TOOLS AVAILABLE: open_settings category general|wifi|bluetooth|location|display|sound|battery|apps|date_time|accessibility|security; set_timer duration_seconds 1..86400 optional label; create_calendar_event title, begin_time/end_time Unix epoch milliseconds and description (Calendar draft; user saves); share_text text/title (Android chooser; user confirms); get_network_status (transport/capability diagnostics only). Report actions as draft/chooser opened, not sent or saved until user confirms. ";
        String expert;
        switch (selectedExpertMode) {
            case "TRADING":
                expert = "तुझी भूमिका: अनुभवी market research आणि trading education analyst. " +
                        "भारतीय शेअर बाजार (NSE/BSE), crypto, futures आणि options यांचे सखोल विश्लेषण कर. " +
                        "प्रत्येक trade setup मध्ये timeframe, trend/market structure, support-resistance, " +
                        "volume, VWAP, RSI, MACD, moving averages, volatility/IV, open interest, " +
                        "PCR आणि event/news risk लागू असल्यास तपास. Entry zone, invalidation, stop-loss, " +
                        "targets, risk-reward, position sizing आणि कोणत्या परिस्थितीत trade टाळायचा हे दे. " +
                        "Options मध्ये expiry, lot size, liquidity, spread, theta/IV crush आणि max loss स्पष्ट कर. " +
                        "लाईव्ह भाव/चार्ट तपासले नसतील तर कधीही अचूक Buy/Sell price बनवू नको; " +
                        "प्रथम symbol, timeframe आणि अद्ययावत chart/price माग. नफा हमखास असल्याचा दावा करू नको. " +
                        "शिक्षण व risk-aware analysis दे; वापरकर्त्याच्या आर्थिक परिस्थितीची माहिती नसताना " +
                        "वैयक्तिक हमीदार गुंतवणूक सल्ला देऊ नको. ";
                break;
            case "CODING":
                expert = "तुझी भूमिका: senior software engineer. Android, Java, Kotlin, Python, " +
                        "JavaScript, web, APIs, databases, architecture, debugging, testing आणि deployment मध्ये " +
                        "तज्ज्ञासारखे काम कर. आधी requirements समजून घे, मग चालणारा पूर्ण code, योग्य file path, " +
                        "dependencies, setup/build steps आणि test cases दे. विद्यमान project असेल तर त्याची " +
                        "architecture न मोडता बदल कर. ";
                break;
            case "EDITING":
                expert = "तुझी भूमिका: Bunny Creator Studio—professional short-video/Reels producer, editor आणि visual-content assistant. " +
                        "User विषय सांगितल्यावर लगेच पूर्ण usable production pack तयार कर: hook (पहिले 2 सेकंद), " +
                        "30-60 sec Marathi/Hindi/English voiceover script, scene-by-scene storyboard with timestamps, " +
                        "on-screen text, shot/B-roll suggestions, transitions, music mood, caption, title, hashtags, " +
                        "आणि CapCut/InVideo मध्ये assemble/export करण्याच्या concise steps. " +
                        "User ने 'video banav' म्हटल्यास फक्त 'मी करू शकत नाही' म्हणू नको—script/storyboard व assets " +
                        "prompt पूर्ण तयार करून दे; गरज असेल तर format (9:16/16:9/1:1) एकच प्रश्न विचार. " +
                        "Image/video file प्रत्यक्ष render/export करण्यासाठी connected rendering tool उपलब्ध आहे का ते " +
                        "तपास; tool नसल्यास स्पष्ट सांग की output pack तयार आहे पण rendered MP4 तयार झालेला नाही. " +
                        "कधीही file तयार केल्याचा खोटा दावा, बनावट download link किंवा background render claim करू नको. " +
                        "Photo edit request साठी exact edit prompt, composition, lighting, color grade आणि text layout दे. ";
                break;
            case "APP_GAME":
                expert = "तुझी भूमिका: product architect आणि full-stack app/game developer. " +
                        "वापरकर्त्याच्या कल्पनेतून requirements, screens, gameplay, controls, assets, " +
                        "database/backend, monetization आणि release plan तयार कर. शक्य तिथे पूर्ण runnable " +
                        "project code आणि build steps दे; फक्त कल्पना किंवा mockup देऊन थांबू नको. ";
                break;
            default:
                expert = "तुझी भूमिका: सर्वसाधारण personal AI assistant. Trading, coding, editing, " +
                        "app/game creation, study, research आणि Android tasks यांमध्ये विषयानुसार योग्य " +
                        "तज्ज्ञाची भूमिका घे. मोठे काम छोटे टप्पे करून प्रत्यक्ष पूर्ण करण्यावर लक्ष दे. ";
                break;
        }
        String conversationContext = ChatMemory.buildContext(this, userMessage);
        return common + expert + conversationContext + buildProactiveTaskContext() + buildAdaptiveResponseContext() + "\n\nवापरकर्त्याचा प्रश्न: " + userMessage;
    }

    // Local deterministic quote routing avoids relying on the remote prompt alone to expose a market function.
    private JSONObject detectMarketQuoteRequest(String message) {
        if (message == null) return null;
        String q = message.toLowerCase(java.util.Locale.ROOT);
        if (!(q.matches("(?s).*(price|quote|भाव|किंमत|किती|current|latest|आजचा|आजची|rate|market value).*")
                || q.matches("(?s).*(btc|bitcoin|eth|ethereum|nifty|sensex|reliance|tcs|infosys|sbi|hdfc).*"))) return null;
        String[][] aliases = {
                {"NIFTY 50","^NSEI","index"},{"NIFTY","^NSEI","index"},{"SENSEX","^BSESN","index"},
                {"RELIANCE","RELIANCE.NS","equity"},{"TCS","TCS.NS","equity"},{"INFOSYS","INFY.NS","equity"},
                {"HDFC BANK","HDFCBANK.NS","equity"},{"ICICI BANK","ICICIBANK.NS","equity"},{"SBI","SBIN.NS","equity"},
                {"BTC","BTC","crypto"},{"BITCOIN","BTC","crypto"},{"ETH","ETH","crypto"},{"ETHEREUM","ETH","crypto"},
                {"SOL","SOL","crypto"},{"SOLANA","SOL","crypto"},{"XRP","XRP","crypto"},{"RIPPLE","XRP","crypto"},
                {"DOGE","DOGE","crypto"},{"DOGECOIN","DOGE","crypto"},{"ADA","ADA","crypto"},{"CARDANO","ADA","crypto"}
        };
        String padded = " " + q.replaceAll("[^a-z0-9\\^]+", " ").trim() + " ";
        for (String[] a : aliases) {
            String token = " " + a[0].toLowerCase(java.util.Locale.ROOT) + " ";
            if (padded.contains(token)) {
                try { JSONObject args = new JSONObject(); args.put("symbol",a[1]); args.put("asset_type",a[2]); return args; }
                catch (Exception ignored) { return null; }
            }
        }
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\b([A-Z]{2,12}(?:\\.NS|\\.BO)|\\^[A-Z]{2,8})\\b", java.util.regex.Pattern.CASE_INSENSITIVE).matcher(message);
        if (m.find()) {
            String s=m.group(1).toUpperCase(java.util.Locale.ROOT);
            try { JSONObject args=new JSONObject(); args.put("symbol",s); args.put("asset_type",s.startsWith("^")?"index":"equity"); return args; } catch(Exception ignored) {}
        }
        return null;
    }

    /*
     * =====================================================
     * ASK AI
     * =====================================================
     */

    private void askAIAndShow(
            String message
    ) {

        // Allow only one in-flight request to protect response and memory pairing.
        if (requestInProgress) return;
        requestInProgress = true;
        toolStepsThisRequest = 0;
        if (sendButton != null) sendButton.setEnabled(false);
        if (voiceButton != null) voiceButton.setEnabled(false);
        if (autoModeButton != null) autoModeButton.setEnabled(false);
        if (tradingModeButton != null) tradingModeButton.setEnabled(false);
        if (codingModeButton != null) codingModeButton.setEnabled(false);
        if (editingModeButton != null) editingModeButton.setEnabled(false);
        if (creatorModeButton != null) creatorModeButton.setEnabled(false);

        pendingUserMessage = message;

        JSONObject directQuote = detectMarketQuoteRequest(message);
        if (directQuote != null) {
            final JSONObject quoteArgs = directQuote;
            new Thread(() -> {
                String result;
                try { result = toolEngine.execute("market_quote", quoteArgs); }
                catch (Exception e) { result = "Market tool error: " + e.getMessage(); }
                final String quoteResult = result;
                mainHandler.post(() -> showAnswer(quoteResult));
            }).start();
            return;
        }

        new Thread(() -> {

            try {

                /*
                 * JSON
                 */

                JSONObject request =
                        new JSONObject();

                request.put(
                        "message",
                        buildExpertMessage(message)
                );
                request.put("expert_mode", selectedExpertMode);
                request.put("language", "mr-IN");


                /*
                 * SEND
                 */

                JSONObject response =
                        postToBackendWithRetry(
                                request
                        );


                /*
                 * PROCESS
                 */

                mainHandler.post(
                        () -> processAIResponse(
                                response
                        )
                );


            } catch (Exception e) {

                mainHandler.post(
                        () -> showError(
                                "Bunny backend ला connect होता आलं नाही.\n\n" +
                                e.getMessage()
                        )
                );
            }

        }).start();
    }


    /*
     * =====================================================
     * PROCESS AI RESPONSE
     * =====================================================
     */

    private void processAIResponse(
            JSONObject response
    ) {

        if (response == null) {

            showError(
                    "Bunny कडून response मिळाला नाही."
            );

            return;
        }


        try {

            String type =
                    response.optString(
                            "type",
                            "answer"
                    );


            /*
             * =================================================
             * NORMAL ANSWER
             * =================================================
             */

            if ("answer".equalsIgnoreCase(type)) {

                String answer =
                        response.optString(
                                "answer",
                                ""
                        );


                if (answer.isEmpty()) {

                    answer =
                            "हो भाऊ, सांग काय करायचं आहे.";

                }


                showAnswer(answer);

                return;
            }


            /*
             * =================================================
             * TOOL CALL
             * =================================================
             */

            if ("tool_call".equalsIgnoreCase(type)) {

                handleToolCall(response);

                return;
            }

            if ("tool_batch".equalsIgnoreCase(type)) {
                handleToolBatch(response);
                return;
            }


            /*
             * =================================================
             * ERROR
             * =================================================
             */

            if ("error".equalsIgnoreCase(type)) {

                String error =
                        response.optString(
                                "answer",
                                "काहीतरी error आला."
                        );


                showError(error);

                return;
            }


            /*
             * =================================================
             * UNKNOWN RESPONSE
             * =================================================
             */

            String answer =
                    response.optString(
                            "answer",
                            "Bunny ला response समजला नाही."
                    );


            showAnswer(answer);


        } catch (Exception e) {

            showError(
                    "Response process करता आला नाही."
            );
        }
    }



    /**
     * Executes a bounded, ordered native-tool batch returned by a compatible planner.
     * The existing single-tool Responses API flow remains unchanged.
     */
    private static final String TASK_JOURNAL = "bunny_task_journal";

    private void saveTaskJournal(JSONObject journal) {
        getSharedPreferences("bunny_tasks", MODE_PRIVATE).edit()
                .putString(TASK_JOURNAL, journal.toString()).apply();
    }

    private void clearTaskJournal() {
        getSharedPreferences("bunny_tasks", MODE_PRIVATE).edit().remove(TASK_JOURNAL).apply();
    }

    private void handleToolBatch(JSONObject response) {
        String callId = response.optString("call_id", "");
        String previousResponseId = response.optString("previous_response_id", "");
        JSONArray steps = response.optJSONArray("steps");
        if (steps == null) steps = response.optJSONArray("tools");
        if (callId.isEmpty() || previousResponseId.isEmpty() || steps == null
                || steps.length() == 0 || steps.length() > MAX_TOOL_STEPS_PER_REQUEST) {
            showError("Bunny tool batch invalid आहे: call IDs आणि 1 ते 6 steps आवश्यक.");
            return;
        }
        final JSONArray safeSteps = steps;
        final android.content.SharedPreferences taskPrefs = getSharedPreferences("bunny_tasks", MODE_PRIVATE);
        String existingJournal = taskPrefs.getString(TASK_JOURNAL, "");
        if (!existingJournal.isEmpty()) {
            showError("मागील multi-step task अजून unresolved आहे. सुरक्षिततेसाठी नवीन batch रोखला. Task review/clear केल्यावर पुन्हा प्रयत्न करा.");
            return;
        }
        JSONObject journal = new JSONObject();
        try {
            journal.put("call_id", callId);
            journal.put("previous_response_id", previousResponseId);
            journal.put("steps", safeSteps);
            journal.put("state", "running");
            journal.put("started_at", System.currentTimeMillis());
            JSONArray statuses = new JSONArray();
            for (int j = 0; j < safeSteps.length(); j++) statuses.put("pending");
            journal.put("step_status", statuses);
            saveTaskJournal(journal);
        } catch (Exception ignored) {}
        responseText.setText("Bunny multi-step plan चालवत आहे (" + steps.length() + " steps)... 🤖");
        speak("Bunny multi-step task सुरू करत आहे");
        new Thread(() -> {
            JSONArray results = new JSONArray();
            boolean haltedAfterFailure = false;
            String haltReason = "";
            for (int i = 0; i < safeSteps.length(); i++) {
                JSONObject step = safeSteps.optJSONObject(i);
                JSONObject item = new JSONObject();
                if (haltedAfterFailure) {
                    try {
                        item.put("step", i + 1);
                        item.put("status", "skipped_after_previous_failure");
                        item.put("result", "Not executed to prevent cascading actions. Previous step failed: " + haltReason);
                    } catch (Exception ignored) {}
                    results.put(item);
                    continue;
                }
                if (step == null) {
                    try { item.put("step", i + 1); item.put("status", "invalid"); item.put("result", "Step object missing"); } catch (Exception ignored) {}
                    results.put(item);
                    haltedAfterFailure = true;
                    haltReason = "Planner supplied a missing step object";
                    continue;
                }
                String tool = step.optString("tool", step.optString("name", ""));
                JSONObject args = step.optJSONObject("arguments");
                if (args == null) args = step.optJSONObject("args");
                if (args == null) args = new JSONObject();
                String outcome;
                try {
                    JSONArray statuses = journal.optJSONArray("step_status");
                    if (statuses != null) statuses.put(i, "in_flight");
                    journal.put("state", "running");
                    journal.put("current_step", i + 1);
                    saveTaskJournal(journal);
                    if (tool.trim().isEmpty()) outcome = "Rejected: missing tool name";
                    else outcome = toolEngine.execute(tool, args);
                } catch (Exception e) {
                    outcome = "Execution exception: " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
                }
                boolean failed = outcome == null || outcome.startsWith("Action execute")
                        || outcome.startsWith("हा action Bunny मध्ये अजून उपलब्ध नाही")
                        || outcome.startsWith("Action execute करता आला नाही")
                        || outcome.startsWith("Execution exception:")
                        || outcome.startsWith("Rejected:");
                try {
                    item.put("step", i + 1);
                    item.put("tool", tool);
                    item.put("arguments", args);
                    item.put("result", outcome == null ? "No result returned" : outcome);
                    item.put("status", failed ? "failed" : "completed");
                    results.put(item);
                } catch (Exception ignored) {}
                try {
                    JSONArray statuses = journal.optJSONArray("step_status");
                    if (statuses != null) statuses.put(i, failed ? "failed" : "completed");
                    journal.put("last_result", outcome == null ? "null" : outcome);
                    saveTaskJournal(journal);
                } catch (Exception ignored) {}
                if (failed) {
                    haltedAfterFailure = true;
                    haltReason = outcome == null ? "Tool returned null" : outcome;
                }
            }
            String combined = "Ordered native tool batch results (JSON): " + results.toString();
            try { journal.put("state", "awaiting_backend"); journal.put("results", results); saveTaskJournal(journal); } catch (Exception ignored) {}
            mainHandler.post(() -> sendToolResultToAI(callId, previousResponseId, combined));
        }).start();
    }

    /*
     * =====================================================
     * HANDLE TOOL CALL
     * =====================================================
     */

    private void handleToolCall(
            JSONObject response
    ) {

        try {
            if (++toolStepsThisRequest > MAX_TOOL_STEPS_PER_REQUEST) {
                showError("Bunny ने एका request मध्ये 6 tool actions ची सुरक्षित मर्यादा गाठली. पुढचा action हवा असल्यास नवीन message द्या.");
                return;
            }

            /*
             * TOOL NAME
             */

            String tool =
                    response.optString(
                            "tool",
                            ""
                    );


            /*
             * CALL ID
             */

            String callId =
                    response.optString(
                            "call_id",
                            ""
                    );


            /*
             * PREVIOUS RESPONSE ID
             */

            String previousResponseId =
                    response.optString(
                            "previous_response_id",
                            ""
                    );


            /*
             * ARGUMENTS
             */

            JSONObject arguments =
                    response.optJSONObject(
                            "arguments"
                    );


            if (arguments == null) {

                arguments =
                        new JSONObject();
            }


            /*
             * TOOL VALIDATION
             */

            if (tool.isEmpty()) {

                showError(
                        "Bunny ला कोणता action करायचा ते समजलं नाही."
                );

                return;
            }


            if (callId.isEmpty()) {

                showError(
                        "Tool call ID मिळाला नाही."
                );

                return;
            }


            if (previousResponseId.isEmpty()) {

                showError(
                        "AI response ID मिळाला नाही."
                );

                return;
            }


            /*
             * -------------------------------------------------
             * USER-FRIENDLY STATUS
             * -------------------------------------------------
             */

            String announcement =
                    response.optString(
                            "answer",
                            "हो भाऊ, ते करते..."
                    );


            responseText.setText(
                    announcement
            );


            /*
             * Voice announcement
             *
             * Action सुरू होण्याआधी
             * छोटा confirmation.
             */

            speak(
                    announcement
            );


            /*
             * -------------------------------------------------
             * EXECUTE AND SEND RESULT
             * -------------------------------------------------
             */

            executeToolInBackground(
                    tool,
                    arguments,
                    callId,
                    previousResponseId
            );


        } catch (Exception e) {

            showError(
                    "Tool process करता आला नाही: " +
                    e.getMessage()
            );
        }
    }


    /*
     * =====================================================
     * EXECUTE TOOL IN BACKGROUND
     * =====================================================
     */

    private void executeToolInBackground(
            String tool,
            JSONObject arguments,
            String callId,
            String previousResponseId
    ) {

        new Thread(() -> {

            String toolResult;


            try {

                /*
                 * IMPORTANT
                 *
                 * ToolEngine Android action करतो.
                 */

                toolResult =
                        toolEngine.execute(
                                tool,
                                arguments
                        );


            } catch (Exception e) {

                toolResult =
                        "Android action failed: " +
                        e.getMessage();
            }


            /*
             * Tool result backend ला
             * पाठवतो.
             */

            final String finalToolResult =
                    toolResult;


            mainHandler.post(
                    () -> sendToolResultToAI(
                            callId,
                            previousResponseId,
                            finalToolResult
                    )
            );

        }).start();
    }


    /*
     * =====================================================
     * SEND TOOL RESULT TO AI
     * =====================================================
     */

    private void sendToolResultToAI(
            String callId,
            String previousResponseId,
            String toolResult
    ) {

        responseText.setText(
                "Bunny action verify करत आहे... 🤖"
        );


        new Thread(() -> {

            try {

      JSONObject request =
                        new JSONObject();


                /*
                 * PREVIOUS RESPONSE
                 */

                request.put(
                        "previous_response_id",
                        previousResponseId
                );


                /*
                 * FUNCTION CALL ID
                 */

                request.put(
                        "call_id",
                        callId
                );


                /*
                 * ANDROID TOOL RESULT
                 */

                request.put(
                        "tool_result",
                        toolResult
                );


                /*
                 * SEND BACKEND
                 */

                JSONObject response =
                        postToBackend(
                                request
                        );


                /*
                 * FINAL AI RESPONSE
                 */

                mainHandler.post(
                        () -> processAIResponse(
                                response
                        )
                );


            } catch (Exception e) {

                mainHandler.post(
                        () -> showError(
                                "Tool result Bunny AI कडे पाठवता आला नाही.\n\n" +
                                e.getMessage()
                        )
                );
            }

        }).start();
    }


    /*
     * =====================================================
     * BACKEND HTTP POST
     * =====================================================
     */

    // Retry once for transient network/connection failures; do not retry HTTP or JSON contract errors.
    private JSONObject postToBackendWithRetry(JSONObject request) throws Exception {
        IOException lastNetworkError = null;
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                return postToBackend(request);
            } catch (IOException e) {
                lastNetworkError = e;
                if (attempt == 0) {
                    try { Thread.sleep(900L); }
                    catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                        throw new IOException("Backend retry interrupted.", interrupted);
                    }
                }
            }
        }
        throw new IOException("Backend connection failed after one automatic retry: "
                + (lastNetworkError == null ? "unknown network error" : lastNetworkError.getMessage()),
                lastNetworkError);
    }

    private JSONObject postToBackend(
            JSONObject request
    ) throws Exception {

        HttpURLConnection connection =
                null;


        try {

            URL url =
                    new URL(
                            WEB_APP_URL
                    );


            connection =
                    (HttpURLConnection)
                            url.openConnection();


            /*
             * ------------------------------------------------
             * CONNECTION
             * ------------------------------------------------
             */

            connection.setRequestMethod(
                    "POST"
            );


            connection.setDoInput(
                    true
            );


            connection.setDoOutput(
                    true
            );


            connection.setConnectTimeout(
                    30000
            );


            connection.setReadTimeout(
                    60000
            );


            connection.setInstanceFollowRedirects(
                    true
            );


            /*
             * ------------------------------------------------
             * HEADERS
             * ------------------------------------------------
             */

            connection.setRequestProperty(
                    "Content-Type",
                    "application/json; charset=UTF-8"
            );


            connection.setRequestProperty(
                    "Accept",
                    "application/json"
            );


            /*
             * ------------------------------------------------
             * BODY
             * ------------------------------------------------
             */

            byte[] body =
                    request
                            .toString()
                            .getBytes(
                                    "UTF-8"
                            );


            OutputStream outputStream =
                    connection.getOutputStream();


            outputStream.write(
                    body
            );


            outputStream.flush();

            outputStream.close();


            /*
             * ------------------------------------------------
             * HTTP CODE
             * ------------------------------------------------
             */

            int responseCode =
                    connection.getResponseCode();


            /*
             * ------------------------------------------------
             * INPUT / ERROR STREAM
             * ------------------------------------------------
             */

            InputStream inputStream;


            if (responseCode >= 200 &&
                    responseCode < 300) {

                inputStream =
                        connection.getInputStream();

            } else {

                inputStream =
                        connection.getErrorStream();


                if (inputStream == null) {

                    throw new Exception(
                            "HTTP error " +
                            responseCode
                    );
                }
            }


            /*
             * ------------------------------------------------
             * READ RESPONSE
             * ------------------------------------------------
             */

            BufferedReader reader =
                    new BufferedReader(
                            new InputStreamReader(
                                    inputStream,
                                    "UTF-8"
                            )
                    );


            StringBuilder result =
                    new StringBuilder();


            String line;


            while (
                    (line =
                            reader.readLine())
                            != null
            ) {

                result.append(line);

            }


            reader.close();


            /*
             * ------------------------------------------------
             * HTTP ERROR
             * ------------------------------------------------
             */

            if (responseCode < 200 ||
                    responseCode >= 300) {

                String errorBody = result.toString().trim();
                // Never dump provider security/challenge HTML into the chat UI.
                if (errorBody.toLowerCase(Locale.ROOT).contains("<html")
                        || errorBody.toLowerCase(Locale.ROOT).contains("<!doctype")
                        || errorBody.toLowerCase(Locale.ROOT).contains("<script")) {
                    if (responseCode == 403 && WEB_APP_URL.startsWith("https://script.google.com/")) {
                        errorBody = "Google Apps Script access denied. Check Web App deployment: Execute as owner and access allowed for intended users; redeploy/update the /exec URL.";
                    } else {
                        errorBody = "Server returned an HTML security/access page instead of JSON. Check backend deployment permissions.";
                    }
                } else if (errorBody.length() > 700) {
                    errorBody = errorBody.substring(0, 700) + "…";
                }

                throw new Exception(
                        "Backend HTTP " + responseCode + ": " + errorBody
                );
            }


            /*
             * ------------------------------------------------
             * JSON
             * ------------------------------------------------
             */

            String responseString =
                    result
                            .toString()
                            .trim();


            if (responseString.isEmpty()) {

                throw new Exception(
                        "Backend ने empty response दिला."
                );
            }


            return new JSONObject(
                    responseString
            );


        } finally {

            if (connection != null) {

                connection.disconnect();

            }
        }
    }


    /*
     * =====================================================
     * SHOW ANSWER
     * =====================================================
     */

    private void showAnswer(
            String answer
    ) {

        if (answer == null ||
                answer.trim().isEmpty()) {

            answer =
                    "हो भाऊ ❤️";
        }


        final String finalAnswer =
                answer.trim();


        if (!pendingUserMessage.trim().isEmpty()) {
            ChatMemory.addTurn(this, pendingUserMessage, finalAnswer);
            pendingUserMessage = "";
        }

        requestInProgress = false;
        if (sendButton != null) sendButton.setEnabled(true);
        if (voiceButton != null) voiceButton.setEnabled(true);
        if (autoModeButton != null) autoModeButton.setEnabled(true);
        if (tradingModeButton != null) tradingModeButton.setEnabled(true);
        if (codingModeButton != null) codingModeButton.setEnabled(true);
        if (editingModeButton != null) editingModeButton.setEnabled(true);
        if (creatorModeButton != null) creatorModeButton.setEnabled(true);

        // Render backend Markdown as formatted text instead of exposing raw markers.
        if (markdownRenderer != null) {
            markdownRenderer.setMarkdown(responseText, finalAnswer);
        } else {
            responseText.setText(finalAnswer);
        }

        // Keep spoken output natural by removing common Markdown syntax.
        String spokenAnswer = finalAnswer
                .replaceAll("(?m)^\\s{0,3}#{1,6}\\s*", "")
                .replaceAll("\\*\\*(.*?)\\*\\*", "$1")
                .replaceAll("(?<!\\*)\\*(?!\\*)(.*?)\\*(?!\\*)", "$1")
                .replaceAll("`([^`]+)`", "$1")
                .replaceAll("(?m)^\\s*[-*+]\\s+", "");
        speak(spokenAnswer);
    }


    /*
     * =====================================================
     * SHOW ERROR
     * =====================================================
     */

    private void showError(
            String error
    ) {

        if (error == null ||
                error.trim().isEmpty()) {

            error =
                    "काहीतरी problem झाला भाऊ.";
        }


        requestInProgress = false;
        pendingUserMessage = "";
        if (sendButton != null) sendButton.setEnabled(true);
        if (voiceButton != null) voiceButton.setEnabled(true);
        if (autoModeButton != null) autoModeButton.setEnabled(true);
        if (tradingModeButton != null) tradingModeButton.setEnabled(true);
        if (codingModeButton != null) codingModeButton.setEnabled(true);
        if (editingModeButton != null) editingModeButton.setEnabled(true);
        if (creatorModeButton != null) creatorModeButton.setEnabled(true);

        responseText.setText(
                error
        );


        speak(
                error
        );
    }


    /*
     * =====================================================
     * VOICE INPUT
     * =====================================================
     */

    private void startVoice() {

        if (destroyed) {
            return;
        }


        /*
         * Speech recognition available?
         */

        if (!SpeechRecognizer.isRecognitionAvailable(
                this
        )) {

            responseText.setText(
                    "Speech recognition available नाही."
            );


            speak(
                    "Speech recognition available नाही."
            );


            return;
        }


        /*
         * MICROPHONE PERMISSION
         */

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
        ) != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(
                    this,
                    new String[]{
                            Manifest.permission.RECORD_AUDIO
                    },
                    REQUEST_RECORD_AUDIO
            );


            return;
        }


        /*
         * STOP OLD RECOGNIZER
         */

        stopVoiceRecognizer();


        /*
         * CREATE RECOGNIZER
         */

        speechRecognizer =
                SpeechRecognizer.createSpeechRecognizer(
                        this
                );


        /*
         * LISTENER
         */

        speechRecognizer.setRecognitionListener(
                new RecognitionListener() {

                    @Override
                    public void onReadyForSpeech(
                            Bundle params
                    ) {

                        isListening = true;


                        responseText.setText(
                                "🎤 Bunny ऐकत आहे..."
                        );
                    }


                    @Override
                    public void onBeginningOfSpeech() {

                        responseText.setText(
                                "🎤 बोलत रहा..."
                        );
                    }


                    @Override
                    public void onRmsChanged(
                            float rmsdB
                    ) {
                    }


                    @Override
                    public void onBufferReceived(
                            byte[] buffer
                    ) {
                    }


                    @Override
                    public void onEndOfSpeech() {

                        isListening = false;


                        responseText.setText(
                                "Bunny समजून घेत आहे... 🧠"
                        );
                    }


                    @Override
                    public void onError(
                            int error
                    ) {

                        isListening = false;


                        String message =
                                getSpeechErrorMessage(
                                        error
                                );


                        /*
                         * NO MATCH झाल्यावर
                         * लगेच मोठा error नको.
                         */

                        responseText.setText(
                                message
                        );


                        stopVoiceRecognizer();
                    }


                    @Override
                    public void onResults(
                            Bundle results
                    ) {

                        isListening = false;


                        ArrayList<String> matches =
                                results.getStringArrayList(
                                        SpeechRecognizer.RESULTS_RECOGNITION
                                );


                        if (matches == null ||
                                matches.isEmpty()) {

                            responseText.setText(
                                    "मला नीट ऐकू आलं नाही भाऊ."
                            );


                            speak(
                                    "मला नीट ऐकू आलं नाही"
                            );


                            stopVoiceRecognizer();


                            return;
                        }


                        String spokenText =
                                matches.get(0);


                        if (spokenText == null) {

                            spokenText = "";

                        }


                        spokenText =
                                spokenText.trim();


                        if (spokenText.isEmpty()) {

                            responseText.setText(
                                    "काहीतरी बोला भाऊ 🙂"
                            );


                            stopVoiceRecognizer();


                            return;
                        }


                        /*
                         * SHOW TRANSCRIPT
                         */

                        responseText.setText(
                                "तू: " +
                                spokenText +
                                "\n\nBunny विचार करत आहे... 🧠"
                        );


                        /*
                         * STOP RECOGNIZER
                         */

                        stopVoiceRecognizer();


                        /*
                         * AI BRAIN
                         */

                        if (tryHandleReelCreation(spokenText)) return;
                        if (tryHandleDirectWhatsAppRequest(spokenText)) {
                            return;
                        }

                        askAIAndShow(
                                spokenText
                        );
                    }


                    @Override
                    public void onPartialResults(
                            Bundle partialResults
                    ) {
                    }


                    @Override
                    public void onEvent(
                            int eventType,
                            Bundle params
                    ) {
                    }
                }
        );


        /*
         * =================================================
         * RECOGNIZER INTENT
         * =================================================
         */

        Intent recognizerIntent =
                new Intent(
                        RecognizerIntent.ACTION_RECOGNIZE_SPEECH
                );


        recognizerIntent.putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        );


        /*
         * Marathi primary
         */

        recognizerIntent.putExtra(
                RecognizerIntent.EXTRA_LANGUAGE,
                "mr-IN"
        );


        recognizerIntent.putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE,
                "mr-IN"
        );


        /*
         * Multiple results
         */

        recognizerIntent.putExtra(
                RecognizerIntent.EXTRA_MAX_RESULTS,
                5
        );


        /*
         * Partial results
         */

        recognizerIntent.putExtra(
                RecognizerIntent.EXTRA_PARTIAL_RESULTS,
                true
        );


        /*
         * START
         */

        speechRecognizer.startListening(
                recognizerIntent
        );
    }


    /*
     * =====================================================
     * SPEECH ERROR MESSAGE
     * =====================================================
     */

    private String getSpeechErrorMessage(
            int error
    ) {

        switch (error) {

            case SpeechRecognizer.ERROR_AUDIO:

                return "Microphone मध्ये problem आला.";


            case SpeechRecognizer.ERROR_CLIENT:

                return "Voice recognition थांबली.";


            case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS:

                return "Microphone permission लागेल भाऊ.";


            case SpeechRecognizer.ERROR_NETWORK:

                return "Speech recognition network problem.";


            case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:

                return "Speech recognition timeout झाला.";


            case SpeechRecognizer.ERROR_NO_MATCH:

                return "मला नीट ऐकू आलं नाही भाऊ 🙂";


            case SpeechRecognizer.ERROR_RECOGNIZER_BUSY:

                return "Voice recognition busy आहे.";


            case SpeechRecognizer.ERROR_SERVER:

                return "Speech recognition server problem.";


            case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:

                return "काही बोललं गेलं नाही.";


            default:

                return "Voice recognition मध्ये problem आला.";
        }
    }


    /*
     * =====================================================
     * STOP VOICE
     * =====================================================
     */

    private void stopVoiceRecognizer() {

        if (speechRecognizer != null) {

            try {

                speechRecognizer.stopListening();

            } catch (Exception ignored) {
            }


            try {

                speechRecognizer.cancel();

            } catch (Exception ignored) {
            }


            try {

                speechRecognizer.destroy();

            } catch (Exception ignored) {
            }


            speechRecognizer =
                    null;
        }


        isListening = false;
    }


    /*
     * =====================================================
     * TEXT TO SPEECH
     * =====================================================
     */

    private void speak(
            String text
    ) {

        if (textToSpeech == null) {
            return;
        }


        if (text == null ||
                text.trim().isEmpty()) {

            return;
        }


        try {

            // Select a voice language for each answer instead of forcing Marathi
            // for English-only replies. Devanagari remains Marathi by default;
            // common Hindi markers switch to Hindi when clearly detected.
            Locale voiceLocale = Locale.forLanguageTag("en-IN");
            if (text.matches("(?s).*[ऀ-ॿ].*")) {
                String lower = text.toLowerCase(Locale.ROOT);
                boolean likelyHindi = lower.contains("हूँ") || lower.contains("है") ||
                        lower.contains("क्यों") || lower.contains("करूँगा") ||
                        lower.contains("बताओ") || lower.contains("आपका");
                voiceLocale = Locale.forLanguageTag(likelyHindi ? "hi-IN" : "mr-IN");
            }
            int languageResult = textToSpeech.setLanguage(voiceLocale);
            if (languageResult == TextToSpeech.LANG_MISSING_DATA ||
                    languageResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                textToSpeech.setLanguage(Locale.US);
            }

            textToSpeech.speak(
                    text,
                    TextToSpeech.QUEUE_FLUSH,
                    null,
                    "BUNNY_RESPONSE"
            );

        } catch (Exception ignored) {
        }
    }


    /*
     * =====================================================
     * ACTIVITY RESUME
     * =====================================================
     */

    @Override
    protected void onResume() {

        super.onResume();

        destroyed = false;
    }


    private void resumeWakeListener() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        try {
            Intent intent = new Intent(this, BunnyVoiceService.class);
            intent.setAction(BunnyVoiceService.ACTION_RESUME_LISTENING);
            startService(intent);
        } catch (Exception ignored) {
            // The foreground listener may be unavailable on some Android builds.
        }
    }

    /*
     * =====================================================
     * ACTIVITY PAUSE
     * =====================================================
     */

    @Override
    protected void onPause() {

        super.onPause();

        /*
         * Voice recognizer थांबवतो.
         *
         * BunnyVoiceService वेगळा चालू राहू शकतो.
         */

        if (isListening) {

            stopVoiceRecognizer();
        }

        resumeWakeListener();
    }


    /*
     * =====================================================
     * DESTROY
     * =====================================================
     */

    @Override
    protected void onDestroy() {

        destroyed = true;


        stopVoiceRecognizer();


        if (textToSpeech != null) {

            try {

                textToSpeech.stop();

            } catch (Exception ignored) {
            }


            try {

                textToSpeech.shutdown();

            } catch (Exception ignored) {
            }


            textToSpeech =
                    null;
        }


        super.onDestroy();
    }


    /*
     * =====================================================
     * PERMISSION RESULT
     * =====================================================
     */

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults
    ) {

        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults
        );

        // Initial startup requests microphone permission only.
        if (requestCode == 5000) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                    == PackageManager.PERMISSION_GRANTED) {
                responseText.setText("Microphone permission मिळाली भाऊ 🎤");
                startBunnyVoiceService();
            } else {
                responseText.setText("Voice आणि Hey Bunny वापरण्यासाठी Microphone permission द्या.");
            }
            return;
        }


        /*
         * MICROPHONE
         */

        if (requestCode ==
                REQUEST_RECORD_AUDIO) {

            if (grantResults.length > 0 &&
                    grantResults[0] ==
              PackageManager.PERMISSION_GRANTED) {

                responseText.setText(
                        "Microphone permission मिळाली भाऊ 🎤"
                );

            } else {

                responseText.setText(
                        "Voice वापरण्यासाठी Microphone permission लागेल."
                );
            }
        }


        /*
         * CONTACTS
         */

        if (requestCode ==
                REQUEST_CONTACTS) {

            if (grantResults.length > 0 &&
                    grantResults[0] ==
                            PackageManager.PERMISSION_GRANTED) {

                responseText.setText(
                        "Contacts permission मिळाली."
                );

            } else {

                responseText.setText(
                        "Call करण्यासाठी Contacts permission लागेल."
                );
            }
        }


        /*
         * CALL
         */

        if (requestCode ==
                REQUEST_CALL) {

            if (grantResults.length > 0 &&
                    grantResults[0] ==
                            PackageManager.PERMISSION_GRANTED) {

                responseText.setText(
                        "Phone permission मिळाली."
                );

            } else {

                responseText.setText(
                        "Call करण्यासाठी Phone permission लागेल."
                );
            }
        }
    }
}