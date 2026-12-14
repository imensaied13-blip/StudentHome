package com.example.studhome;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONObject;

// Liste de tous les comptes, gardée dans le téléphone.
// Plus tard, elle sera remplacée par la base de données.
public class UserStore {

    private static final String DEMO = "demo@studenthome.tn";

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("users", Context.MODE_PRIVATE);
    }

    public static void ajouter(Context c, User u) {
        try {
            JSONObject o = new JSONObject();
            o.put("nom", u.nom);
            o.put("email", u.email);
            o.put("mdp", u.mdp);
            o.put("role", u.role);
            o.put("tel", u.tel);
            o.put("depuis", u.depuis);
            prefs(c).edit().putString(u.email.trim().toLowerCase(), o.toString()).apply();
        } catch (Exception e) {
            // ignoré
        }
    }

    public static boolean existe(Context c, String email) {
        return trouver(c, email) != null;
    }

    public static User trouver(Context c, String email) {
        if (email == null || email.trim().isEmpty()) return null;
        String cle = email.trim().toLowerCase();

        // Propriétaire des annonces de démonstration
        if (cle.equals(DEMO)) {
            return new User("Karim Ben Salah", DEMO, "", "proprio",
                    "+216 22 345 678", 1788220800000L);
        }

        // Compte enregistré
        String json = prefs(c).getString(cle, null);
        if (json != null) {
            try {
                JSONObject o = new JSONObject(json);
                return new User(o.getString("nom"), o.getString("email"), o.getString("mdp"),
                        o.getString("role"), o.optString("tel", ""), o.optLong("depuis", 0));
            } catch (Exception e) {
                return null;
            }
        }

        // Ancien compte (version précédente de l'app) : on le récupère
        SharedPreferences acc = c.getSharedPreferences("account", Context.MODE_PRIVATE);
        String ancien = acc.getString("email", null);
        if (ancien != null && ancien.equalsIgnoreCase(cle)) {
            User u = new User(acc.getString("nom", "Utilisateur"), ancien,
                    acc.getString("mdp", ""), acc.getString("role", "etudiant"),
                    "", System.currentTimeMillis());
            ajouter(c, u);
            return u;
        }
        return null;
    }

    // Retourne le compte si l'email et le mot de passe sont bons
    public static User verifier(Context c, String email, String mdp) {
        User u = trouver(c, email);
        if (u != null && !u.mdp.isEmpty() && u.mdp.equals(mdp)) return u;
        return null;
    }
}