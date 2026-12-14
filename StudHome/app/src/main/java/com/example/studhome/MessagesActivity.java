package com.example.studhome;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class MessagesActivity extends AppCompatActivity {

    private ConversationAdapter adapter;
    private TextView txtVide;
    private boolean proprio;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_liste_reservations);

        proprio = "proprio".equals(
                getSharedPreferences("user", MODE_PRIVATE).getString("role", "etudiant"));

        ((TextView) findViewById(R.id.txtTitrePage)).setText("Messages");
        txtVide = findViewById(R.id.txtVide);
        txtVide.setText(proprio
                ? "Aucun message pour l'instant"
                : "Aucun message pour l'instant.\nOuvre un logement et contacte le propriétaire.");

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        RecyclerView recycler = findViewById(R.id.recyclerReservations);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ConversationAdapter(new ArrayList<>(), proprio, c -> {
            Intent i = new Intent(this, ChatActivity.class);
            i.putExtra("conversationId", c.id);
            startActivity(i);
        });
        recycler.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        MessageStore.charger(this, (ok, erreur) -> {
            if (!ok) {
                Toast.makeText(this, erreur, Toast.LENGTH_LONG).show();
                return;
            }
            List<Conversation> liste = new ArrayList<>(MessageStore.liste);
            adapter.setListe(liste);
            txtVide.setVisibility(liste.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }
}