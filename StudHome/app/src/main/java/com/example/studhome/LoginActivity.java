package com.example.studhome;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import org.json.JSONObject;

public class LoginActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        TextInputLayout layoutEmail = findViewById(R.id.layoutEmail);
        TextInputLayout layoutMdp = findViewById(R.id.layoutMdp);
        TextInputEditText editEmail = findViewById(R.id.editEmail);
        TextInputEditText editMdp = findViewById(R.id.editMdp);
        AppCompatButton btnConnect = findViewById(R.id.btnConnect);

        // Flèche retour
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Se connecter
        btnConnect.setOnClickListener(v -> {
            String email = editEmail.getText().toString().trim();
            String mdp = editMdp.getText().toString();

            layoutEmail.setError(null);
            layoutMdp.setError(null);

            if (email.isEmpty()) {
                layoutEmail.setError("Entre ton email");
                return;
            }
            if (mdp.isEmpty()) {
                layoutMdp.setError("Entre ton mot de passe");
                return;
            }

            JSONObject corps = new JSONObject();
            try {
                corps.put("email", email);
                corps.put("mdp", mdp);
            } catch (Exception e) {
                return;
            }

            btnConnect.setEnabled(false);
            btnConnect.setText("Connexion...");

            Api.post("/login", corps, null, (code, json) -> {
                btnConnect.setEnabled(true);
                btnConnect.setText("Se connecter");

                if (json == null) {
                    Toast.makeText(this, "Impossible de joindre le serveur. Vérifie qu'il est démarré.",
                            Toast.LENGTH_LONG).show();
                    return;
                }

                if (json.optBoolean("ok")) {
                    String role;
                    try {
                        JSONObject user = json.getJSONObject("user");
                        Session.ouvrir(this, user, json.getString("token"));
                        role = user.getString("role");
                    } catch (Exception e) {
                        Toast.makeText(this, "Réponse invalide du serveur", Toast.LENGTH_LONG).show();
                        return;
                    }
                    startActivity(Session.accueil(this, role));
                } else {
                    String erreur = json.optString("erreur", "Erreur");
                    if ("mdp".equals(json.optString("champ"))) {
                        layoutMdp.setError(erreur);
                    } else {
                        layoutEmail.setError(erreur);
                    }
                }
            });
        });



        // Mot de passe oublié
        findViewById(R.id.txtForgot).setOnClickListener(v ->
                startActivity(new Intent(this, ForgotPasswordActivity.class)));

        // S'inscrire -> choix du rôle puis inscription
        findViewById(R.id.txtSignup).setOnClickListener(v ->
                startActivity(new Intent(this, RoleActivity.class)));
    }
}