package com.example.studhome;

import android.content.Context;
import org.json.JSONArray;
import java.util.ArrayList;
import java.util.List;

// Copie locale des annonces de la base de données.
// Les écrans la lisent ; charger() la met à jour depuis le serveur.
public class AnnonceStore {

    public static final List<Annonce> liste = new ArrayList<>();

    public interface Fin {
        void onFin(boolean ok, String erreur);
    }

    public static void charger(Context contexte, Fin fin) {
        final Context c = contexte.getApplicationContext();
        Api.get("/annonces", null, (code, json) -> {
            if (!json.optBoolean("ok")) {
                if (fin != null) fin.onFin(false, json.optString("erreur", "Erreur du serveur"));
                return;
            }
            try {
                JSONArray arr = json.getJSONArray("annonces");
                List<Annonce> nouvelle = new ArrayList<>();
                for (int i = 0; i < arr.length(); i++) {
                    Annonce a = Annonce.depuisJson(arr.getJSONObject(i));
                    nouvelle.add(a);

                    // On retient le nom et le téléphone du propriétaire (chat, détail)
                    if (!a.proprietaireEmail.isEmpty() && !UserStore.existe(c, a.proprietaireEmail)) {
                        UserStore.ajouter(c, new User(a.proprietaireNom, a.proprietaireEmail, "",
                                "proprio", a.proprietaireTel, a.proprietaireDepuis));
                    }
                }
                liste.clear();
                liste.addAll(nouvelle);
                LogementStore.reconstruire();
                if (fin != null) fin.onFin(true, null);
            } catch (Exception e) {
                if (fin != null) fin.onFin(false, "Réponse invalide du serveur");
            }
        });
    }

    // Les annonces d'un propriétaire
    public static List<Annonce> pour(String email) {
        List<Annonce> resultat = new ArrayList<>();
        for (Annonce a : liste) {
            if (a.proprietaireEmail.equalsIgnoreCase(email)) {
                resultat.add(a);
            }
        }
        return resultat;
    }

    public static Annonce trouver(int id) {
        for (Annonce a : liste) {
            if (a.id == id) return a;
        }
        return null;
    }
}