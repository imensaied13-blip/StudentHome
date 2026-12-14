package com.example.studhome;

import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class AnnonceAdapter extends RecyclerView.Adapter<AnnonceAdapter.VH> {

    public interface Listener {
        void onModifier(Annonce a);
        void onSupprimer(Annonce a);
    }

    private List<Annonce> liste;
    private final Listener listener;

    public AnnonceAdapter(List<Annonce> liste, Listener listener) {
        this.liste = liste;
        this.listener = listener;
    }

    // Remplace la liste affichée
    public void setListe(List<Annonce> nouvelle) {
        this.liste = nouvelle;
        notifyDataSetChanged();
    }

    static class VH extends RecyclerView.ViewHolder {
        ImageView photo;
        TextView titre, lieu, prix, statut, btnModifier, btnSupprimer;

        VH(View v) {
            super(v);
            photo = v.findViewById(R.id.imgPhoto);
            titre = v.findViewById(R.id.txtTitre);
            lieu = v.findViewById(R.id.txtLieu);
            prix = v.findViewById(R.id.txtPrix);
            statut = v.findViewById(R.id.txtStatut);
            btnModifier = v.findViewById(R.id.btnModifier);
            btnSupprimer = v.findViewById(R.id.btnSupprimer);
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_annonce, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Annonce a = liste.get(position);

        ImageLoader.afficher(h.photo, a.photoUri, R.drawable.maison);
        h.titre.setText(a.titre);
        h.lieu.setText(a.quartier + " · " + a.type);
        h.prix.setText(a.prix + " DT");
        h.statut.setText(a.statut);

        if (a.statut.equals("Active")) {
            h.statut.setBackgroundResource(R.drawable.bg_badge_actif);
        } else {
            h.statut.setBackgroundResource(R.drawable.bg_badge_attente);
        }

        h.btnModifier.setOnClickListener(v -> listener.onModifier(a));
        h.btnSupprimer.setOnClickListener(v -> listener.onSupprimer(a));
    }

    @Override
    public int getItemCount() {
        return liste.size();
    }
}