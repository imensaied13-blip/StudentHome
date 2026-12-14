package com.example.studhome;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

public class ChatActivity extends AppCompatActivity {

    private static final long INTERVALLE = 4000;   // nouveaux messages toutes les 4 s

    private Conversation conv;
    private MessageAdapter adapter;
    private RecyclerView recycler;
    private TextView txtVide;
    private String monEmail;
    private boolean envoiEnCours = false;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable rafraichir = new Runnable() {
        @Override
        public void run() {
            charger();
            handler.postDelayed(this, INTERVALLE);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        conv = MessageStore.trouver(getIntent().getIntExtra("conversationId", -1));
        if (conv == null) {
            finish();
            return;
        }

        monEmail = getSharedPreferences("user", MODE_PRIVATE).getString("email", "");
        boolean proprio = "proprio".equals(
                getSharedPreferences("user", MODE_PRIVATE).getString("role", "etudiant"));

        String nomAffiche;
        if (proprio) {
            nomAffiche = conv.etudiantNom;
        } else {
            nomAffiche = conv.proprietaireNom.isEmpty() ? "Propriétaire" : conv.proprietaireNom;
        }
        ((TextView) findViewById(R.id.txtNomChat)).setText(nomAffiche);
        ((TextView) findViewById(R.id.txtLogementChat)).setText(conv.logementTitre);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        txtVide = findViewById(R.id.txtVideChat);
        recycler = findViewById(R.id.recyclerMessages);
        LinearLayoutManager lm = new LinearLayoutManager(this);
        lm.setStackFromEnd(true);
        recycler.setLayoutManager(lm);
        adapter = new MessageAdapter(conv.messages, monEmail);
        recycler.setAdapter(adapter);

        EditText editMessage = findViewById(R.id.editMessage);

        findViewById(R.id.btnEnvoyer).setOnClickListener(v -> {
            String texte = editMessage.getText().toString().trim();
            if (texte.isEmpty() || envoiEnCours) return;

            envoiEnCours = true;
            MessageStore.envoyer(this, conv, texte, (ok, erreur) -> {
                envoiEnCours = false;
                if (ok) {
                    editMessage.setText("");
                    adapter.notifyDataSetChanged();
                    defiler();
                    majVide();
                } else {
                    Toast.makeText(this, erreur, Toast.LENGTH_LONG).show();
                }
            });
        });

        majVide();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (conv != null) handler.post(rafraichir);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(rafraichir);
    }

    private void charger() {
        final int avant = conv.messages.size();
        MessageStore.chargerMessages(this, conv, (ok, erreur) -> {
            if (!ok || isFinishing() || isDestroyed()) return;
            adapter.notifyDataSetChanged();
            majVide();
            if (conv.messages.size() != avant) defiler();
        });
    }

    private void defiler() {
        if (!conv.messages.isEmpty()) {
            recycler.scrollToPosition(conv.messages.size() - 1);
        }
    }

    private void majVide() {
        txtVide.setVisibility(conv.messages.isEmpty() ? View.VISIBLE : View.GONE);
    }
}