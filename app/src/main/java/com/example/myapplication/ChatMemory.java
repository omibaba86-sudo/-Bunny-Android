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
    private static final String KEY_FACTS = "persistent_facts";
    private static final int MAX_FACTS = 40;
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

            JSONArray facts = new JSONArray(prefs.getString(KEY_FACTS, "[]"));
            StringBuilder memory = new StringBuilder();
            for (int i = 0; i < facts.length(); i++) {
                String fact = facts.optString(i, "").trim();
                if (!fact.isEmpty()) memory.append("- ").append(fact).append("\\n");
            }
            if (memory.length() > 0) out.insert(0, "User-approved long-term memory:\\n" + memory + "\\n");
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

    /** Saves only facts explicitly requested by the user. */
    public static boolean remember(Context context, String fact) {
        if (fact == null) return false;
        fact = fact.trim();
        if (fact.length() < 2 || fact.length() > 300) return false;
        try {
            SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            JSONArray old = new JSONArray(prefs.getString(KEY_FACTS, "[]"));
            JSONArray next = new JSONArray();
            String normalized = fact.toLowerCase(java.util.Locale.ROOT);
            for (int i = 0; i < old.length(); i++) {
                String existing = old.optString(i, "").trim();
                if (!existing.isEmpty() && !existing.toLowerCase(java.util.Locale.ROOT).equals(normalized)) next.put(existing);
            }
            next.put(fact);
            JSONArray capped = new JSONArray();
            for (int i = Math.max(0, next.length() - MAX_FACTS); i < next.length(); i++) capped.put(next.get(i));
            prefs.edit().putString(KEY_FACTS, capped.toString()).apply();
            return true;
        } catch (Exception ignored) { return false; }
    }

    public static String listFacts(Context context) {
        try {
            JSONArray facts = new JSONArray(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_FACTS, "[]"));
            if (facts.length() == 0) return "No saved memories yet.";
            StringBuilder out = new StringBuilder("Saved memories:\\n");
            for (int i = 0; i < facts.length(); i++) out.append(i + 1).append(". ").append(facts.optString(i)).append("\\n");
            return out.toString();
        } catch (Exception e) { return "Could not read saved memories."; }
    }

    public static void clearFacts(Context context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_FACTS).apply();
    }

    public static void clear(Context context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().remove(KEY_HISTORY).apply();
    }
}
