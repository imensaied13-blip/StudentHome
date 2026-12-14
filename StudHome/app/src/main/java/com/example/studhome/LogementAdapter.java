package com.example.studhome;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class LogementAdapter extends RecyclerView.Adapter<LogementAdapter.VH> {

    private List<Logement> liste;
    private Runnable onFavoriChange;

    public LogementAdapter(List<Logement> liste) {
        this.liste = liste;
    }

    public void setOnFavoriChange(Runnable r) {
        this.onFavoriChange = r;
    }

    public void setListe(List<Logement> nouvelle) {
        this.liste = nouvelle;
        notifyDataSetChanged();
    }

    static class VH extends RecyclerView.ViewHolder {
        ImageView photo;
        TextView titre, lieu, prix, coeur;

        VH(View v) {
            super(v);
            photo = v.findViewById(R.id.imgPhoto);
            titre = v.findViewById(R.id.txtTitre);
            lieu = v.findViewById(R.id.txtLieu);
            prix = v.findViewById(R.id.txtPrix);
            coeur = v.findViewById(R.id.txtCoeur);
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_logement, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Logement l = liste.get(position);
        Context ctx = h.itemView.getContext();

        // Photo choisie par le propriétaire, sinon photo par défaut
        ImageLoader.afficher(h.photo, l.photoUri, l.photo);
        h.titre.setText(l.titre);
        h.lieu.setText(l.lieu);
        h.prix.setText(l.prix);

        // Cœur (favori)
        majCoeur(h.coeur, FavoriStore.isFavori(ctx, l.id));
        h.coeur.setOnClickListener(v -> {
            boolean ajoute = FavoriStore.toggle(ctx, l.id);
            majCoeur(h.coeur, ajoute);
            if (onFavoriChange != null) onFavoriChange.run();
        });

        // Clic -> écran Détail
        h.itemView.setOnClickListener(v -> {
            Intent i = new Intent(ctx, DetailActivity.class);
            i.putExtra("id", l.id);
            i.putExtra("titre", l.titre);
            i.putExtra("lieu", l.lieu);
            i.putExtra("prix", l.prix);
            i.putExtra("photo", l.photo);
            i.putExtra("photoUri", l.photoUri);
            i.putExtra("adresse", l.adresse);
            i.putExtra("lat", l.lat);
            i.putExtra("lng", l.lng);
            i.putExtra("equipements", l.equipements);
            i.putExtra("description", l.description);
            ctx.startActivity(i);
        });
    }

    private void majCoeur(TextView coeur, boolean favori) {
        coeur.setText(favori ? "♥" : "♡");
        coeur.setTextColor(favori ? Color.parseColor("#E53935") : Color.parseColor("#12301F"));
    }

    @Override
    public int getItemCount() {
        return liste.size();
    }
}