package com.example.studhome;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import org.json.JSONObject;

public class RegisterActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        // Rôle reçu de l'écran "Tu es qui ?" (par défaut : étudiant)
        String role = getIntent().getStringExtra("role");
        if (role == null) role = "etudiant";
        final String roleFinal = role;
        final boolean proprio = roleFinal.equals("proprio");

        TextInputLayout layoutNom = findViewById(R.id.layoutNom);
        TextInputLayout layoutEmail = findViewById(R.id.layoutEmail);
        TextInputLayout layoutTel = findViewById(R.id.layoutTel);
        TextInputLayout layoutMdp = findViewById(R.id.layoutMdp);
        TextInputLayout layoutMdp2 = findViewById(R.id.layoutMdp2);

        TextInputEditText editNom = findViewById(R.id.editNom);
        TextInputEditText editEmail = findViewById(R.id.editEmail);
        TextInputEditText editTel = findViewById(R.id.editTel);
        TextInputEditText editMdp = findViewById(R.id.editMdp);
        TextInputEditText editMdp2 = findViewById(R.id.editMdp2);
        AppCompatButton btnCreer = findViewById(R.id.btnCreer);

        // Le téléphone est obligatoire pour un propriétaire
        layoutTel.setHint(proprio ? "Téléphone (obligatoire)" : "Téléphone (facultatif)");

        // Retour
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Déjà un compte -> écran Connexion
        findViewById(R.id.txtLogin).setOnClickListener(v ->
                startActivity(new Intent(this, LoginActivity.class)));

        // Créer mon compte
        btnCreer.setOnClickListener(v -> {
            String nom = editNom.getText().toString().trim();
            String email = editEmail.getText().toString().trim();
            String tel = editTel.getText().toString().trim();
            String mdp = editMdp.getText().toString();
            String mdp2 = editMdp2.getText().toString();

            layoutNom.setError(null);
            layoutEmail.setError(null);
            layoutTel.setError(null);
            layoutMdp.setError(null);
            layoutMdp2.setError(null);

            if (nom.isEmpty()) {
                layoutNom.setError("Entre ton nom");
                return;
            }
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                layoutEmail.setError("Email invalide");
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
            if (mdp.length() < 6) {
                layoutMdp.setError("6 caractères minimum");
                return;
            }
            if (!mdp.equals(mdp2)) {
                layoutMdp2.setError("Les mots de passe ne sont pas identiques");
                return;
            }

            // Envoi au serveur
            JSONObject corps = new JSONObject();
            try {
                corps.put("nom", nom);
                corps.put("email", email);
                corps.put("mdp", mdp);
                corps.put("role", roleFinal);
                corps.put("tel", tel);
            } catch (Exception e) {
                return;
            }

            btnCreer.setEnabled(false);
            btnCreer.setText("Création du compte...");

            Api.post("/register", corps, null, (code, json) -> {
                btnCreer.setEnabled(true);
                btnCreer.setText("Créer mon compte");

                if (json == null) {
                    Toast.makeText(this, "Impossible de joindre le serveur. Vérifie qu'il est démarré.",
                            Toast.LENGTH_LONG).show();
                    return;
                }

                if (json.optBoolean("ok")) {
                    try {
                        Session.ouvrir(this, json.getJSONObject("user"), json.getString("token"));
                    } catch (Exception e) {
                        Toast.makeText(this, "Réponse invalide du serveur", Toast.LENGTH_LONG).show();
                        return;
                    }
                    Toast.makeText(this, "Compte créé, bienvenue " + nom, Toast.LENGTH_SHORT).show();
                    startActivity(Session.accueil(this, roleFinal));
                } else {
                    String erreur = json.optString("erreur", "Erreur");
                    if (code == 409) {
                        layoutEmail.setError(erreur);
                    } else if (erreur.toLowerCase().contains("phone")) {
                        layoutTel.setError(erreur);
                    } else {
                        Toast.makeText(this, erreur, Toast.LENGTH_LONG).show();
                    }
                }
            });
        });
    }
}