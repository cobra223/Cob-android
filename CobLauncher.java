package com.cobra.cob;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

@CapacitorPlugin(name = "CobLauncher")
public class CobLauncher extends Plugin {

    private TextToSpeech tts;
    private boolean ttsReady = false;

    @Override
    public void load() {
        tts = new TextToSpeech(getContext(), status -> ttsReady = (status == TextToSpeech.SUCCESS));
    }

    @Override
    protected void handleOnDestroy() {
        if (tts != null) { tts.stop(); tts.shutdown(); }
    }

    // Voix native : la WebView Android n'a pas de speechSynthesis.
    @PluginMethod
    public void speak(PluginCall call) {
        String text = call.getString("text", "");
        if (text.isEmpty()) { call.resolve(); return; }
        if (tts == null || !ttsReady) { call.reject("voix pas prete"); return; }
        try {
            String lang = call.getString("lang", "fr-FR");
            Float rate = call.getFloat("rate", 1f);
            Float vol = call.getFloat("volume", 1f);
            tts.setLanguage(Locale.forLanguageTag(lang));
            tts.setSpeechRate(rate == null ? 1f : rate);
            final String id = "u" + System.nanoTime();
            tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override public void onStart(String utteranceId) { }
                @Override public void onDone(String utteranceId) { if (id.equals(utteranceId)) call.resolve(); }
                @Override public void onError(String utteranceId) { if (id.equals(utteranceId)) call.reject("erreur voix"); }
            });
            Bundle params = new Bundle();
            params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, vol == null ? 1f : vol);
            int r = tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, id);
            if (r != TextToSpeech.SUCCESS) call.reject("echec voix");
        } catch (Exception e) {
            call.reject("erreur : " + e.getMessage());
        }
    }

    @PluginMethod
    public void stopSpeak(PluginCall call) {
        if (tts != null) tts.stop();
        call.resolve();
    }

    private static String norm(String s) {
        String n = Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFD);
        return n.replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).trim();
    }

    // Ouvre n'importe quelle application installee, retrouvee par son nom affiche.
    @PluginMethod
    public void openApp(PluginCall call) {
        String q = norm(call.getString("name", ""));
        if (q.isEmpty()) { call.reject("nom manquant"); return; }
        try {
            PackageManager pm = getContext().getPackageManager();
            Intent main = new Intent(Intent.ACTION_MAIN, null);
            main.addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> apps = pm.queryIntentActivities(main, 0);
            ResolveInfo best = null;
            int bestScore = 0;
            for (ResolveInfo ri : apps) {
                String label = norm(ri.loadLabel(pm).toString());
                String pkg = ri.activityInfo.packageName.toLowerCase(Locale.ROOT);
                int s = 0;
                if (label.equals(q)) s = 100;
                else if (label.startsWith(q)) s = 80;
                else if (label.contains(q)) s = 60;
                else if (pkg.contains(q.replace(" ", ""))) s = 40;
                if (s > bestScore) { bestScore = s; best = ri; }
            }
            if (best == null) { call.reject("introuvable"); return; }
            Intent launch = pm.getLaunchIntentForPackage(best.activityInfo.packageName);
            if (launch == null) { call.reject("non lancable"); return; }
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(launch);
            JSObject r = new JSObject();
            r.put("label", best.loadLabel(pm).toString());
            call.resolve(r);
        } catch (Exception e) {
            call.reject("erreur : " + e.getMessage());
        }
    }

    // Ouvre un lien : WhatsApp (wa.me), SMS, appel, e-mail, Maps, recherche...
    @PluginMethod
    public void openUrl(PluginCall call) {
        String url = call.getString("url", "");
        if (url.isEmpty()) { call.reject("lien manquant"); return; }
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(i);
            call.resolve();
        } catch (Exception e) {
            call.reject("erreur : " + e.getMessage());
        }
    }
}
