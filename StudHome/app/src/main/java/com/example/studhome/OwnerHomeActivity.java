package com.example.studhome;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class OwnerHomeActivity extends AppCompatActivity {

    private AnnonceAdapter adapter;
    private TextView txtNbAnnonces, txtNbDemandes;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_owner_home);

        // Pas de flèche retour sur l'écran d'accueil
        findViewById(R.id.btnBack).setVisibility(View.GONE);

        txtNbAnnonces = findViewById(R.id.txtNbAnnonces);
        txtNbDemandes = findViewById(R.id.txtNbDemandes);

        RecyclerView recycler = findViewById(R.id.recyclerAnnonces);
        recycler.setLayoutManager(new LinearLayoutManager(this));

        adapter = new AnnonceAdapter(new ArrayList<>(), new AnnonceAdapter.Listener() {
            @Override
            public void onModifier(Annonce a) {
                Intent i = new Intent(OwnerHomeActivity.this, AddAnnonceActivity.class);
                i.putExtra("id", a.id);
                startActivity(i);
            }

            @Override
            public void onSupprimer(Annonce a) {
                new AlertDialog.Builder(OwnerHomeActivity.this)
                        .setTitle("Supprimer l'annonce ?")
                        .setMessage(a.titre)
                        .setPositiveButton("Supprimer", (dialog, which) -> supprimer(a))
                        .setNegativeButton("Annuler", null)
                        .show();
            }
        });
        recycler.setAdapter(adapter);

        // Ajouter une annonce
        findViewById(R.id.btnAjouter).setOnClickListener(v ->
                startActivity(new Intent(this, AddAnnonceActivity.class)));

        // Barre du bas
        findViewById(R.id.navDemandes).setOnClickListener(v -> {
            Intent i = new Intent(this, ListeReservationsActivity.class);
            i.putExtra("mode", "proprio");
            startActivity(i);
        });
        findViewById(R.id.navMessages).setOnClickListener(v ->
                startActivity(new Intent(this, MessagesActivity.class)));
        findViewById(R.id.navProfil).setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));
    }

    // Se met à jour à chaque retour sur cet écran
    @Override
    protected void onResume() {
        super.onResume();
        afficher();   // tout de suite, avec ce qu'on a déjà

        AnnonceStore.charger(this, (ok, erreur) -> {
            if (ok) {
                afficher();
            } else {
                Toast.makeText(this, erreur, Toast.LENGTH_LONG).show();
            }
        });

        // Nombre de demandes en attente
        ReservationStore.charger(this, true, (ok, erreur) -> {
            if (ok) {
                txtNbDemandes.setText(String.valueOf(ReservationStore.nbEnAttente()));
            }
        });
    }

    private void supprimer(Annonce a) {
        Api.delete("/annonces/" + a.id, Api.token(this), (code, json) -> {
            if (json.optBoolean("ok")) {
                Toast.makeText(this, "Annonce supprimée", Toast.LENGTH_SHORT).show();
                AnnonceStore.charger(this, (ok, erreur) -> afficher());
            } else {
                Toast.makeText(this, json.optString("erreur", "Erreur"), Toast.LENGTH_LONG).show();
            }
        });
    }

    // Affiche uniquement les annonces du propriétaire connecté
    private void afficher() {
        String email = getSharedPreferences("user", MODE_PRIVATE).getString("email", "");
        List<Annonce> mesAnnonces = AnnonceStore.pour(email);

        adapter.setListe(mesAnnonces);
        txtNbAnnonces.setText(String.valueOf(mesAnnonces.size()));
    }
}