package com.example.studhome;

import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;
import org.json.JSONObject;
import java.util.ArrayList;

public class ListeReservationsActivity extends AppCompatActivity {

    private ReservationAdapter adapter;
    private boolean modeProprio;
    private TextView txtVide;

    // Ouvre la caméra pour scanner un QR code
    private final ActivityResultLauncher<ScanOptions> scanner =
            registerForActivityResult(new ScanContract(), result -> {
                if (result.getContents() != null) {
                    traiter(result.getContents());
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_liste_reservations);

        // "etudiant" (Mes réservations) ou "proprio" (Demandes reçues)
        modeProprio = "proprio".equals(getIntent().getStringExtra("mode"));

        ((TextView) findViewById(R.id.txtTitrePage)).setText(
                modeProprio ? "Demandes reçues" : "Mes réservations");
        txtVide = findViewById(R.id.txtVide);
        txtVide.setText(modeProprio ? "Aucune demande pour l'instant"
                : "Aucune réservation pour l'instant");

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        RecyclerView recycler = findViewById(R.id.recyclerReservations);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ReservationAdapter(new ArrayList<>(), modeProprio, this::changerStatut);
        recycler.setAdapter(adapter);

        // Boutons de scan (seulement pour le propriétaire)
        if (modeProprio) {
            findViewById(R.id.layoutScan).setVisibility(View.VISIBLE);

            findViewById(R.id.btnScanner).setOnClickListener(v -> {
                ScanOptions options = new ScanOptions();
                options.setPrompt("Scanne le QR code de l'étudiant");
                options.setBeepEnabled(false);
                scanner.launch(options);
            });

            findViewById(R.id.btnCode).setOnClickListener(v -> demanderCode());
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        charger();
    }

    // Charge la liste depuis le serveur
    private void charger() {
        ReservationStore.charger(this, modeProprio, (ok, erreur) -> {
            if (!ok) {
                Toast.makeText(this, erreur, Toast.LENGTH_LONG).show();
                return;
            }
            adapter.setListe(new ArrayList<>(ReservationStore.liste));
            txtVide.setVisibility(ReservationStore.liste.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    // Accepter ou refuser une demande
    private void changerStatut(Reservation r, String statut) {
        JSONObject corps = new JSONObject();
        try {
            corps.put("statut", statut);
        } catch (Exception e) {
            return;
        }
        Api.put("/reservations/" + r.id + "/statut", corps, Api.token(this), (code, json) -> {
            if (json.optBoolean("ok")) {
                Toast.makeText(this,
                        statut.equals("Acceptée") ? "Demande acceptée" : "Demande refusée",
                        Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, json.optString("erreur", "Erreur"), Toast.LENGTH_LONG).show();
            }
            charger();
        });
    }

    // Saisie manuelle du code (utile sur l'émulateur)
    private void demanderCode() {
        EditText champ = new EditText(this);
        champ.setInputType(InputType.TYPE_CLASS_NUMBER);
        champ.setHint("Code à 6 chiffres");

        new AlertDialog.Builder(this)
                .setTitle("Entrer le code")
                .setView(champ)
                .setPositiveButton("Valider", (d, w) -> traiter(champ.getText().toString()))
                .setNegativeButton("Annuler", null)
                .show();
    }

    // Le serveur vérifie le code ; on montre les détails AVANT de confirmer
    private void traiter(String contenu) {
        String code = contenu.replace("STUDENTHOME:", "").trim();
        if (code.isEmpty()) return;

        JSONObject corps = new JSONObject();
        try {
            corps.put("code", code);
        } catch (Exception e) {
            return;
        }

        Api.post("/reservations/verifier", corps, Api.token(this), (c, json) -> {
            if (!json.optBoolean("ok")) {
                Toast.makeText(this, json.optString("erreur", "Code invalide"), Toast.LENGTH_LONG).show();
                return;
            }
            Reservation r = Reservation.depuisJson(json.optJSONObject("reservation"));

            String details = "Étudiant : " + r.etudiantNom
                    + "\nEmail : " + r.etudiantEmail
                    + "\n\nLogement : " + r.titre
                    + "\nEntrée le : " + r.date
                    + "\nDurée : " + r.duree + " mois"
                    + "\nTotal à l'entrée : " + (r.loyer * 2) + " DT";

            new AlertDialog.Builder(this)
                    .setTitle("Réservation trouvée")
                    .setMessage(details)
                    .setPositiveButton("Confirmer la visite", (d, w) -> confirmer(code, r.etudiantNom))
                    .setNegativeButton("Annuler", null)
                    .show();
        });
    }

    private void confirmer(String code, String nomEtudiant) {
        JSONObject corps = new JSONObject();
        try {
            corps.put("code", code);
        } catch (Exception e) {
            return;
        }
        Api.post("/reservations/confirmer", corps, Api.token(this), (c, json) -> {
            if (json.optBoolean("ok")) {
                Toast.makeText(this, "✓ Visite confirmée pour " + nomEtudiant,
                        Toast.LENGTH_LONG).show();
                charger();
            } else {
                Toast.makeText(this, json.optString("erreur", "Erreur"), Toast.LENGTH_LONG).show();
            }
        });
    }
}