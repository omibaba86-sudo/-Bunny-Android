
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

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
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
    private EditText messageInput;
    private Button voiceButton;
    private Button sendButton;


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

        messageInput =
                findViewById(R.id.messageInput);

        voiceButton =
                findViewById(R.id.voiceButton);

        sendButton =
                findViewById(R.id.sendButton);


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
                                                new Locale(
                                                        "mr",
                                                        "IN"
                                                )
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
         * CONTACTS
         */

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_CONTACTS
        ) != PackageManager.PERMISSION_GRANTED) {

            permissions.add(
                    Manifest.permission.READ_CONTACTS
            );
        }


        /*
         * PHONE
         */

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CALL_PHONE
        ) != PackageManager.PERMISSION_GRANTED) {

            permissions.add(
                    Manifest.permission.CALL_PHONE
            );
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

    private void sendMessage() {

        String message =
                messageInput
                        .getText()
                        .toString()
                        .trim();


        /*
         * EMPTY
         */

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

        askAIAndShow(message);
    }


    /*
     * =====================================================
     * ASK AI
     * =====================================================
     */

    private void askAIAndShow(
            String message
    ) {

        new Thread(() -> {

            try {

                /*
                 * JSON
                 */

                JSONObject request =
                        new JSONObject();

                request.put(
                        "message",
                        message
                );


                /*
                 * SEND
                 */

                JSONObject response =
                        postToBackend(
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


    /*
     * =====================================================
     * HANDLE TOOL CALL
     * =====================================================
     */

    private void handleToolCall(
            JSONObject response
    ) {

        try {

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

                throw new Exception(
                        "Backend HTTP " +
                        responseCode +
                        ": " +
                        result.toString()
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


        responseText.setText(
                finalAnswer
        );


        speak(
                finalAnswer
        );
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