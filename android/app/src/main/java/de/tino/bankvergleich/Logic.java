package de.tino.bankvergleich;

/** Reine Logik ohne Android – getestet in LogicTest. */
public final class Logic {
    private Logic() {}

    /** "v1.23" → 23, ungültig → 0 */
    public static int versionOf(String tag) {
        if (tag == null) return 0;
        String t = tag.trim();
        int dot = t.lastIndexOf('.');
        try { return Integer.parseInt(dot >= 0 ? t.substring(dot + 1) : t.replaceAll("\\D", "")); }
        catch (NumberFormatException e) { return 0; }
    }

    /** Titel wie die Link-Zentrale ihn erwartet: [⭐ Bewertung ★★★★☆] … */
    public static String ratingTitle(int stars, String text) {
        int s = Math.max(1, Math.min(5, stars));
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 5; i++) b.append(i < s ? '★' : '☆');
        return "[⭐ Bewertung " + b + "] " + shorten(text, "Bankvergleich");
    }

    public static String bugTitle(String text) { return "[🐞 Fehler] " + shorten(text, "Fehler in Bankvergleich"); }

    /** Live-Konditionen aus dem Quell-Repo (…-Updates → Quell-Repo), leer wenn unbekannt */
    public static String dataUrl(String updateRepo) {
        if (updateRepo == null || !updateRepo.contains("/")) return "";
        String src = updateRepo.replaceAll("(?i)-Updates$", "");
        return "https://raw.githubusercontent.com/" + src + "/main/code/data.json";
    }

    /** Nur erlaubte Zeichen im Modellnamen */
    public static String safeModel(String m) {
        String t = m == null ? "" : m.trim();
        return t.matches("[A-Za-z0-9._-]{1,60}") ? t : "gemini-flash-latest";
    }

    /** Text aus einer Gemini-Antwort (candidates[0].content.parts[].text) */
    public static String geminiText(String json) {
        try {
            org.json.JSONObject o = new org.json.JSONObject(json);
            org.json.JSONArray c = o.optJSONArray("candidates");
            if (c == null || c.length() == 0) return "";
            org.json.JSONArray parts = c.getJSONObject(0).optJSONObject("content") == null ? null : c.getJSONObject(0).getJSONObject("content").optJSONArray("parts");
            if (parts == null) return "";
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < parts.length(); i++) { org.json.JSONObject p = parts.getJSONObject(i); if (!p.optBoolean("thought")) b.append(p.optString("text")); }
            return b.toString().trim();
        } catch (Exception e) { return ""; }
    }

    /** Verständliche Fehlermeldung */
    public static String geminiError(int code, String json) {
        String m = "";
        try { m = new org.json.JSONObject(json).getJSONObject("error").optString("message"); } catch (Exception ignored) { }
        if (code == 400 && m.toLowerCase().contains("api key")) return "Gemini-Schlüssel ungültig – unter Mehr → KI neu eintragen.";
        if (code == 403) return "Gemini-Schlüssel ohne Berechtigung (403).";
        if (code == 404) return "Modell nicht gefunden – unter Mehr → KI ein anderes Modell eintragen (z. B. gemini-flash-latest).";
        if (code == 429) return "Zu viele Anfragen oder Kontingent aufgebraucht – später nochmal.";
        return "KI-Fehler " + code + (m.isEmpty() ? "" : ": " + m);
    }

    static String shorten(String text, String fallback) {
        String t = text == null ? "" : text.trim().replaceAll("\\s+", " ");
        if (t.isEmpty()) return fallback;
        return t.length() > 60 ? t.substring(0, 57) + "…" : t;
    }
}
