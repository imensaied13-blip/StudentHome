package com.example.studhome;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class ProfileActivity extends AppCompatActivity {

    private SharedPreferences sp;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        sp = getSharedPreferences("user", MODE_PRIVATE);
        boolean proprio = "proprio".equals(sp.getString("role", "etudiant"));

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Menu
        findViewById(R.id.rowEdit).setOnClickListener(v ->
                startActivity(new Intent(this, EditProfileActivity.class)));

        TextView rowReservations = findViewById(R.id.rowReservations);
        rowReservations.setText(proprio ? "Demandes reçues" : "Mes réservations");
        rowReservations.setOnClickListener(v -> {
            Intent i = new Intent(this, ListeReservationsActivity.class);
            i.putExtra("mode", proprio ? "proprio" : "etudiant");
            startActivity(i);
        });

        findViewById(R.id.rowFavoris).setOnClickListener(v ->
                startActivity(new Intent(this, FavorisActivity.class)));
        findViewById(R.id.rowAide).setOnClickListener(v ->
                startActivity(new Intent(this, AideActivity.class)));

        // Se déconnecter : efface la session et retourne à Bienvenue
        findViewById(R.id.btnLogout).setOnClickListener(v -> {
            sp.edit().clear().apply();
            Intent i = new Intent(this, MainActivity.class);
            i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
        });
    }

    // Se met à jour au retour de "Modifier le profil"
    @Override
    protected void onResume() {
        super.onResume();
        String nom = sp.getString("nom", "Utilisateur");
        String email = sp.getString("email", "nom@exemple.com");
        boolean proprio = "proprio".equals(sp.getString("role", "etudiant"));

        ((TextView) findViewById(R.id.txtInitiale)).setText(
                nom.isEmpty() ? "?" : nom.substring(0, 1).toUpperCase());
        ((TextView) findViewById(R.id.txtNom)).setText(nom);
        ((TextView) findViewById(R.id.txtEmail)).setText(email);
        ((TextView) findViewById(R.id.txtRole)).setText(proprio ? "Propriétaire" : "Étudiant");
    }
}