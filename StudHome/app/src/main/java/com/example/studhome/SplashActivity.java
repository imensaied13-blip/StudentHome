package com.example.studhome;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // Après 1,5 seconde, on choisit l'écran de départ
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            SharedPreferences sp = getSharedPreferences("user", MODE_PRIVATE);
            String email = sp.getString("email", null);
            String role = sp.getString("role", "etudiant");

            Intent i;
            if (email == null) {
                // Pas connecté -> Bienvenue
                i = new Intent(this, MainActivity.class);
            } else if (role.equals("proprio")) {
                i = new Intent(this, OwnerHomeActivity.class);
            } else {
                i = new Intent(this, HomeActivity.class);
            }
            startActivity(i);
            finish();
        }, 1500);
    }
}