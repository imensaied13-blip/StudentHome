package com.example.studhome;

import android.content.Context;
import org.json.JSONArray;
import java.util.ArrayList;
import java.util.List;

// Copie locale des réservations de la base de données.
// proprio = true : les demandes reçues. proprio = false : mes réservations (étudiant).
public class ReservationStore {

    public static final List<Reservation> liste = new ArrayList<>();

    public interface Fin {
        void onFin(boolean ok, String erreur);
    }

    public static void charger(Context c, boolean proprio, Fin fin) {
        String chemin = proprio ? "/demandes" : "/mes-reservations";
        Api.get(chemin, Api.token(c), (code, json) -> {
            if (!json.optBoolean("ok")) {
                if (fin != null) fin.onFin(false, json.optString("erreur", "Erreur du serveur"));
                return;
            }
            try {
                JSONArray arr = json.getJSONArray("reservations");
                List<Reservation> nouvelle = new ArrayList<>();
                for (int i = 0; i < arr.length(); i++) {
                    nouvelle.add(Reservation.depuisJson(arr.getJSONObject(i)));
                }
                liste.clear();
                liste.addAll(nouvelle);
                if (fin != null) fin.onFin(true, null);
            } catch (Exception e) {
                if (fin != null) fin.onFin(false, "Réponse invalide du serveur");
            }
        });
    }

    public static Reservation trouverParCode(String code) {
        if (code == null) return null;
        for (Reservation r : liste) {
            if (code.equals(r.token)) return r;
        }
        return null;
    }

    public static int nbEnAttente() {
        int n = 0;
        for (Reservation r : liste) {
            if (r.statut.equals("En attente")) n++;
        }
        return n;
    }
}