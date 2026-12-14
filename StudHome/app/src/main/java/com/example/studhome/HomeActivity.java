package com.example.studhome;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class HomeActivity extends AppCompatActivity {

    private LogementAdapter adapter;
    private String filtre = "Tout";
    private String recherche = "";

    private TextView chipTout, chipChambre, chipStudio, chipColoc, txtVide;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        // Pas de flèche retour sur l'écran d'accueil
        findViewById(R.id.btnBack).setVisibility(View.GONE);

        chipTout = findViewById(R.id.chipTout);
        chipChambre = findViewById(R.id.chipChambre);
        chipStudio = findViewById(R.id.chipStudio);
        chipColoc = findViewById(R.id.chipColoc);
        txtVide = findViewById(R.id.txtVide);

        // Liste
        RecyclerView recycler = findViewById(R.id.recyclerLogements);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new LogementAdapter(new ArrayList<>());
        recycler.setAdapter(adapter);

        // Chips (filtres)
        chipTout.setOnClickListener(v -> choisir("Tout"));
        chipChambre.setOnClickListener(v -> choisir("Chambre"));
        chipStudio.setOnClickListener(v -> choisir("Studio"));
        chipColoc.setOnClickListener(v -> choisir("Colocation"));

        // Recherche
        EditText editSearch = findViewById(R.id.editSearch);
        editSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                recherche = s.toString();
                appliquer();
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });

        // Barre du bas
        findViewById(R.id.navFavoris).setOnClickListener(v ->
                startActivity(new Intent(this, FavorisActivity.class)));
        findViewById(R.id.navMessages).setOnClickListener(v ->
                startActivity(new Intent(this, MessagesActivity.class)));
        findViewById(R.id.navProfil).setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));

        appliquer();
    }

    @Override
    protected void onResume() {
        super.onResume();
        appliquer();   // tout de suite, avec ce qu'on a déjà
        AnnonceStore.charger(this, (ok, erreur) -> {
            if (ok) {
                appliquer();
            } else {
                android.widget.Toast.makeText(this, erreur, android.widget.Toast.LENGTH_LONG).show();
            }
        });
    }

    private void choisir(String nouveau) {
        filtre = nouveau;
        style(chipTout, nouveau.equals("Tout"));
        style(chipChambre, nouveau.equals("Chambre"));
        style(chipStudio, nouveau.equals("Studio"));
        style(chipColoc, nouveau.equals("Colocation"));
        appliquer();
    }

    private void style(TextView chip, boolean actif) {
        chip.setBackgroundResource(actif ? R.drawable.bg_chip_on : R.drawable.bg_chip_off);
        chip.setTextColor(getResources().getColor(actif ? R.color.blanc : R.color.texte, getTheme()));
    }

    // Applique le filtre (type) + la recherche (titre ou quartier)
    private void appliquer() {
        String q = recherche.toLowerCase().trim();
        List<Logement> resultat = new ArrayList<>();

        for (Logement l : LogementStore.liste) {
            boolean typeOk = filtre.equals("Tout") || l.type.equals(filtre);
            boolean rechercheOk = q.isEmpty()
                    || l.titre.toLowerCase().contains(q)
                    || l.lieu.toLowerCase().contains(q);
            if (typeOk && rechercheOk) {
                resultat.add(l);
            }
        }

        adapter.setListe(resultat);
        txtVide.setVisibility(resultat.isEmpty() ? View.VISIBLE : View.GONE);
    }
}