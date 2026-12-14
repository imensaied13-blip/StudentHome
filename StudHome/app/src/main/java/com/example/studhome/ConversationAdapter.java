package com.example.studhome;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class ConversationAdapter extends RecyclerView.Adapter<ConversationAdapter.VH> {

    public interface Listener {
        void onClick(Conversation c);
    }

    private List<Conversation> liste;
    private final boolean proprio;
    private final Listener listener;

    public ConversationAdapter(List<Conversation> liste, boolean proprio, Listener listener) {
        this.liste = liste;
        this.proprio = proprio;
        this.listener = listener;
    }

    public void setListe(List<Conversation> nouvelle) {
        this.liste = nouvelle;
        notifyDataSetChanged();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView initiale, nom, heure, logement, dernier;

        VH(View v) {
            super(v);
            initiale = v.findViewById(R.id.txtInitiale);
            nom = v.findViewById(R.id.txtNom);
            heure = v.findViewById(R.id.txtHeure);
            logement = v.findViewById(R.id.txtLogement);
            dernier = v.findViewById(R.id.txtDernier);
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_conversation, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Conversation c = liste.get(position);
        Message m = c.dernier();
        Context ctx = h.itemView.getContext();

        // Le propriétaire voit le nom de l'étudiant,
        // l'étudiant voit le nom du propriétaire
        String nom;
        if (proprio) {
            nom = c.etudiantNom;
        } else {
            nom = c.proprietaireNom.isEmpty() ? "Propriétaire" : c.proprietaireNom;
        }

        h.initiale.setText(nom.isEmpty() ? "?" : nom.substring(0, 1).toUpperCase());
        h.nom.setText(nom);
        h.logement.setText(c.logementTitre);

        if (m != null) {
            h.dernier.setText(m.texte);
            h.heure.setText(MessageStore.formater(m.date));
        }

        h.itemView.setOnClickListener(v -> listener.onClick(c));
    }

    @Override
    public int getItemCount() {
        return liste.size();
    }
}