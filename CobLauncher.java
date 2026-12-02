package com.cobra.cob;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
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
