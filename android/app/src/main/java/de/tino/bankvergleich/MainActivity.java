package de.tino.bankvergleich;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

public class MainActivity extends Activity {
    private WebView web;
    private ValueCallback<Uri[]> fileCb;
    private static final String REPO = BuildConfig.APP_REPO;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if ("file".equals(u.getScheme())) return false;
                open(u.toString()); return true; // Bank-Links im Browser öffnen
            }
        });
        // Dateien auswählen (Kontoauszüge, Jahresabschluss, Schufa)
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (fileCb != null) fileCb.onReceiveValue(null);
                fileCb = cb;
                try { startActivityForResult(p.createIntent(), 7); } catch (Exception e) { fileCb = null; toast("Keine Datei-App gefunden"); return false; }
                return true;
            }
        });
        // Brücke für die Web-App: Live-Daten-Adresse und KI über Google Gemini (eigener Schlüssel)
        web.addJavascriptInterface(new Bridge(), "BVApp");
        setContentView(web);
        if (b != null) web.restoreState(b); else web.loadUrl("file:///android_asset/index.html");
        checkUpdate(false);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (req == 7 && fileCb != null) { fileCb.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data)); fileCb = null; }
        else super.onActivityResult(req, res, data);
    }

    /** Wird aus JavaScript als window.BVApp aufgerufen */
    private class Bridge {
        @JavascriptInterface public String dataUrl() { return Logic.dataUrl(REPO); }
        @JavascriptInterface public String version() { return BuildConfig.VERSION_NAME; }
        @JavascriptInterface public void ai(String id, String key, String model, String body) {
            new Thread(() -> {
                boolean ok; String text;
                try {
                    HttpURLConnection c = (HttpURLConnection) new URL("https://generativelanguage.googleapis.com/v1beta/models/"
                            + URLEncoder.encode(Logic.safeModel(model), "UTF-8") + ":generateContent").openConnection();
                    c.setRequestMethod("POST"); c.setDoOutput(true); c.setConnectTimeout(20000); c.setReadTimeout(180000);
                    c.setRequestProperty("Content-Type", "application/json");
                    c.setRequestProperty("x-goog-api-key", key);
                    try (OutputStream os = c.getOutputStream()) { os.write(body.getBytes("UTF-8")); }
                    int code = c.getResponseCode();
                    InputStream in = code < 400 ? c.getInputStream() : c.getErrorStream();
                    ByteArrayOutputStream bo = new ByteArrayOutputStream(); byte[] buf = new byte[8192]; int n;
                    if (in != null) try (InputStream i2 = in) { while ((n = i2.read(buf)) > 0) bo.write(buf, 0, n); }
                    String resp = bo.toString("UTF-8");
                    if (code < 400) { text = Logic.geminiText(resp); ok = !text.isEmpty(); if (!ok) text = "Die KI hat keine Antwort geliefert."; }
                    else { ok = false; text = Logic.geminiError(code, resp); }
                } catch (Exception e) { ok = false; text = "Keine Verbindung zur KI: " + e.getMessage(); }
                final String js = "window.__aiDone(" + JSONObject.quote(id) + "," + ok + "," + JSONObject.quote(text) + ")";
                runOnUiThread(() -> web.evaluateJavascript(js, null));
            }).start();
        }
    }

    @Override protected void onSaveInstanceState(Bundle o) { super.onSaveInstanceState(o); web.saveState(o); }
    @Override public void onBackPressed() { if (web.canGoBack()) web.goBack(); else super.onBackPressed(); }

    @Override public boolean onCreateOptionsMenu(Menu m) {
        m.add(0, 1, 0, "⬆ Update suchen");
        m.add(0, 2, 0, "⭐ Bewerten");
        m.add(0, 3, 0, "🐞 Fehler melden");
        m.add(0, 4, 0, "ℹ Version " + BuildConfig.VERSION_NAME);
        return true;
    }

    @Override public boolean onOptionsItemSelected(MenuItem i) {
        switch (i.getItemId()) {
            case 1: checkUpdate(true); return true;
            case 2: rate(); return true;
            case 3: report(); return true;
        }
        return super.onOptionsItemSelected(i);
    }

    // ---------- Update ----------
    private void checkUpdate(boolean manual) {
        if (REPO.isEmpty()) { if (manual) toast("Kein Update-Server eingestellt"); return; }
        new Thread(() -> {
            try {
                JSONObject j = new JSONObject(get("https://api.github.com/repos/" + REPO + "/releases/latest"));
                int remote = Logic.versionOf(j.optString("tag_name"));
                runOnUiThread(() -> {
                    if (remote > BuildConfig.VERSION_CODE) {
                        new AlertDialog.Builder(this).setTitle("Update verfügbar")
                            .setMessage("Version 1." + remote + " ist da (du hast " + BuildConfig.VERSION_NAME + ").")
                            .setPositiveButton("Jetzt aktualisieren", (d, w) ->
                                open("https://github.com/" + REPO + "/releases/latest/download/bankvergleich.apk"))
                            .setNegativeButton("Später", null).show();
                    } else if (manual) toast("Du hast die neueste Version (" + BuildConfig.VERSION_NAME + ")");
                });
            } catch (Exception e) { if (manual) runOnUiThread(() -> toast("Update-Server nicht erreichbar")); }
        }).start();
    }

    // ---------- Bewertung / Fehler ----------
    private void rate() {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); l.setPadding(48, 24, 48, 0);
        RatingBar rb = new RatingBar(this); rb.setNumStars(5); rb.setStepSize(1); rb.setRating(5);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2); rb.setLayoutParams(lp);
        EditText t = new EditText(this); t.setHint("Was gefällt dir, was fehlt?");
        l.addView(rb); l.addView(t);
        new AlertDialog.Builder(this).setTitle("Bewertung").setView(l)
            .setPositiveButton("Senden", (d, w) -> send(Logic.ratingTitle((int) rb.getRating(), t.getText().toString()), t.getText().toString()))
            .setNegativeButton("Abbrechen", null).show();
    }

    private void report() {
        EditText t = new EditText(this); t.setHint("Was ist passiert? Wo genau?"); t.setMinLines(3);
        new AlertDialog.Builder(this).setTitle("Fehler melden").setView(t)
            .setPositiveButton("Senden", (d, w) -> send(Logic.bugTitle(t.getText().toString()), t.getText().toString()))
            .setNegativeButton("Abbrechen", null).show();
    }

    private void send(String title, String text) {
        String body = text + "\n\n---\nApp: Bankvergleich " + BuildConfig.VERSION_NAME + " · Android " + android.os.Build.VERSION.RELEASE + " · " + android.os.Build.MODEL;
        if (REPO.isEmpty()) { toast("Kein Feedback-Ziel eingestellt"); return; }
        if (BuildConfig.FEEDBACK_TOKEN.isEmpty()) { // ohne Token: GitHub-Seite mit fertigem Text
            try { open("https://github.com/" + REPO + "/issues/new?title=" + URLEncoder.encode(title, "UTF-8") + "&body=" + URLEncoder.encode(body, "UTF-8")); } catch (Exception ignored) {}
            return;
        }
        new Thread(() -> {
            try {
                JSONObject o = new JSONObject().put("title", title).put("body", body);
                HttpURLConnection c = (HttpURLConnection) new URL("https://api.github.com/repos/" + REPO + "/issues").openConnection();
                c.setRequestMethod("POST"); c.setDoOutput(true);
                c.setRequestProperty("Authorization", "Bearer " + BuildConfig.FEEDBACK_TOKEN);
                c.setRequestProperty("Accept", "application/vnd.github+json");
                c.setRequestProperty("Content-Type", "application/json");
                try (OutputStream os = c.getOutputStream()) { os.write(o.toString().getBytes("UTF-8")); }
                int code = c.getResponseCode();
                runOnUiThread(() -> toast(code == 201 ? "Danke! Gesendet." : "Senden fehlgeschlagen (" + code + ")"));
            } catch (Exception e) { runOnUiThread(() -> toast("Keine Verbindung")); }
        }).start();
    }

    // ---------- Hilfen ----------
    private static String get(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setRequestProperty("Accept", "application/vnd.github+json");
        c.setConnectTimeout(8000); c.setReadTimeout(8000);
        try (InputStream in = c.getInputStream()) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream(); byte[] buf = new byte[8192]; int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            return bo.toString("UTF-8");
        }
    }
    private void open(String u) { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u))); }
    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
}
