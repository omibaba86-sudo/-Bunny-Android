package com.example.myapplication;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Small on-device conversation memory for Bunny.
 * Keeps the latest 24 user/assistant exchanges so short follow-ups retain their intent.
 */
public final class ChatMemory {
    private static final String PREFS = "bunny_chat_memory";
    private static final String KEY_HISTORY = "history";
    private static final int MAX_MESSAGES = 48;
    private static final int MAX_CONTEXT_CHARS = 14000;

    private ChatMemory() { }

    public static String buildContext(Context context) {
        try {
            SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            JSONArray history = new JSONArray(prefs.getString(KEY_HISTORY, "[]"));
            StringBuilder out = new StringBuilder();
            int start = Math.max(0, history.length() - MAX_MESSAGES);

            for (int i = start; i < history.length(); i++) {
                JSONObject item = history.optJSONObject(i);
                if (item == null) continue;
                String role = item.optString("role", "");
                String content = item.optString("content", "").trim();
                if (content.isEmpty()) continue;
                String label = "assistant".equals(role) ? "Bunny" : "वापरकर्ता";
                out.append(label).append(": ").append(content).append("\n");
            }

            if (out.length() == 0) return "";
            String value = out.toString();
            if (value.length() > MAX_CONTEXT_CHARS) {
                value = value.substring(value.length() - MAX_CONTEXT_CHARS);
            }
            return "\n\nमागील संभाषणाचा संदर्भ (याच संभाषणाचा भाग म्हणून वापर):\n"
                    + value
                    + "संदर्भातील आधीची माहिती उपयोगी असेल तेव्हा वापर. शेवटच्या turns मधील unfinished/pending request आणि Bunny ने विचारलेला clarification लक्षात ठेव. नवीन user message हा त्याच request चा short answer (उदा. “Aai”, “Tanu”, “हो”, “नाही”, “तिला”) असू शकतो; तो स्वतंत्र प्रश्न समजू नको. आधी कोणाला call/message करायचे विचारले असेल आणि user “Aai” म्हणाला, तर त्या pending action साठी contact Aai ठरवून पुढे जा; आधीची माहिती पुन्हा विचारू नको. Context स्पष्ट नसेल तर फक्त एक छोटा clarification विचार.\n\n";
        } catch (Exception ignored) {
            return "";
        }
    }

    public static void addTurn(Context context, String userMessage, String assistantMessage) {
        if (userMessage == null || userMessage.trim().isEmpty()
                || assistantMessage == null || assistantMessage.trim().isEmpty()) return;
        try {
            SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            JSONArray old = new JSONArray(prefs.getString(KEY_HISTORY, "[]"));
            JSONArray next = new JSONArray();

            for (int i = Math.max(0, old.length() - (MAX_MESSAGES - 2)); i < old.length(); i++) {
                JSONObject item = old.optJSONObject(i);
                if (item != null) next.put(item);
            }

            JSONObject user = new JSONObject();
            user.put("role", "user");
            user.put("content", userMessage.trim());
            next.put(user);

            JSONObject assistant = new JSONObject();
            assistant.put("role", "assistant");
            assistant.put("content", assistantMessage.trim());
            next.put(assistant);

            prefs.edit().putString(KEY_HISTORY, next.toString()).apply();
        } catch (Exception ignored) {
            // Chat memory must never prevent Bunny from answering.
        }
    }

    public static void clear(Context context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().remove(KEY_HISTORY).apply();
    }
}
