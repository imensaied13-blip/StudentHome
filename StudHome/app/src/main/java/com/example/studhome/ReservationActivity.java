package com.example.studhome;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import org.json.JSONObject;
import java.util.Calendar;

public class ReservationActivity extends AppCompatActivity {

    private int loyer = 0;     // loyer mensuel en DT
    private int duree = 9;     // durée en mois
    private TextView txtDuree, txtLoyer, txtRecapDuree, txtCaution, txtTotal;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reservation);

        // Données reçues depuis l'écran Détail
        int logementId = getIntent().getIntExtra("logementId", -1);
        String titre = getIntent().getStringExtra("titre");
        String prix = getIntent().getStringExtra("prix");   // ex: "380 DT"
        if (prix != null) {
            String chiffres = prix.replaceAll("[^0-9]", "");
            if (!chiffres.isEmpty()) loyer = Integer.parseInt(chiffres);
        }

        ((TextView) findViewById(R.id.txtTitre)).setText(titre);

        txtDuree = findViewById(R.id.txtDuree);
        txtLoyer = findViewById(R.id.txtLoyer);
        txtRecapDuree = findViewById(R.id.txtRecapDuree);
        txtCaution = findViewById(R.id.txtCaution);
        txtTotal = findViewById(R.id.txtTotal);

        TextInputLayout layoutDate = findViewById(R.id.layoutDate);
        TextInputEditText editDate = findViewById(R.id.editDate);
        AppCompatButton btnEnvoyer = findViewById(R.id.btnEnvoyer);

        // Retour
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Choix de la date (calendrier)
        editDate.setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            DatePickerDialog dialog = new DatePickerDialog(this,
                    (view, year, month, day) -> {
                        editDate.setText(String.format("%02d/%02d/%04d", day, month + 1, year));
                        layoutDate.setError(null);
                    },
                    c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
            dialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
            dialog.show();
        });

        // Durée : - et +
        findViewById(R.id.btnMoins).setOnClickListener(v -> {
            if (duree > 1) {
                duree--;
                majRecap();
            }
        });
        findViewById(R.id.btnPlus).setOnClickListener(v -> {
            if (duree < 12) {
                duree++;
                majRecap();
            }
        });

        // Envoyer la demande au serveur
        btnEnvoyer.setOnClickListener(v -> {
            String date = editDate.getText().toString();
            if (date.isEmpty()) {
                layoutDate.setError("Choisis une date d'entrée");
                return;
            }
            if (logementId == -1) {
                Toast.makeText(this, "Logement introuvable", Toast.LENGTH_SHORT).show();
                return;
            }

            JSONObject corps = new JSONObject();
            try {
                corps.put("annonceId", logementId);
                corps.put("date", date);
                corps.put("duree", duree);
            } catch (Exception e) {
                return;
            }

            btnEnvoyer.setEnabled(false);
            btnEnvoyer.setText("Envoi en cours...");

            Api.post("/reservations", corps, Api.token(this), (code, json) -> {
                btnEnvoyer.setEnabled(true);
                btnEnvoyer.setText("Envoyer la demande");

                if (json.optBoolean("ok")) {
                    Toast.makeText(this, "Demande envoyée !", Toast.LENGTH_SHORT).show();

                    // Ouvre "Mes réservations", puis ferme cet écran
                    Intent i = new Intent(this, ListeReservationsActivity.class);
                    i.putExtra("mode", "etudiant");
                    startActivity(i);
                    finish();
                } else {
                    Toast.makeText(this, json.optString("erreur", "Erreur"), Toast.LENGTH_LONG).show();
                }
            });
        });

        majRecap();
    }

    // Met à jour la durée et les prix affichés
    private void majRecap() {
        int caution = loyer;               // caution = 1 mois
        int total = loyer + caution;       // 1er mois + caution

        txtDuree.setText(String.valueOf(duree));
        txtLoyer.setText(loyer + " DT");
        txtRecapDuree.setText(duree + " mois");
        txtCaution.setText(caution + " DT");
        txtTotal.setText(total + " DT");
    }
}