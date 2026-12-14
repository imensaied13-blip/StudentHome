package com.example.studhome;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Map;

// Parle avec le serveur Node.js (les réponses arrivent sur le thread principal)
public class Api {

    // Émulateur : 10.0.2.2 = le PC.  Avec "adb reverse" : http://localhost:3000
    // Téléphone réel : l'adresse IP du PC (ex: http://192.168.1.15:3000)
    public static final String BASE_URL = "http://localhost:3000";
    public interface Callback {
        // json n'est jamais null : en cas de problème, ok = false et "erreur" explique
        void onResult(int code, JSONObject json);
    }

    private interface Ecrivain {
        void ecrire(OutputStream os) throws Exception;
    }

    // Le token de l'utilisateur connecté
    public static String token(Context c) {
        return c.getSharedPreferences("user", Context.MODE_PRIVATE).getString("token", null);
    }

    public static void get(String chemin, String token, Callback cb) {
        lancer("GET", chemin, token, null, null, cb);
    }

    public static void delete(String chemin, String token, Callback cb) {
        lancer("DELETE", chemin, token, null, null, cb);
    }

    public static void post(String chemin, JSONObject corps, String token, Callback cb) {
        byte[] donnees = corps.toString().getBytes(StandardCharsets.UTF_8);
        lancer("POST", chemin, token, "application/json; charset=utf-8", os -> os.write(donnees), cb);
    }

    // Formulaire avec photo facultative (annonces). methode = "POST" ou "PUT"
    public static void put(String chemin, JSONObject corps, String token, Callback cb) {
        byte[] donnees = corps.toString().getBytes(StandardCharsets.UTF_8);
        lancer("PUT", chemin, token, "application/json; charset=utf-8", os -> os.write(donnees), cb);
    }
    public static void formulaire(String methode, String chemin, Map<String, String> champs,
                                  File photo, String token, Callback cb) {
        final String limite = "----StudentHome" + System.currentTimeMillis();
        lancer(methode, chemin, token, "multipart/form-data; boundary=" + limite, os -> {
            for (Map.Entry<String, String> e : champs.entrySet()) {
                String entete = "--" + limite + "\r\nContent-Disposition: form-data; name=\""
                        + e.getKey() + "\"\r\n\r\n";
                os.write(entete.getBytes(StandardCharsets.UTF_8));
                os.write(e.getValue().getBytes(StandardCharsets.UTF_8));
                os.write("\r\n".getBytes(StandardCharsets.UTF_8));
            }
            if (photo != null) {
                String entete = "--" + limite + "\r\nContent-Disposition: form-data; name=\"photo\"; filename=\""
                        + photo.getName() + "\"\r\nContent-Type: image/jpeg\r\n\r\n";
                os.write(entete.getBytes(StandardCharsets.UTF_8));
                try (FileInputStream in = new FileInputStream(photo)) {
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = in.read(buf)) > 0) os.write(buf, 0, n);
                }
                os.write("\r\n".getBytes(StandardCharsets.UTF_8));
            }
            os.write(("--" + limite + "--\r\n").getBytes(StandardCharsets.UTF_8));
        }, cb);
    }

    private static void lancer(String methode, String chemin, String token,
                               String typeContenu, Ecrivain ecrivain, Callback cb) {
        new Thread(() -> {
            int code = -1;
            JSONObject json;
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(BASE_URL + chemin).openConnection();
                c.setRequestMethod(methode);
                c.setConnectTimeout(8000);
                c.setReadTimeout(15000);
                if (token != null) {
                    c.setRequestProperty("Authorization", "Bearer " + token);
                }
                if (ecrivain != null) {
                    c.setRequestProperty("Content-Type", typeContenu);
                    c.setDoOutput(true);
                    try (OutputStream os = c.getOutputStream()) {
                        ecrivain.ecrire(os);
                    }
                }

                code = c.getResponseCode();
                InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
                String texte = is != null ? lire(is) : "";

                try {
                    json = new JSONObject(texte);
                } catch (Exception e) {
                    String debut = texte.length() > 80 ? texte.substring(0, 80) : texte;
                    json = erreur("Réponse inattendue (code " + code + ") : " + debut);
                }
            } catch (Exception e) {
                Log.e("StudentHomeApi", "Erreur réseau : " + e, e);
                json = erreur("Réseau : " + e.getClass().getSimpleName() + " - " + e.getMessage());
            }

            final int codeFinal = code;
            final JSONObject jsonFinal = json;
            new Handler(Looper.getMainLooper()).post(() -> cb.onResult(codeFinal, jsonFinal));
        }).start();
    }

    private static JSONObject erreur(String message) {
        JSONObject o = new JSONObject();
        try {
            o.put("ok", false);
            o.put("erreur", message);
        } catch (Exception ignore) {
        }
        return o;
    }

    private static String lire(InputStream is) throws Exception {
        BufferedReader r = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String ligne;
        while ((ligne = r.readLine()) != null) sb.append(ligne);
        r.close();
        return sb.toString();
    }
}