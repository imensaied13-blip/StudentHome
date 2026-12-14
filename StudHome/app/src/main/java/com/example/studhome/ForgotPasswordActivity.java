package com.example.studhome;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import org.json.JSONObject;

public class ForgotPasswordActivity extends AppCompatActivity {

    // 1 = email, 2 = code, 3 = nouveau mot de passe
    private int etape = 1;
    private String email = "";
    private String code = "";

    private TextView txtAide;
    private AppCompatButton btnReinit;
    private TextInputLayout layoutEmail, layoutCode, layoutNouveau, layoutConfirm;
    private TextInputEditText editEmail, editCode, editNouveau, editConfirm;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot);

        txtAide = findViewById(R.id.txtAide);
        btnReinit = findViewById(R.id.btnReinit);
        layoutEmail = findViewById(R.id.layoutEmail);
        layoutCode = findViewById(R.id.layoutCode);
        layoutNouveau = findViewById(R.id.layoutNouveau);
        layoutConfirm = findViewById(R.id.layoutConfirm);
        editEmail = findViewById(R.id.editEmail);
        editCode = findViewById(R.id.editCode);
        editNouveau = findViewById(R.id.editNouveau);
        editConfirm = findViewById(R.id.editConfirm);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        btnReinit.setOnClickListener(v -> {
            layoutEmail.setError(null);
            layoutCode.setError(null);
            layoutNouveau.setError(null);
            layoutConfirm.setError(null);

            if (etape == 1) {
                envoyerCode();
            } else if (etape == 2) {
                verifierCode();
            } else {
                reinitialiser();
            }
        });

        afficherEtape();
    }

    // Montre seulement ce qui correspond à l'étape en cours
    private void afficherEtape() {
        layoutEmail.setEnabled(etape == 1);
        layoutCode.setVisibility(etape == 2 ? View.VISIBLE : View.GONE);
        layoutNouveau.setVisibility(etape == 3 ? View.VISIBLE : View.GONE);
        layoutConfirm.setVisibility(etape == 3 ? View.VISIBLE : View.GONE);

        if (etape == 1) {
            txtAide.setText("Entre l'email de ton compte, on t'envoie un code.");
            btnReinit.setText("Envoyer le code");
        } else if (etape == 2) {
            txtAide.setText("Entre le code de vérification envoyé pour " + email + ".");
            btnReinit.setText("Vérifier le code");
        } else {
            txtAide.setText("Code correct. Choisis ton nouveau mot de passe.");
            btnReinit.setText("Réinitialiser le mot de passe");
        }
    }

    // Étape 1 : le serveur génère un code
    private void envoyerCode() {
        String saisie = editEmail.getText().toString().trim();
        if (saisie.isEmpty()) {
            layoutEmail.setError("Entre ton email");
            return;
        }

        JSONObject corps = new JSONObject();
        try {
            corps.put("email", saisie);
        } catch (Exception e) {
            return;
        }

        btnReinit.setEnabled(false);
        Api.post("/mot-de-passe-oublie", corps, null, (c, json) -> {
            btnReinit.setEnabled(true);
            if (!json.optBoolean("ok")) {
                layoutEmail.setError(json.optString("erreur", "Erreur"));
                return;
            }
            email = saisie;
            etape = 2;
            afficherEtape();
            Toast.makeText(this, "Code envoyé", Toast.LENGTH_SHORT).show();
        });
    }

    // Étape 2 : le serveur vérifie le code
    private void verifierCode() {
        String saisie = editCode.getText().toString().trim();
        if (saisie.length() != 6) {
            layoutCode.setError("Entre le code à 6 chiffres");
            return;
        }

        JSONObject corps = new JSONObject();
        try {
            corps.put("email", email);
            corps.put("code", saisie);
        } catch (Exception e) {
            return;
        }

        btnReinit.setEnabled(false);
        Api.post("/verifier-code", corps, null, (c, json) -> {
            btnReinit.setEnabled(true);
            if (!json.optBoolean("ok")) {
                String erreur = json.optString("erreur", "Erreur");
                layoutCode.setError(erreur);
                // Code expiré ou trop d'essais : on recommence au début
                if (erreur.contains("recommence")) recommencer();
                return;
            }
            code = saisie;
            etape = 3;
            afficherEtape();
        });
    }

    // Étape 3 : nouveau mot de passe
    private void reinitialiser() {
        String nouveau = editNouveau.getText().toString();
        String confirm = editConfirm.getText().toString();

        if (nouveau.length() < 6) {
            layoutNouveau.setError("6 caractères minimum");
            return;
        }
        if (!nouveau.equals(confirm)) {
            layoutConfirm.setError("Les mots de passe ne sont pas identiques");
            return;
        }

        JSONObject corps = new JSONObject();
        try {
            corps.put("email", email);
            corps.put("code", code);
            corps.put("mdp", nouveau);
        } catch (Exception e) {
            return;
        }

        btnReinit.setEnabled(false);
        Api.post("/reinitialiser-mdp", corps, null, (c, json) -> {
            btnReinit.setEnabled(true);
            if (json.optBoolean("ok")) {
                Toast.makeText(this, "Mot de passe modifié. Connecte-toi.", Toast.LENGTH_LONG).show();
                finish();
            } else {
                String erreur = json.optString("erreur", "Erreur");
                Toast.makeText(this, erreur, Toast.LENGTH_LONG).show();
                if (erreur.contains("recommence")) recommencer();
            }
        });
    }

    private void recommencer() {
        etape = 1;
        code = "";
        editCode.setText("");
        editNouveau.setText("");
        editConfirm.setText("");
        afficherEtape();
    }
}