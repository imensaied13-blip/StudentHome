package com.example.studhome;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;

public class RoleActivity extends AppCompatActivity {

    private String role = "etudiant";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_role);

        View cardEtudiant = findViewById(R.id.cardEtudiant);
        View cardProprio = findViewById(R.id.cardProprio);

        // Choix par défaut : Étudiant
        cardEtudiant.setSelected(true);

        cardEtudiant.setOnClickListener(v -> {
            cardEtudiant.setSelected(true);
            cardProprio.setSelected(false);
            role = "etudiant";
        });

        cardProprio.setOnClickListener(v -> {
            cardProprio.setSelected(true);
            cardEtudiant.setSelected(false);
            role = "proprio";
        });

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Continuer -> écran Inscription (avec le rôle choisi)
        findViewById(R.id.btnContinue).setOnClickListener(v -> {
            Intent i = new Intent(this, RegisterActivity.class);
            i.putExtra("role", role);
            startActivity(i);
        });
    }
}