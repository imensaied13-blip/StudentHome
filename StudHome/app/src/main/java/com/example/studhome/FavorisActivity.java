package com.example.studhome;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class FavorisActivity extends AppCompatActivity {

    private LogementAdapter adapter;
    private TextView txtVide;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // On réutilise la mise en page de la liste des réservations
        setContentView(R.layout.activity_liste_reservations);

        ((TextView) findViewById(R.id.txtTitrePage)).setText("Mes favoris");
        txtVide = findViewById(R.id.txtVide);
        txtVide.setText("Aucun favori pour l'instant.\nAppuie sur ♡ pour en ajouter.");

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        RecyclerView recycler = findViewById(R.id.recyclerReservations);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new LogementAdapter(new ArrayList<>());
        adapter.setOnFavoriChange(this::charger);   // retire la carte si on enlève le cœur
        recycler.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        charger();
    }

    private void charger() {
        List<Logement> resultat = new ArrayList<>();
        for (Logement l : LogementStore.liste) {
            if (FavoriStore.isFavori(this, l.id))  {
                resultat.add(l);
            }
        }
        adapter.setListe(resultat);
        txtVide.setVisibility(resultat.isEmpty() ? View.VISIBLE : View.GONE);
    }
}