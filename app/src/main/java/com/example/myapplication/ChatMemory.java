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
        return buildContext(context, "");
    }

    /**
     * Context retrieval: preserve approved long-term facts independently from the
     * rolling transcript, and rank facts against the current query so useful
     * memories survive long chats instead of being truncated at the front.
     */
    public static String buildContext(Context context, String query) {
        try {
            SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            JSONArray history = new JSONArray(prefs.getString(KEY_HISTORY, "[]"));
            JSONArray facts = new JSONArray(prefs.getString(KEY_FACTS, "[]"));

            StringBuilder memory = new StringBuilder();
            java.util.ArrayList<String> ranked = new java.util.ArrayList<>();
            for (int i = 0; i < facts.length(); i++) {
                String fact = facts.optString(i, "").trim();
                if (!fact.isEmpty()) ranked.add(fact);
            }
            final String q = normalize(query);
            java.util.Collections.sort(ranked, (a, b) -> Integer.compare(scoreFact(b, q), scoreFact(a, q)));
            // For a focused question, omit unrelated facts instead of flooding the model
            // with every saved memory. If nothing matches, retain only a small fallback set.
            int relevantCount = 0;
            if (!q.isEmpty()) {
                for (String fact : ranked) if (scoreFact(fact, q) > 0) relevantCount++;
            }
            int maxFacts = q.isEmpty() ? 18 : (relevantCount > 0 ? 8 : 5);
            int factCount = 0;
            for (String fact : ranked) {
                if (!q.isEmpty() && relevantCount > 0 && scoreFact(fact, q) == 0) continue;
                if (factCount >= maxFacts || memory.length() + fact.length() > 4500) break;
                memory.append("- ").append(fact).append("\n");
                factCount++;
            }

            StringBuilder transcript = new StringBuilder();
            int start = Math.max(0, history.length() - MAX_MESSAGES);
            for (int i = start; i < history.length(); i++) {
                JSONObject item = history.optJSONObject(i);
                if (item == null) continue;
                String role = item.optString("role", "");
                String content = item.optString("content", "").trim();
                if (content.isEmpty()) continue;
                transcript.append("assistant".equals(role) ? "Bunny: " : "वापरकर्ता: ")
                        .append(content).append("\n");
            }
            String historyText = transcript.toString();
            if (historyText.length() > 8500) historyText = historyText.substring(historyText.length() - 8500);

            StringBuilder out = new StringBuilder();
            if (memory.length() > 0) out.append("User-approved persistent memories (query-relevant ranked):\n").append(memory).append("\n");
            if (!historyText.isEmpty()) out.append("Recent conversation history:\n").append(historyText);
            if (out.length() == 0) return "";
            return "\n\nBunny context (use only when relevant; latest request takes priority):\n"
                    + out
                    + "\nRemember unresolved/pending requests and clarification answers. A short reply may continue an earlier request; don't ask again for known details. If context is ambiguous, ask one concise clarification.\n\n";
        } catch (Exception ignored) {
            return "";
        }
    }

    private static String normalize(String value) {
        if (value == null) return "";
        return value.toLowerCase(java.util.Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }

    private static int scoreFact(String fact, String normalizedQuery) {
        if (normalizedQuery == null || normalizedQuery.isEmpty()) return 0;
        String normalizedFact = normalize(fact);
        if (normalizedFact.isEmpty()) return 0;

        // Ignore conversational filler so meaningful names, topics and preferences
        // carry more weight in English, Marathi and Romanized Marathi queries.
        java.util.HashSet<String> stop = new java.util.HashSet<>(java.util.Arrays.asList(
                "the", "and", "for", "with", "that", "this", "what", "when", "where",
                "who", "how", "about", "please", "tell", "show", "bunny", "mala",
                "majha", "majhi", "majhe", "mala", "sang", "kay", "kasa", "kashi",
                "aahe", "ahe", "kar", "kru", "karaycha", "mhanje", "हो", "आहे",
                "मला", "माझा", "माझी", "माझे", "काय", "कसा", "कशी", "सांग", "बद्दल"
        ));
        java.util.HashSet<String> terms = new java.util.HashSet<>();
        for (String token : normalizedQuery.split("\\s+")) {
            if (token.length() >= 3 && !stop.contains(token)) terms.add(token);
        }
        if (terms.isEmpty()) return 0;

        int matched = 0;
        int score = 0;
        for (String token : terms) {
            if (normalizedFact.contains(token)) {
                matched++;
                score += token.length() >= 6 ? 4 : 3;
            }
        }
        if (matched == 0) return 0;
        // Reward facts that cover more of the user's meaningful query, not just one word.
        score += (matched * 6) / terms.size();
        if (normalizedFact.equals(normalizedQuery)
                || normalizedQuery.contains(normalizedFact)
                || normalizedFact.contains(normalizedQuery)) score += 20;
        return score;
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
            StringBuilder out = new StringBuilder("Saved memories:\n");
            for (int i = 0; i < facts.length(); i++) out.append(i + 1).append(". ").append(facts.optString(i)).append("\n");
            return out.toString();
        } catch (Exception e) { return "Could not read saved memories."; }
    }

    public static void clearFacts(Context context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_FACTS).apply();
    }

    public static String exportHistory(Context context) {
        try {
            JSONArray history = new JSONArray(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_HISTORY, "[]"));
            StringBuilder out = new StringBuilder("Bunny Chat Export\\n\\n");
            for (int i = 0; i < history.length(); i++) {
                JSONObject item = history.optJSONObject(i);
                if (item == null) continue;
                String role = item.optString("role", "");
                String body = item.optString("content", "").trim();
                if (body.isEmpty()) continue;
                out.append("user".equals(role) ? "You: " : "Bunny: ").append(body).append("\\n\\n");
            }
            return out.toString();
        } catch (Exception e) { return "Chat export unavailable."; }
    }

    public static void clear(Context context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().remove(KEY_HISTORY).apply();
    }
}
