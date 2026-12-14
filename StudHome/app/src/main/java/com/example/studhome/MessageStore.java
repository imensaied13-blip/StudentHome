package com.example.studhome;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

// Conversations et messages : tout passe par le serveur (base de données)
public class MessageStore {

    public static final List<Conversation> liste = new ArrayList<>();

    public interface Fin {
        void onFin(boolean ok, String erreur);
    }

    public interface FinConversation {
        // conv == null : erreur expliquée dans "erreur"
        void onFin(Conversation conv, String erreur);
    }

    private static Message messageDepuisJson(JSONObject o) {
        return new Message(o.optString("expediteurEmail", ""),
                o.optString("texte", ""), o.optLong("date"));
    }

    private static Conversation conversationDepuisJson(JSONObject o) {
        JSONObject e = o.optJSONObject("etudiant");
        JSONObject p = o.optJSONObject("proprietaire");
        Conversation c = new Conversation(
                o.optInt("id"),
                o.optInt("annonceId"),
                o.optString("titre", ""),
                e != null ? e.optString("email", "") : "",
                e != null ? e.optString("nom", "") : "",
                p != null ? p.optString("email", "") : "",
                p != null ? p.optString("nom", "") : "");

        JSONObject dernier = o.optJSONObject("dernier");
        if (dernier != null) c.messages.add(messageDepuisJson(dernier));
        return c;
    }

    // Liste des conversations de l'utilisateur connecté
    public static void charger(Context c, Fin fin) {
        Api.get("/conversations", Api.token(c), (code, json) -> {
            if (!json.optBoolean("ok")) {
                if (fin != null) fin.onFin(false, json.optString("erreur", "Erreur du serveur"));
                return;
            }
            try {
                JSONArray arr = json.getJSONArray("conversations");
                List<Conversation> nouvelle = new ArrayList<>();
                for (int i = 0; i < arr.length(); i++) {
                    nouvelle.add(conversationDepuisJson(arr.getJSONObject(i)));
                }
                liste.clear();
                liste.addAll(nouvelle);
                if (fin != null) fin.onFin(true, null);
            } catch (Exception e) {
                if (fin != null) fin.onFin(false, "Réponse invalide du serveur");
            }
        });
    }

    // Étudiant : ouvre (ou crée) la conversation d'une annonce
    public static void ouvrir(Context c, int annonceId, FinConversation fin) {
        JSONObject corps = new JSONObject();
        try {
            corps.put("annonceId", annonceId);
        } catch (Exception e) {
            return;
        }
        Api.post("/conversations", corps, Api.token(c), (code, json) -> {
            JSONObject o = json.optJSONObject("conversation");
            if (!json.optBoolean("ok") || o == null) {
                fin.onFin(null, json.optString("erreur", "Erreur du serveur"));
                return;
            }
            Conversation conv = conversationDepuisJson(o);

            Conversation ancienne = trouver(conv.id);
            if (ancienne != null) liste.remove(ancienne);
            liste.add(conv);

            fin.onFin(conv, null);
        });
    }

    // Charge tous les messages d'une conversation (conv.messages est mise à jour)
    public static void chargerMessages(Context c, Conversation conv, Fin fin) {
        Api.get("/conversations/" + conv.id + "/messages", Api.token(c), (code, json) -> {
            if (!json.optBoolean("ok")) {
                if (fin != null) fin.onFin(false, json.optString("erreur", "Erreur du serveur"));
                return;
            }
            try {
                JSONArray arr = json.getJSONArray("messages");
                List<Message> nouveaux = new ArrayList<>();
                for (int i = 0; i < arr.length(); i++) {
                    nouveaux.add(messageDepuisJson(arr.getJSONObject(i)));
                }
                conv.messages.clear();
                conv.messages.addAll(nouveaux);
                if (fin != null) fin.onFin(true, null);
            } catch (Exception e) {
                if (fin != null) fin.onFin(false, "Réponse invalide du serveur");
            }
        });
    }

    // Envoie un message, puis recharge la conversation
    public static void envoyer(Context c, Conversation conv, String texte, Fin fin) {
        JSONObject corps = new JSONObject();
        try {
            corps.put("texte", texte);
        } catch (Exception e) {
            return;
        }
        Api.post("/conversations/" + conv.id + "/messages", corps, Api.token(c), (code, json) -> {
            if (!json.optBoolean("ok")) {
                if (fin != null) fin.onFin(false, json.optString("erreur", "Erreur du serveur"));
                return;
            }
            chargerMessages(c, conv, fin);
        });
    }

    public static Conversation trouver(int id) {
        for (Conversation c : liste) {
            if (c.id == id) return c;
        }
        return null;
    }

    // "14:32" si c'est aujourd'hui, sinon "20/11 14:32"
    public static String formater(long temps) {
        SimpleDateFormat jour = new SimpleDateFormat("yyyyMMdd", Locale.getDefault());
        boolean aujourdhui = jour.format(new Date(temps)).equals(jour.format(new Date()));
        SimpleDateFormat f = new SimpleDateFormat(aujourdhui ? "HH:mm" : "dd/MM HH:mm", Locale.getDefault());
        return f.format(new Date(temps));
    }
}