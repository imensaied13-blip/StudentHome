package com.example.studhome;

import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

// Affiche les bulles du chat : mes messages à droite (vert), les autres à gauche (blanc)
public class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.VH> {

    private final List<Message> liste;
    private final String monEmail;

    public MessageAdapter(List<Message> liste, String monEmail) {
        this.liste = liste;
        this.monEmail = monEmail;
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView bulle, heure;

        VH(View v) {
            super(v);
            bulle = v.findViewById(R.id.txtBulle);
            heure = v.findViewById(R.id.txtHeure);
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_message, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Message m = liste.get(position);
        boolean moi = m.expediteurEmail != null && m.expediteurEmail.equalsIgnoreCase(monEmail);

        h.bulle.setText(m.texte);
        h.heure.setText(MessageStore.formater(m.date));

        h.bulle.setBackgroundResource(moi ? R.drawable.bg_bulle_moi : R.drawable.bg_bulle_autre);
        h.bulle.setTextColor(ContextCompat.getColor(h.itemView.getContext(),
                moi ? R.color.blanc : R.color.texte));

        int gravite = moi ? Gravity.END : Gravity.START;
        ((LinearLayout.LayoutParams) h.bulle.getLayoutParams()).gravity = gravite;
        ((LinearLayout.LayoutParams) h.heure.getLayoutParams()).gravity = gravite;
        h.bulle.requestLayout();
    }

    @Override
    public int getItemCount() {
        return liste.size();
    }
}