package com.example.studhome;

import android.content.Context;
import android.content.Intent;
import org.json.JSONException;
import org.json.JSONObject;

// Ouvre la session après une connexion réussie
public class Session {

    public static void ouvrir(Context c, JSONObject user, String token) throws JSONException {
        String nom = user.getString("nom");
        String email = user.getString("email");
        String role = user.getString("role");
        String tel = user.optString("tel", "");
        long depuis = user.optLong("depuis", System.currentTimeMillis());

        c.getSharedPreferences("user", Context.MODE_PRIVATE).edit()
                .putString("nom", nom)
                .putString("email", email)
                .putString("role", role)
                .putString("tel", tel)
                .putString("token", token)
                .apply();

        // Copie locale : le reste de l'application l'utilise encore
        UserStore.ajouter(c, new User(nom, email, "", role, tel, depuis));
    }

    public static Intent accueil(Context c, String role) {
        return new Intent(c, role.equals("proprio") ? OwnerHomeActivity.class : HomeActivity.class);
    }
}