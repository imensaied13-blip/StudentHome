package com.example.studhome;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import org.json.JSONObject;

public class EditProfileActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);

        SharedPreferences sp = getSharedPreferences("user", MODE_PRIVATE);
        String emailSession = sp.getString("email", "");
        if (emailSession.isEmpty()) {
            finish();
            return;
        }
        final String role = sp.getString("role", "etudiant");
        final boolean proprio = role.equals("proprio");

        TextInputLayout layoutNom = findViewById(R.id.layoutNom);
        TextInputLayout layoutTel = findViewById(R.id.layoutTel);
        TextInputLayout layoutAncien = findViewById(R.id.layoutAncien);
        TextInputLayout layoutNouveau = findViewById(R.id.layoutNouveau);
        TextInputLayout layoutConfirm = findViewById(R.id.layoutConfirm);

        TextInputEditText editNom = findViewById(R.id.editNom);
        TextInputEditText editEmail = findViewById(R.id.editEmail);
        TextInputEditText editTel = findViewById(R.id.editTel);
        TextInputEditText editAncien = findViewById(R.id.editAncien);
        TextInputEditText editNouveau = findViewById(R.id.editNouveau);
        TextInputEditText editConfirm = findViewById(R.id.editConfirm);
        View btnEnregistrer = findViewById(R.id.btnEnregistrer);

        // Valeurs actuelles
        editNom.setText(sp.getString("nom", ""));
        editEmail.setText(emailSession);
        editTel.setText(sp.getString("tel", ""));
        layoutTel.setHint(proprio ? "Téléphone (obligatoire)" : "Téléphone (facultatif)");

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        btnEnregistrer.setOnClickListener(v -> {
            String nom = editNom.getText().toString().trim();
            String tel = editTel.getText().toString().trim();
            String ancien = editAncien.getText().toString();
            String nouveau = editNouveau.getText().toString();
            String confirm = editConfirm.getText().toString();

            layoutNom.setError(null);
            layoutTel.setError(null);
            layoutAncien.setError(null);
            layoutNouveau.setError(null);
            layoutConfirm.setError(null);

            if (nom.isEmpty()) {
                layoutNom.setError("Entre ton nom");
                return;
            }
            String chiffres = tel.replaceAll("[^0-9]", "");
            if (proprio && chiffres.length() < 8) {
                layoutTel.setError("Entre un numéro de téléphone valide");
                return;
            }
            if (!tel.isEmpty() && chiffres.length() < 8) {
                layoutTel.setError("Numéro invalide");
                return;
            }

            // Changement du mot de passe (seulement si un champ est rempli)
            boolean changeMdp = !ancien.isEmpty() || !nouveau.isEmpty() || !confirm.isEmpty();
            if (changeMdp) {
                if (ancien.isEmpty()) {
                    layoutAncien.setError("Entre ton ancien mot de passe");
                    return;
                }
                if (nouveau.length() < 6) {
                    layoutNouveau.setError("6 caractères minimum");
                    return;
                }
                if (!nouveau.equals(confirm)) {
                    layoutConfirm.setError("Les mots de passe ne sont pas identiques");
                    return;
                }
            }

            JSONObject corps = new JSONObject();
            try {
                corps.put("nom", nom);
                corps.put("tel", tel);
                if (changeMdp) {
                    corps.put("ancienMdp", ancien);
                    corps.put("nouveauMdp", nouveau);
                }
            } catch (Exception e) {
                return;
            }

            btnEnregistrer.setEnabled(false);
            Api.put("/me", corps, Api.token(this), (code, json) -> {
                btnEnregistrer.setEnabled(true);

                if (json.optBoolean("ok")) {
                    // Met à jour la session et la copie locale
                    sp.edit().putString("nom", nom).putString("tel", tel).apply();
                    User ancienne = UserStore.trouver(this, emailSession);
                    long depuis = ancienne != null ? ancienne.depuis : System.currentTimeMillis();
                    UserStore.ajouter(this, new User(nom, emailSession, "", role, tel, depuis));

                    Toast.makeText(this, "Profil mis à jour", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    String erreur = json.optString("erreur", "Erreur");
                    String champ = json.optString("champ");
                    if (champ.equals("ancien")) {
                        layoutAncien.setError(erreur);
                    } else if (champ.equals("nouveau")) {
                        layoutNouveau.setError(erreur);
                    } else if (champ.equals("tel")) {
                        layoutTel.setError(erreur);
                    } else if (champ.equals("nom")) {
                        layoutNom.setError(erreur);
                    } else {
                        Toast.makeText(this, erreur, Toast.LENGTH_LONG).show();
                    }
                }
            });
        });
    }
}