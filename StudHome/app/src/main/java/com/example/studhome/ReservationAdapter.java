package com.example.studhome;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.widget.AppCompatButton;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class ReservationAdapter extends RecyclerView.Adapter<ReservationAdapter.VH> {

    public interface Listener {
        void onStatut(Reservation r, String statut);   // "Acceptée" ou "Refusée"
    }

    private List<Reservation> liste;
    private final boolean modeProprio;   // true = boutons Accepter / Refuser
    private final Listener listener;

    public ReservationAdapter(List<Reservation> liste, boolean modeProprio, Listener listener) {
        this.liste = liste;
        this.modeProprio = modeProprio;
        this.listener = listener;
    }

    public void setListe(List<Reservation> nouvelle) {
        this.liste = nouvelle;
        notifyDataSetChanged();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView titre, lieu, info, total, statut, etudiant;
        LinearLayout actions;
        AppCompatButton accepter, refuser, qr;

        VH(View v) {
            super(v);
            titre = v.findViewById(R.id.txtTitre);
            lieu = v.findViewById(R.id.txtLieu);
            info = v.findViewById(R.id.txtInfo);
            total = v.findViewById(R.id.txtTotal);
            statut = v.findViewById(R.id.txtStatut);
            etudiant = v.findViewById(R.id.txtEtudiant);
            actions = v.findViewById(R.id.layoutActions);
            accepter = v.findViewById(R.id.btnAccepter);
            refuser = v.findViewById(R.id.btnRefuser);
            qr = v.findViewById(R.id.btnQr);
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_reservation, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Reservation r = liste.get(position);
        Context ctx = h.itemView.getContext();

        h.titre.setText(r.titre);
        h.lieu.setText(r.lieu);
        h.info.setText("Entrée le " + r.date + " · " + r.duree + " mois");
        h.total.setText("Total à l'entrée : " + (r.loyer * 2) + " DT");
        h.statut.setText(r.statut.equals("Confirmée") ? "Visite effectuée ✓" : r.statut);

        // Couleur du badge selon le statut
        if (r.statut.equals("Acceptée") || r.statut.equals("Confirmée")) {
            h.statut.setBackgroundResource(R.drawable.bg_badge_actif);
        } else if (r.statut.equals("Refusée")) {
            h.statut.setBackgroundResource(R.drawable.bg_badge_refuse);
        } else {
            h.statut.setBackgroundResource(R.drawable.bg_badge_attente);
        }

        // Côté propriétaire : l'étudiant + boutons (seulement si en attente)
        if (modeProprio) {
            h.etudiant.setVisibility(View.VISIBLE);
            String tel = r.etudiantTel.isEmpty() ? "" : " · " + r.etudiantTel;
            h.etudiant.setText("Demande de " + r.etudiantNom + " (" + r.etudiantEmail + ")" + tel);
        } else {
            h.etudiant.setVisibility(View.GONE);
        }

        boolean afficherBoutons = modeProprio && r.statut.equals("En attente");
        h.actions.setVisibility(afficherBoutons ? View.VISIBLE : View.GONE);
        h.accepter.setOnClickListener(v -> listener.onStatut(r, "Acceptée"));
        h.refuser.setOnClickListener(v -> listener.onStatut(r, "Refusée"));

        // Côté étudiant : QR code (réservation acceptée)
        boolean afficherQr = !modeProprio && r.statut.equals("Acceptée") && r.token != null;
        h.qr.setVisibility(afficherQr ? View.VISIBLE : View.GONE);
        h.qr.setOnClickListener(v -> {
            Intent i = new Intent(ctx, QrActivity.class);
            i.putExtra("token", r.token);
            i.putExtra("titre", r.titre);
            i.putExtra("date", r.date);
            i.putExtra("statut", r.statut);
            ctx.startActivity(i);
        });
    }

    @Override
    public int getItemCount() {
        return liste.size();
    }
}