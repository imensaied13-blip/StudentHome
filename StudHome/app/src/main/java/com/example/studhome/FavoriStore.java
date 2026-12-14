package com.example.studhome;

import android.content.Context;
import java.util.HashSet;
import java.util.Set;

// Garde la liste des favoris de l'utilisateur connecté (par email),
// en mémorisant l'id de chaque annonce.
public class FavoriStore {

    // Nouveau fichier : les anciens favoris (par titre) sont ignorés
    private static final String FICHIER = "favoris_id";

    private static String cle(Context c) {
        return c.getSharedPreferences("user", Context.MODE_PRIVATE).getString("email", "");
    }

    private static Set<String> lire(Context c) {
        Set<String> sauve = c.getSharedPreferences(FICHIER, Context.MODE_PRIVATE)
                .getStringSet(cle(c), new HashSet<>());
        return new HashSet<>(sauve);   // copie (on ne modifie jamais l'original)
    }

    public static boolean isFavori(Context c, int id) {
        return lire(c).contains(String.valueOf(id));
    }

    // Ajoute si absent, retire si présent. Retourne le nouvel état.
    public static boolean toggle(Context c, int id) {
        Set<String> favoris = lire(c);
        String cleId = String.valueOf(id);
        boolean ajoute;
        if (favoris.contains(cleId)) {
            favoris.remove(cleId);
            ajoute = false;
        } else {
            favoris.add(cleId);
            ajoute = true;
        }
        c.getSharedPreferences(FICHIER, Context.MODE_PRIVATE)
                .edit().putStringSet(cle(c), favoris).apply();
        return ajoute;
    }
}